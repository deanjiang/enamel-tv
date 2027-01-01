package com.github.mytv.android.perf

import android.content.Context
import android.os.SystemClock
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.github.mytv.android.MyTVApplication
import com.github.mytv.android.ui.utils.Configs
import com.github.mytv.android.ui.utils.IptvSourceLoader
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity
import com.github.mytv.core.data.perf.ProbePriorityScheduler
import com.github.mytv.core.data.perf.TimeDecayedMath
import com.github.mytv.core.data.perf.UrlQualityScorer
import com.github.mytv.core.data.perf.UrlStreamProber
import com.github.mytv.core.data.stores.AppStores
import com.github.mytv.core.data.utils.Logger
import com.github.mytv.core.data.utils.SP
import com.github.mytv.core.util.utils.urlHost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * 后台静默 URL 性能巡检 Worker（运行在主进程，零磁盘写入，绝不打扰前台看电视）：
 * - 按「频道观看热度 × 源排名 × 久未扫描逾期倍数」构造优先级队列；
 * - 覆盖所有直播流 URL 与 EPG 节目单 URL；
 * - 全局并发上限 2、同域名请求串行且间隔 >= 500ms、单轮流量上限 30 MB、单轮最长 3 分钟；
 * - 一旦用户打开播放页，立即中断并让路前台。
 */
class BackgroundProbeWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    private val log = Logger.create("PerfProbe")

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (BackgroundProbeScheduler.isPlayerForeground()) {
            log.i("播放页在前台，跳过本轮后台巡检")
            return@withContext Result.success()
        }

        val startedElapsedMs = SystemClock.elapsedRealtime()
        val nowMs = System.currentTimeMillis()
        try {
            AppStores.perfStats.refreshFromDb()
            val urlStatsMap = AppStores.perfStats.getAllUrlStatsCached().associateBy { it.url }
            val normHeatMap = TimeDecayedMath.normalizedChannelHeatMap(
                AppStores.perfStats.getAllChannelWatchStatsCached(),
                nowMs,
            )

            val candidates = ArrayList<ProbePriorityScheduler.ProbeCandidate>(128)
            val headersByUrl = HashMap<String, Map<String, String>>(128)

            // 1. 收集所有 EPG 源（配置列表 + 当前订阅源头部自带的 x-tvg-url）
            val currentSource = Configs.iptvSourceCurrent
            val epgUrls = LinkedHashSet<String>()
            Configs.epgSourceList.forEach { if (it.url.startsWith("http", ignoreCase = true)) epgUrls.add(it.url) }
            runCatching { IptvSourceLoader.loadEpgSources(currentSource) }
                .getOrNull()
                ?.forEach { if (it.url.startsWith("http", ignoreCase = true)) epgUrls.add(it.url) }

            for ((idx, epgUrl) in epgUrls.withIndex()) {
                val st = urlStatsMap[epgUrl]
                candidates.add(
                    ProbePriorityScheduler.ProbeCandidate(
                        url = epgUrl,
                        urlType = UrlPerfStatsEntity.TYPE_EPG,
                        channelName = "EPG",
                        normalizedChannelHeat = 1.0,
                        rankInChannel = idx,
                        qualityScore = st?.qualityScore ?: UrlQualityScorer.UNPROBED_SCORE,
                        lastProbedAtMs = st?.lastProbedAtMs ?: 0L,
                        consecutiveFailures = st?.consecutiveFailures ?: 0,
                    )
                )
            }

            // 2. 收集当前订阅源（仅从本地缓存/内置 asset 读取，不额外刷 M3U 网络）下所有频道线路
            val groups = runCatching {
                IptvSourceLoader.loadCachedChannelGroupList(currentSource)
                    ?: if (currentSource.url.startsWith("asset://", ignoreCase = true)) {
                        IptvSourceLoader.loadChannelGroupList(currentSource, Configs.iptvSourceCacheTime)
                    } else null
            }.getOrNull()

            if (groups != null) {
                val disabledUrls = Configs.iptvChannelLineDisabledUrlList
                val seenChannels = HashSet<String>(128)
                for (group in groups) {
                    for (channel in group.channelList) {
                        if (!seenChannels.add(channel.name)) continue
                        val heat = normHeatMap[channel.name] ?: 0.0
                        val rankedLines = channel.lineList
                            .filter { it.url !in disabledUrls && it.url.startsWith("http", ignoreCase = true) }
                            .sortedByDescending { urlStatsMap[it.url]?.qualityScore ?: UrlQualityScorer.UNPROBED_SCORE }

                        for ((rankIdx, line) in rankedLines.withIndex()) {
                            val st = urlStatsMap[line.url]
                            candidates.add(
                                ProbePriorityScheduler.ProbeCandidate(
                                    url = line.url,
                                    urlType = UrlPerfStatsEntity.TYPE_STREAM,
                                    channelName = channel.name,
                                    normalizedChannelHeat = heat,
                                    rankInChannel = rankIdx,
                                    qualityScore = st?.qualityScore ?: UrlQualityScorer.UNPROBED_SCORE,
                                    lastProbedAtMs = st?.lastProbedAtMs ?: 0L,
                                    consecutiveFailures = st?.consecutiveFailures ?: 0,
                                )
                            )
                            val hdrs = buildMap<String, String> {
                                line.httpUserAgent?.takeIf { it.isNotBlank() }?.let { put("User-Agent", it) }
                                line.httpReferrer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
                                line.httpOrigin?.takeIf { it.isNotBlank() }?.let { put("Origin", it) }
                                line.httpCookie?.takeIf { it.isNotBlank() }?.let { put("Cookie", it) }
                            }
                            if (hdrs.isNotEmpty()) headersByUrl[line.url] = hdrs
                        }
                    }
                }
            }

            val forceRun = inputData.getBoolean(KEY_FORCE_RUN, false)
            val batch = ProbePriorityScheduler.selectBatch(
                candidates = candidates,
                nowMs = nowMs,
                maxCount = MAX_URLS_PER_RUN,
                minOverdueRatio = if (forceRun) 0.0 else 0.85,
            )

            if (batch.isEmpty()) {
                log.i("后台巡检跳过：共 ${candidates.size} 条候选源均在新鲜期内")
                BackgroundProbeScheduler.markLastRun(nowMs)
                return@withContext Result.success()
            }

            log.i("开始后台静默巡检：候选 ${candidates.size} 条，本轮计划探测 ${batch.size} 条")

            val globalSem = Semaphore(GLOBAL_CONCURRENCY)
            val hostMutexes = ConcurrentHashMap<String, Mutex>()
            val hostLastEndMs = ConcurrentHashMap<String, Long>()
            val totalBytes = AtomicLong(0L)
            val successCount = AtomicLong(0L)
            val failCount = AtomicLong(0L)
            val probedCount = AtomicLong(0L)

            coroutineScope {
                val jobs = batch.map { item ->
                    async {
                        if (isStopped || BackgroundProbeScheduler.isPlayerForeground()) return@async
                        if (totalBytes.get() >= MAX_BYTES_PER_RUN) return@async
                        if (SystemClock.elapsedRealtime() - startedElapsedMs >= MAX_WALL_TIME_MS) return@async

                        val host = item.candidate.url.urlHost().ifBlank { "default" }
                        val hostMutex = hostMutexes.computeIfAbsent(host) { Mutex() }

                        globalSem.withPermit {
                            hostMutex.withLock {
                                if (isStopped || BackgroundProbeScheduler.isPlayerForeground()) return@withLock
                                if (totalBytes.get() >= MAX_BYTES_PER_RUN) return@withLock
                                if (SystemClock.elapsedRealtime() - startedElapsedMs >= MAX_WALL_TIME_MS) return@withLock

                                // 同域名限频，避免触发 CDN 限流或互相抢带宽污染 TTFB
                                val lastHostTs = hostLastEndMs[host] ?: 0L
                                val waitMs = PER_HOST_MIN_GAP_MS - (SystemClock.elapsedRealtime() - lastHostTs)
                                if (waitMs > 0L) delay(waitMs)
                                if (isStopped || BackgroundProbeScheduler.isPlayerForeground()) return@withLock

                                val probeResult = if (item.candidate.urlType == UrlPerfStatsEntity.TYPE_EPG) {
                                    UrlStreamProber.probeEpg(item.candidate.url)
                                } else {
                                    UrlStreamProber.probeStream(
                                        url = item.candidate.url,
                                        headers = headersByUrl[item.candidate.url].orEmpty(),
                                    )
                                }
                                hostLastEndMs[host] = SystemClock.elapsedRealtime()
                                totalBytes.addAndGet(probeResult.bytesRead)
                                probedCount.incrementAndGet()
                                if (probeResult.success) successCount.incrementAndGet() else failCount.incrementAndGet()

                                AppStores.perfStats.recordProbeResult(
                                    url = item.candidate.url,
                                    urlType = item.candidate.urlType,
                                    result = probeResult,
                                    nowMs = System.currentTimeMillis(),
                                )
                            }
                        }
                    }
                }
                jobs.awaitAll()
            }

            val elapsedSec = (SystemClock.elapsedRealtime() - startedElapsedMs) / 1000.0
            val mb = totalBytes.get() / (1024.0 * 1024.0)
            log.i(
                "后台静默巡检结束：实测 ${probedCount.get()}/${batch.size} 条，" +
                    "成功 ${successCount.get()}，失败 ${failCount.get()}，" +
                    "内存流量 ${"%.2f".format(mb)} MB（零落盘），耗时 ${"%.1f".format(elapsedSec)}s"
            )
            if (probedCount.get() > 0L && !BackgroundProbeScheduler.isPlayerForeground()) {
                BackgroundProbeScheduler.markLastRun(System.currentTimeMillis())
            }
            Result.success()
        } catch (e: CancellationException) {
            log.i("后台静默巡检已取消（让路前台播放）")
            throw e
        } catch (e: Exception) {
            log.w("后台静默巡检异常结束", e)
            Result.success()
        }
    }

    companion object {
        const val KEY_FORCE_RUN = "force_run"
        private const val GLOBAL_CONCURRENCY = 2
        private const val PER_HOST_MIN_GAP_MS = 500L
        private const val MAX_URLS_PER_RUN = 60
        private const val MAX_BYTES_PER_RUN = 30L * 1024L * 1024L
        private const val MAX_WALL_TIME_MS = 180_000L
    }
}

/**
 * 后台巡检统一调度入口（跨主进程与 `:player` 进程安全协作）。
 */
object BackgroundProbeScheduler {
    private val log = Logger.create("PerfProbe")

    private const val PERIODIC_WORK_NAME = "mytv_daily_url_perf_probe"
    private const val EXIT_WORK_NAME = "mytv_exit_url_perf_probe"
    private const val TAG_EXIT_PROBE = "mytv_exit_probe"
    private const val TAG_PERIODIC_PROBE = "mytv_periodic_probe"

    private const val SP_KEY_LAST_PROBE_RUN_MS = "PERF_PROBE_LAST_RUN_MS"
    private const val SP_KEY_PLAYER_FOREGROUND = "PERF_PROBE_PLAYER_FG"
    private const val EXIT_MIN_INTERVAL_MS = 12L * TimeDecayedMath.HOUR_MS

    fun isPlayerForeground(): Boolean =
        runCatching { SP.getBoolean(SP_KEY_PLAYER_FOREGROUND, false) }.getOrDefault(false)

    fun markLastRun(nowMs: Long) {
        runCatching { SP.putLong(SP_KEY_LAST_PROBE_RUN_MS, nowMs) }
    }

    /** 每日静默定时巡检（应用主进程启动时幂等注册） */
    fun schedulePeriodic(context: Context) {
        if (MyTVApplication.isDeviceProtectedContext) return
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<BackgroundProbeWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .addTag(TAG_PERIODIC_PROBE)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        }.onFailure {
            log.w("注册每日后台巡检任务失败", it)
        }
    }

    /** 播放页进入前台：立刻取消尚未执行或进行中的退后台巡检，100% 让路前台看电视 */
    fun onPlayerForeground(context: Context) {
        runCatching { SP.putBoolean(SP_KEY_PLAYER_FOREGROUND, true) }
        if (MyTVApplication.isDeviceProtectedContext) return
        runCatching {
            WorkManager.getInstance(context.applicationContext).cancelAllWorkByTag(TAG_EXIT_PROBE)
        }
    }

    /** 播放页退回桌面：若距上次巡检 >= 12 小时，延时 12 秒在后台顺手跑一轮轻量巡检 */
    fun onPlayerBackground(context: Context, forceImmediateForDiag: Boolean = false) {
        runCatching { SP.putBoolean(SP_KEY_PLAYER_FOREGROUND, false) }
        if (MyTVApplication.isDeviceProtectedContext) return
        val lastRun = runCatching { SP.getLong(SP_KEY_LAST_PROBE_RUN_MS, 0L) }.getOrDefault(0L)
        val nowMs = System.currentTimeMillis()
        if (!forceImmediateForDiag && nowMs - lastRun < EXIT_MIN_INTERVAL_MS) return

        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val reqBuilder = OneTimeWorkRequestBuilder<BackgroundProbeWorker>()
                .setConstraints(constraints)
                .addTag(TAG_EXIT_PROBE)
            if (!forceImmediateForDiag) {
                reqBuilder.setInitialDelay(12, TimeUnit.SECONDS)
            }
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                EXIT_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                reqBuilder.build(),
            )
            log.i("已预约退回桌面后的后台静默巡检")
        }.onFailure {
            log.w("预约退回桌面后台巡检失败", it)
        }
    }
}
