package com.github.mytv.core.data.perf

import com.github.mytv.core.data.entities.channel.ChannelLine
import com.github.mytv.core.data.entities.epgsource.EpgSource
import com.github.mytv.core.data.local.dao.PerfStatsDao
import com.github.mytv.core.data.local.entities.ChannelWatchStatsEntity
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity
import com.github.mytv.core.data.utils.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 运行态统计与智能选线仓库：
 * - 持久化在 Room `mytv-data.db`（WAL 模式，主进程巡检与 `:player` 进程实播共享同一数据库）；
 * - 内存保留轻量 `ConcurrentHashMap` 快照，换台/选线主线程读取为纯 O(1) 零阻塞操作；
 * - 所有写入在 `Dispatchers.IO` 串行落库，绝不阻塞 UI。
 */
class PerfStatsRepository(
    private val dao: PerfStatsDao,
) {
    private val log = Logger.create("PerfStats")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private val urlStatsCache = ConcurrentHashMap<String, UrlPerfStatsEntity>()
    private val watchStatsCache = ConcurrentHashMap<String, ChannelWatchStatsEntity>()
    private val _urlScoreUpdates = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 32)
    val urlScoreUpdates: kotlinx.coroutines.flow.SharedFlow<String> = _urlScoreUpdates

    @Volatile
    private var loadedOnce = false

    init {
        refreshFromDbAsync()
    }

    fun refreshFromDbAsync() {
        ioScope.launch { refreshFromDb() }
    }

    suspend fun refreshFromDb() {
        runCatching {
            val nowMs = System.currentTimeMillis()
            val urls = dao.getAllUrlPerfStats()
            val watches = dao.getAllChannelWatchStats()
            urlStatsCache.clear()
            for (u in urls) {
                urlStatsCache[u.url] = u.copy(qualityScore = UrlQualityScorer.score(u, nowMs))
            }
            watchStatsCache.clear()
            for (w in watches) watchStatsCache[w.channelName] = w
            loadedOnce = true
        }.onFailure {
            log.w("加载运行态统计失败", it)
        }
    }

    fun getUrlStatCached(url: String): UrlPerfStatsEntity? = urlStatsCache[url]

    fun getAllUrlStatsCached(): List<UrlPerfStatsEntity> = urlStatsCache.values.toList()

    fun getAllChannelWatchStatsCached(): List<ChannelWatchStatsEntity> = watchStatsCache.values.toList()

    enum class ChannelQualityTier { UNPROBED, GOOD, FAIR, POOR }

    fun scoreOf(url: String): Double =
        urlStatsCache[url]?.qualityScore ?: UrlQualityScorer.UNPROBED_SCORE

    /**
     * 频道列表右侧指示点分级：取该频道所有已探测线路中的最高分。
     * - 无任何探测/实播样本 -> UNPROBED（灰色）
     * - 最高分 >= 68 -> GOOD（绿色）
     * - 最高分 < 35 -> POOR（暗红色）
     * - 其余 -> FAIR（淡米黄色）
     */
    fun getChannelQualityTier(lineList: List<ChannelLine>): ChannelQualityTier {
        var bestScore: Double? = null
        for (line in lineList) {
            val stat = urlStatsCache[line.url] ?: continue
            if (!UrlQualityScorer.hasAnySample(stat)) continue
            val s = stat.qualityScore
            if (bestScore == null || s > bestScore) bestScore = s
        }
        val best = bestScore ?: return ChannelQualityTier.UNPROBED
        return when {
            best >= 68.0 -> ChannelQualityTier.GOOD
            best < 35.0 -> ChannelQualityTier.POOR
            else -> ChannelQualityTier.FAIR
        }
    }

    fun isUnusableForUser(url: String): Boolean =
        UrlQualityScorer.isUnusableForUser(urlStatsCache[url])

    /**
     * 供用户日常左右键切换与信息栏展示的“可用线路”索引列表（按质量分降序）：
     * - 剔除已判定为不可用的源（连续失败 >= 2 次或综合分 <= 15）；
     * - 至少保留相对最好的 1 条，避免整台无路可播；
     * - 被剔除的源仍保留在 M3U 中，后台巡检恢复后自动重新进入列表。
     */
    fun usableLineIndicesForUser(
        lineList: List<ChannelLine>,
        disabledUrlList: Set<String>,
        playableUrlList: Set<String>,
        playableHostList: Set<String>,
    ): List<Int> {
        val ranked = rankAvailableLineIndices(lineList, disabledUrlList, playableUrlList, playableHostList)
        if (ranked.size <= 1) return ranked
        val healthy = ranked.filter { !isUnusableForUser(lineList[it].url) }
        return if (healthy.isNotEmpty()) healthy else listOf(ranked.first())
    }

    /**
     * 按运行态质量分对频道线路排序（返回按得分降序排列的合法线路索引列表）。
     * - 禁用线路永远排除；
     * - 同分或都未测过时，沿用原有 playableUrl / playableHost 与 M3U 原始顺序，完全兼容旧行为。
     */
    fun rankAvailableLineIndices(
        lineList: List<ChannelLine>,
        disabledUrlList: Set<String>,
        playableUrlList: Set<String>,
        playableHostList: Set<String>,
    ): List<Int> {
        if (lineList.isEmpty()) return emptyList()
        val eligible = lineList.indices.filter { lineList[it].url !in disabledUrlList }
        if (eligible.size <= 1) return eligible

        return eligible.sortedWith { a, b ->
            val lineA = lineList[a]
            val lineB = lineList[b]
            val statA = urlStatsCache[lineA.url]
            val statB = urlStatsCache[lineB.url]
            val scoreA = statA?.qualityScore ?: fallbackPriorScore(lineA.url, playableUrlList, playableHostList)
            val scoreB = statB?.qualityScore ?: fallbackPriorScore(lineB.url, playableUrlList, playableHostList)
            val cmp = scoreB.compareTo(scoreA)
            if (cmp != 0) cmp else a.compareTo(b)
        }
    }

    /**
     * 若当前频道中存在评分明显高于当前线路（>= [minScoreDelta]，默认 5 分）的已探测备选线路，
     * 返回最优备选线路索引；否则返回 null，避免分数接近时来回抖动切换。
     */
    fun findBetterLineIndexIfSignificantlyHigher(
        lineList: List<ChannelLine>,
        currentLineIdx: Int,
        disabledUrlList: Set<String>,
        playableUrlList: Set<String>,
        playableHostList: Set<String>,
        minScoreDelta: Double = 5.0,
        excludeUrl: String? = null,
    ): Int? {
        if (lineList.size <= 1 || currentLineIdx !in lineList.indices) return null
        val ranked = usableLineIndicesForUser(lineList, disabledUrlList, playableUrlList, playableHostList)
        val bestIdx = ranked.firstOrNull { idx ->
            idx != currentLineIdx && lineList[idx].url != excludeUrl
        } ?: return null

        val bestStat = urlStatsCache[lineList[bestIdx].url] ?: return null
        if (!UrlQualityScorer.hasAnySample(bestStat)) return null
        val curUrl = lineList[currentLineIdx].url
        val curScore = urlStatsCache[curUrl]?.qualityScore
            ?: fallbackPriorScore(curUrl, playableUrlList, playableHostList)

        return if (bestStat.qualityScore - curScore >= minScoreDelta) bestIdx else null
    }

    private fun fallbackPriorScore(
        url: String,
        playableUrlList: Set<String>,
        playableHostList: Set<String>,
    ): Double = when {
        url in playableUrlList -> UrlQualityScorer.UNPROBED_SCORE + 2.0
        extractHost(url) in playableHostList -> UrlQualityScorer.UNPROBED_SCORE + 1.0
        else -> UrlQualityScorer.UNPROBED_SCORE
    }

    private fun extractHost(url: String): String =
        runCatching { java.net.URI(url).host.orEmpty() }
            .getOrDefault("")
            .ifBlank { url.substringAfter("://", "").substringBefore('/').substringBefore(':') }

    /** 多 EPG 源时按运行态评分降序优选（未测过保持原顺序） */
    fun rankEpgSources(sources: List<EpgSource>): List<EpgSource> {
        if (sources.size <= 1) return sources
        return sources.withIndex()
            .sortedWith { a, b ->
                val sa = scoreOf(a.value.url)
                val sb = scoreOf(b.value.url)
                val cmp = sb.compareTo(sa)
                if (cmp != 0) cmp else a.index.compareTo(b.index)
            }
            .map { it.value }
    }

    /** 记录有效频道观看（durationMs < 15s 自动忽略，避免快速翻台污染热度） */
    fun recordChannelWatchAsync(channelName: String, durationMs: Long, nowMs: Long = System.currentTimeMillis()) {
        if (channelName.isBlank()) return
        val delta = TimeDecayedMath.watchDeltaWeight(durationMs)
        if (delta <= 0.0) return
        ioScope.launch {
            writeMutex.withLock {
                runCatching {
                    val prev = dao.getChannelWatchStat(channelName) ?: watchStatsCache[channelName]
                    val newHeat = TimeDecayedMath.updateWatchHeat(
                        prevScore = prev?.heatScore ?: 0.0,
                        prevUpdatedMs = prev?.lastWatchedAtMs ?: 0L,
                        deltaWeight = delta,
                        nowMs = nowMs,
                    )
                    val updated = ChannelWatchStatsEntity(
                        channelName = channelName,
                        heatScore = newHeat,
                        watchCount = (prev?.watchCount ?: 0) + 1,
                        totalWatchMs = (prev?.totalWatchMs ?: 0L) + durationMs,
                        lastWatchedAtMs = nowMs,
                    )
                    dao.upsertChannelWatchStat(updated)
                    watchStatsCache[channelName] = updated
                }.onFailure {
                    log.w("写入频道观看热度失败: $channelName", it)
                }
            }
        }
    }

    /** 实播首帧成功：记录起播时延 + 可用率 + 1 */
    fun recordPlaybackReadyAsync(url: String, startupLatencyMs: Long?, nowMs: Long = System.currentTimeMillis()) {
        if (url.isBlank()) return
        ioScope.launch {
            updateUrlStatLocked(
                url = url,
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = nowMs,
                latencyMs = startupLatencyMs?.takeIf { it in 10L..30_000L },
                success = true,
                isPlayback = true,
            )
        }
    }

    /** 实播阶段性稳定性统计：记录每分钟卡顿秒数、实测码率（kbps）、实播分辨率，并按采样时间跨度折算权重 */
    fun recordPlaybackStabilityAsync(
        url: String,
        stutterSecPerMin: Double,
        bitrateKbps: Double? = null,
        videoWidth: Int? = null,
        videoHeight: Int? = null,
        windowDurationMs: Long = 25_000L,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (url.isBlank()) return
        // 5 分钟连续播放折算为基准权重 1.0，25 秒周期采样仅占 ~0.083，避免高频刷新冲掉历史基线
        val weight = (windowDurationMs.toDouble() / 300_000.0).coerceIn(0.05, 3.0)
        ioScope.launch {
            updateUrlStatLocked(
                url = url,
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = nowMs,
                speedKbps = bitrateKbps?.takeIf { it in 50.0..50_000.0 },
                stutterSecPerMin = stutterSecPerMin.coerceAtLeast(0.0),
                success = stutterSecPerMin < 2.0,
                isPlayback = true,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                sampleWeight = weight,
            )
        }
    }

    /** 实播失败/停滞重载：记录失败并递增连续失败计数 */
    fun recordPlaybackFailureAsync(
        url: String,
        reason: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (url.isBlank()) return
        ioScope.launch {
            updateUrlStatLocked(
                url = url,
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = nowMs,
                success = false,
                isPlayback = true,
                errorMessage = reason,
            )
        }
    }

    /** EPG 实际拉取结果记录 */
    fun recordEpgFetchAsync(
        url: String,
        success: Boolean,
        latencyMs: Long? = null,
        speedKbps: Double? = null,
        error: String? = null,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (url.isBlank() || !url.startsWith("http", ignoreCase = true)) return
        ioScope.launch {
            updateUrlStatLocked(
                url = url,
                urlType = UrlPerfStatsEntity.TYPE_EPG,
                nowMs = nowMs,
                latencyMs = latencyMs,
                speedKbps = speedKbps,
                success = success,
                isProbe = false,
                errorMessage = error,
            )
        }
    }

    /** 后台静默探测结果写回（挂起函数，便于 Worker 顺序落库） */
    suspend fun recordProbeResult(
        url: String,
        urlType: String,
        result: UrlProbeResult,
        nowMs: Long = System.currentTimeMillis(),
    ): UrlPerfStatsEntity? = updateUrlStatLocked(
        url = url,
        urlType = urlType,
        nowMs = nowMs,
        latencyMs = if (result.success) result.latencyMs else null,
        speedKbps = if (result.success) result.speedKbps else null,
        success = result.success,
        isProbe = true,
        errorMessage = result.error,
        videoWidth = result.videoWidth,
        videoHeight = result.videoHeight,
    )

    private suspend fun updateUrlStatLocked(
        url: String,
        urlType: String,
        nowMs: Long,
        latencyMs: Long? = null,
        speedKbps: Double? = null,
        stutterSecPerMin: Double? = null,
        success: Boolean? = null,
        isProbe: Boolean = false,
        isPlayback: Boolean = false,
        errorMessage: String? = null,
        videoWidth: Int? = null,
        videoHeight: Int? = null,
        sampleWeight: Double = 1.0,
    ): UrlPerfStatsEntity? = writeMutex.withLock {
        runCatching {
            val prev = dao.getUrlPerfStat(url) ?: urlStatsCache[url]
            val updated = UrlQualityScorer.applySample(
                existing = prev,
                url = url,
                urlType = urlType,
                nowMs = nowMs,
                latencyMs = latencyMs,
                speedKbps = speedKbps,
                stutterSecPerMin = stutterSecPerMin,
                success = success,
                isProbe = isProbe,
                isPlayback = isPlayback,
                errorMessage = errorMessage,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                sampleWeight = sampleWeight,
            )
            dao.upsertUrlPerfStat(updated)
            urlStatsCache[url] = updated
            _urlScoreUpdates.tryEmit(url)
            updated
        }.onFailure {
            log.w("写入 URL 性能统计失败: $url", it)
        }.getOrNull()
    }

    /**
     * 生成供 `adb shell dumpsys activity` / `logcat` 排查使用的可读报表（零网络端口）。
     */
    fun formatDumpSummary(maxChannels: Int = 30, maxUrls: Int = 80): String {
        val nowMs = System.currentTimeMillis()
        val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.US)
        val sb = StringBuilder(2048)

        val watches = watchStatsCache.values.toList()
        val normHeat = TimeDecayedMath.normalizedChannelHeatMap(watches, nowMs)
        val sortedWatches = watches.sortedByDescending { normHeat[it.channelName] ?: 0.0 }

        sb.appendLine("=== MyTV Runtime PerfStats (channels=${watches.size}, urls=${urlStatsCache.size}) ===")
        sb.appendLine("-- Top Watched Channels (decayed) --")
        if (sortedWatches.isEmpty()) {
            sb.appendLine("  (none yet)")
        } else {
            for (ch in sortedWatches.take(maxChannels)) {
                val nh = normHeat[ch.channelName] ?: 0.0
                val mins = ch.totalWatchMs / 60_000L
                val last = if (ch.lastWatchedAtMs > 0) fmt.format(Date(ch.lastWatchedAtMs)) else "-"
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "  %-16s norm=%.2f heat=%.2f count=%d total=%dm last=%s",
                        ch.channelName, nh, ch.heatScore, ch.watchCount, mins, last,
                    )
                )
            }
        }

        val sortedUrls = urlStatsCache.values.sortedWith(
            compareBy<UrlPerfStatsEntity> { it.urlType != UrlPerfStatsEntity.TYPE_EPG }
                .thenByDescending { it.qualityScore }
        )
        sb.appendLine("-- URL Performance Scores (P90 lat / P10 spd / P90 stutter) --")
        if (sortedUrls.isEmpty()) {
            sb.appendLine("  (none yet)")
        } else {
            for (u in sortedUrls.take(maxUrls)) {
                val p90Lat = UrlQualityScorer.p90LatencyMs(u)?.let { "${it.toInt()}ms" } ?: "-"
                val p10Spd = UrlQualityScorer.p10SpeedKbps(u)?.let { "${it.toInt()}kbps" } ?: "-"
                val p90St = UrlQualityScorer.p90StutterSecPerMin(u)?.let { String.format(Locale.US, "%.2fs/m", it) } ?: "-"
                val avail = if (u.availWSum > 1e-9) String.format(Locale.US, "%.0f%%", u.availMean * 100.0) else "-"
                val probed = if (u.lastProbedAtMs > 0) fmt.format(Date(u.lastProbedAtMs)) else "-"
                val errSuffix = u.lastError?.takeIf { it.isNotBlank() }?.let { " err=$it" }.orEmpty()
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "  [%s] score=%5.1f avail=%4s fail=%d latP90=%-7s spdP10=%-9s stutP90=%-7s probed=%s %s%s",
                        u.urlType.take(3), u.qualityScore, avail, u.consecutiveFailures,
                        p90Lat, p10Spd, p90St, probed, u.url, errSuffix,
                    )
                )
            }
        }
        return sb.toString()
    }
}
