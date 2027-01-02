package com.github.mytv.core.data.perf

import com.github.mytv.core.data.local.entities.ChannelWatchStatsEntity
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 连续时间指数衰减统计与打分引擎（纯 Kotlin，无 Android 依赖，便于单元测试）。
 *
 * 设计要点：
 * 1. 观看热度与 URL 性能统一采用连续时间半衰期衰减 `2^(-dt / H)`，O(1) 标量存储。
 * 2. 长时间不开电视（如出差一个月）：
 *    - 频道观看热度对单次空窗期做上限截断（默认最多按 7 天衰减），完整保留个人看台习惯；
 *    - URL 性能的 mean/variance 不会随时间归零，仅衰减置信权重 wSum，回来后首次新探测立即占主导。
 * 3. 「播放质量分」与「巡检优先级」彻底解耦：
 *    - 质量分按「高码率画质优先 (40%) + 卡顿稳定 (35%) + 首包时延 (25%)」乘以可用率门控，不受久未扫描影响；
 *    - 巡检优先级按「距上次扫描时长 / 目标周期」排序，保证热门高分源高频保鲜，冷门/低分源也不会饿死。
 */
object TimeDecayedMath {
    const val Z_P90: Double = 1.2815515655446004
    const val HOUR_MS: Long = 3_600_000L
    const val DAY_MS: Long = 24L * HOUR_MS

    /** URL 性能快衰减半衰期：2.5 天（对近期实测敏感） */
    const val FAST_HALF_LIFE_MS: Double = 2.5 * DAY_MS
    const val PERF_HALF_LIFE_MS: Double = FAST_HALF_LIFE_MS

    /** URL 性能慢衰减半衰期：21 天（长期历史基线，受短期波动影响小） */
    const val SLOW_HALF_LIFE_MS: Double = 21.0 * DAY_MS

    /** 长期基线融合权重：随时间推移快权重衰减后，平滑回归到长期基线 */
    const val BASELINE_BLEND_WEIGHT: Double = 0.5

    /** 频道观看热度半衰期：14 天 */
    const val WATCH_HALF_LIFE_DAYS: Double = 14.0

    /** 单次未开机空窗期的最大衰减天数：防止出差一个月把老偏好全部抹平 */
    const val WATCH_MAX_GAP_DAYS: Double = 7.0

    /** 连续换台路过不计入观看：实际播放达到 15 秒才计为有效观看 */
    const val MIN_VALID_WATCH_MS: Long = 15_000L

    data class DecayedMetric(
        val wSum: Double,
        val mean: Double,
        val variance: Double,
        val lastUpdatedMs: Long,
    ) {
        val stdDev: Double get() = sqrt(variance.coerceAtLeast(0.0))

        /** 90 百分位上界（越小越好的指标：如每分钟卡顿秒数） */
        fun p90Upper(): Double = mean + Z_P90 * stdDev

        /** 10 百分位下界（越大越好的指标：90% 情况下可保底达到的下载速度） */
        fun p10Lower(): Double = (mean - Z_P90 * stdDev).coerceAtLeast(0.0)

        /** 对数正态 90 百分位上界（用于右偏时延 ln(ms)） */
        fun p90LogNormal(): Double = exp(mean + Z_P90 * stdDev)

        fun update(
            sample: Double,
            nowMs: Long,
            halfLifeMs: Double = PERF_HALF_LIFE_MS,
            sampleWeight: Double = 1.0,
        ): DecayedMetric {
            val w = sampleWeight.coerceAtLeast(0.05)
            if (wSum <= 1e-9 || lastUpdatedMs <= 0L) {
                return DecayedMetric(wSum = w, mean = sample, variance = 0.0, lastUpdatedMs = nowMs)
            }
            val dt = (nowMs - lastUpdatedMs).coerceAtLeast(0L).toDouble()
            val decay = 2.0.pow(-dt / halfLifeMs)
            val wOld = (wSum * decay).coerceAtLeast(0.0)
            val newWSum = wOld + w
            val alpha = (w / newWSum).coerceIn(0.0, 1.0)
            val delta = sample - mean
            val newMean = mean + alpha * delta
            val newVar = ((1.0 - alpha) * (variance + alpha * delta * delta)).coerceAtLeast(0.0)
            return DecayedMetric(
                wSum = newWSum,
                mean = newMean,
                variance = newVar,
                lastUpdatedMs = nowMs,
            )
        }
    }

    /** 有效观看时长折算为本次热度增量（封顶 3.0，防止挂机一晚拉偏权重） */
    fun watchDeltaWeight(durationMs: Long): Double {
        if (durationMs < MIN_VALID_WATCH_MS) return 0.0
        val minutes = durationMs.toDouble() / 60_000.0
        return 1.0 + min(minutes / 30.0, 2.0)
    }

    /** 连续时间衰减更新频道观看热度（对长时间未开电视的空窗期做上限截断） */
    fun updateWatchHeat(
        prevScore: Double,
        prevUpdatedMs: Long,
        deltaWeight: Double,
        nowMs: Long,
        halfLifeDays: Double = WATCH_HALF_LIFE_DAYS,
        maxGapDays: Double = WATCH_MAX_GAP_DAYS,
    ): Double {
        if (prevScore <= 0.0 || prevUpdatedMs <= 0L) return deltaWeight.coerceAtLeast(0.0)
        val rawDays = (nowMs - prevUpdatedMs).coerceAtLeast(0L).toDouble() / DAY_MS
        val effectiveDays = min(rawDays, maxGapDays)
        val decayed = prevScore * 2.0.pow(-effectiveDays / halfLifeDays)
        return (decayed + deltaWeight).coerceAtLeast(0.0)
    }

    /** 计算所有频道在当前时刻的相对归一化热度 [0.0, 1.0]（用于巡检优先级，绝不因空窗期绝对值过小失真） */
    fun normalizedChannelHeatMap(
        stats: List<ChannelWatchStatsEntity>,
        nowMs: Long,
    ): Map<String, Double> {
        if (stats.isEmpty()) return emptyMap()
        val effective = HashMap<String, Double>(stats.size)
        var maxHeat = 0.0
        for (item in stats) {
            val h = updateWatchHeat(
                prevScore = item.heatScore,
                prevUpdatedMs = item.lastWatchedAtMs,
                deltaWeight = 0.0,
                nowMs = nowMs,
            )
            effective[item.channelName] = h
            if (h > maxHeat) maxHeat = h
        }
        if (maxHeat <= 1e-9) return effective.mapValues { 0.0 }
        return effective.mapValues { (_, v) -> (v / maxHeat).coerceIn(0.0, 1.0) }
    }
}

/**
 * URL 播放质量评分器（0..100，高码率画质优先 + 稳定性 + 首包时延 + 可用率熔断）。
 */
object UrlQualityScorer {
    const val UNPROBED_SCORE = UrlPerfStatsEntity.DEFAULT_UNPROBED_SCORE
    const val CIRCUIT_BREAKER_FAILURES = 3
    /** 连续失败达到 2 次或综合分低于 15 分即视为当前不可用，日常左右键切线时自动隔离（M3U 中仍保留供后台复检） */
    const val QUARANTINE_FAILURES = 2
    const val QUARANTINE_SCORE_THRESHOLD = 15.0

    fun isUnusableForUser(entity: UrlPerfStatsEntity?): Boolean {
        if (entity == null) return false
        if (entity.consecutiveFailures >= QUARANTINE_FAILURES) return true
        return entity.availWSum > 1e-9 && entity.qualityScore <= QUARANTINE_SCORE_THRESHOLD
    }

    private fun effectiveMean(
        fastWSum: Double,
        fastMean: Double,
        slowWSum: Double,
        slowMean: Double,
        lastUpdatedMs: Long,
        nowMs: Long,
    ): Double? {
        if (fastWSum <= 1e-9 || lastUpdatedMs <= 0L) return null
        val dt = (nowMs - lastUpdatedMs).coerceAtLeast(0L).toDouble()
        val wEff = fastWSum * 2.0.pow(-dt / TimeDecayedMath.FAST_HALF_LIFE_MS)
        if (slowWSum <= 1e-9) return fastMean
        return (wEff * fastMean + TimeDecayedMath.BASELINE_BLEND_WEIGHT * slowMean) /
            (wEff + TimeDecayedMath.BASELINE_BLEND_WEIGHT)
    }

    fun p90LatencyMs(entity: UrlPerfStatsEntity, nowMs: Long = System.currentTimeMillis()): Double? {
        val effLog = effectiveMean(
            fastWSum = entity.latencyLogWSum,
            fastMean = entity.latencyLogMean,
            slowWSum = entity.latencySlowWSum,
            slowMean = entity.latencySlowMean,
            lastUpdatedMs = entity.latencyUpdatedMs,
            nowMs = nowMs,
        ) ?: return null
        return exp(effLog)
    }

    fun p10SpeedKbps(entity: UrlPerfStatsEntity, nowMs: Long = System.currentTimeMillis()): Double? =
        effectiveMean(
            fastWSum = entity.speedWSum,
            fastMean = entity.speedMeanKbps,
            slowWSum = entity.speedSlowWSum,
            slowMean = entity.speedSlowMeanKbps,
            lastUpdatedMs = entity.speedUpdatedMs,
            nowMs = nowMs,
        )?.coerceAtLeast(0.0)

    fun p90StutterSecPerMin(entity: UrlPerfStatsEntity, nowMs: Long = System.currentTimeMillis()): Double? =
        effectiveMean(
            fastWSum = entity.stutterWSum,
            fastMean = entity.stutterMeanSecPerMin,
            slowWSum = entity.stutterSlowWSum,
            slowMean = entity.stutterSlowMeanSecPerMin,
            lastUpdatedMs = entity.stutterUpdatedMs,
            nowMs = nowMs,
        )?.coerceAtLeast(0.0)

    fun hasAnySample(entity: UrlPerfStatsEntity?): Boolean {
        if (entity == null) return false
        return entity.latencyLogWSum > 1e-9 ||
            entity.speedWSum > 1e-9 ||
            entity.stutterWSum > 1e-9 ||
            entity.availWSum > 1e-9
    }

    /**
     * 分辨率乘法因子（[0.32, 1.0]）：
     * 电视屏显为 HD/1080p，达到 1080p 即给满分 1.0，更高分辨率（4K/8K）不再额外加分；
     * 极低分辨率（如 360p）会显著拉低整条流得分。
     */
    fun resolutionScore(videoHeight: Int): Double = when {
        videoHeight >= 1080 -> 1.0
        videoHeight >= 720 -> 0.90
        videoHeight >= 480 -> 0.65
        videoHeight > 0 -> 0.32
        else -> 0.90
    }

    fun score(entity: UrlPerfStatsEntity?, nowMs: Long = System.currentTimeMillis()): Double {
        if (entity == null) return UNPROBED_SCORE
        if (!hasAnySample(entity)) return UNPROBED_SCORE

        // 连续失败 >= 3 次直接触发熔断垫底，避免换台浪费等待时间
        if (entity.consecutiveFailures >= CIRCUIT_BREAKER_FAILURES) {
            return (5.0 * exp(-0.3 * (entity.consecutiveFailures - CIRCUIT_BREAKER_FAILURES)))
                .coerceIn(0.1, 5.0)
        }

        val avail = if (entity.availWSum > 1e-9) entity.availMean.coerceIn(0.0, 1.0) else 0.85
        val availGate = avail.pow(1.25).coerceAtLeast(1e-6)

        val effLat = p90LatencyMs(entity, nowMs)
        val fLatency = if (effLat != null) {
            // 对数归一化后做幂次校准：<=350ms -> 1.0, 1000ms -> ~0.94, 4000ms -> ~0.42, >=5500ms -> 0.22
            val clamped = effLat.coerceIn(350.0, 5500.0)
            val x = (ln(clamped) - ln(350.0)) / (ln(5500.0) - ln(350.0))
            (1.0 - 0.78 * x.pow(2.0)).coerceIn(0.22, 1.0)
        } else {
            0.85
        }

        val effSpeed = p10SpeedKbps(entity, nowMs)
        val fSpeed = if (effSpeed != null) {
            // >=10000kbps -> 1.0, 2500kbps -> ~0.89, 800kbps -> ~0.62, <=300kbps -> 0.22
            val clamped = effSpeed.coerceIn(300.0, 10_000.0)
            val x = (ln(10_000.0) - ln(clamped)) / (ln(10_000.0) - ln(300.0))
            (1.0 - 0.78 * x.pow(1.7)).coerceIn(0.22, 1.0)
        } else {
            0.85
        }

        // 单次偶发失败做轻度惩罚但不熔断
        val failurePenalty = when (entity.consecutiveFailures) {
            1 -> 0.75
            2 -> 0.45
            else -> 1.0
        }

        // 全乘法关系（对数域直接相加）：任意单项极差都会把总分拉入低分区，不再被其他高分项掩盖
        val logScore = if (entity.urlType == UrlPerfStatsEntity.TYPE_EPG) {
            ln(100.0) + ln(availGate) + ln(failurePenalty) + 0.85 * ln(fLatency) + 0.75 * ln(fSpeed)
        } else {
            val effStutter = p90StutterSecPerMin(entity, nowMs)
            val fStutter = if (effStutter != null) {
                // 0 s/min -> 1.0, 2 s/min -> 0.67, 6 s/min -> 0.30, >=10 s/min -> 0.15
                exp(-effStutter / 5.0).coerceIn(0.15, 1.0)
            } else {
                // 尚无实播卡顿记录时给偏乐观中性分，等实播逐步校准
                0.94
            }
            val fRes = resolutionScore(entity.videoHeight).coerceIn(0.32, 1.0)
            ln(100.0) + ln(availGate) + ln(failurePenalty) + ln(fLatency) + ln(fSpeed) + ln(fStutter) + ln(fRes)
        }

        return exp(logScore).coerceIn(0.0, 100.0)
    }

    /**
     * 更新单个实体（纯函数，便于测试和原子写回 Room）。
     */
    fun applySample(
        existing: UrlPerfStatsEntity?,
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
    ): UrlPerfStatsEntity {
        val base = existing ?: UrlPerfStatsEntity(url = url, urlType = urlType)
        var next = base.copy(urlType = urlType)
        val w = sampleWeight.coerceIn(0.05, 3.0)
        if (videoWidth != null && videoWidth > 0 && videoHeight != null && videoHeight > 0) {
            next = next.copy(videoWidth = videoWidth, videoHeight = videoHeight)
        }

        if (latencyMs != null && latencyMs > 0L) {
            val logLat = ln(latencyMs.coerceIn(5L, 60_000L).toDouble())
            val fast = TimeDecayedMath.DecayedMetric(
                wSum = next.latencyLogWSum,
                mean = next.latencyLogMean,
                variance = 0.0,
                lastUpdatedMs = next.latencyUpdatedMs,
            ).update(logLat, nowMs, TimeDecayedMath.FAST_HALF_LIFE_MS, w)
            val slow = TimeDecayedMath.DecayedMetric(
                wSum = next.latencySlowWSum.takeIf { it > 1e-9 } ?: next.latencyLogWSum,
                mean = if (next.latencySlowWSum > 1e-9) next.latencySlowMean else next.latencyLogMean,
                variance = 0.0,
                lastUpdatedMs = next.latencyUpdatedMs,
            ).update(logLat, nowMs, TimeDecayedMath.SLOW_HALF_LIFE_MS, w)
            next = next.copy(
                latencyLogWSum = fast.wSum,
                latencyLogMean = fast.mean,
                latencyLogVar = 0.0,
                latencySlowWSum = slow.wSum,
                latencySlowMean = slow.mean,
                latencyUpdatedMs = fast.lastUpdatedMs,
            )
        }

        if (speedKbps != null && speedKbps > 0.0 && speedKbps.isFinite()) {
            val cappedSpeed = speedKbps.coerceIn(10.0, 50_000.0)
            val fast = TimeDecayedMath.DecayedMetric(
                wSum = next.speedWSum,
                mean = next.speedMeanKbps,
                variance = 0.0,
                lastUpdatedMs = next.speedUpdatedMs,
            ).update(cappedSpeed, nowMs, TimeDecayedMath.FAST_HALF_LIFE_MS, w)
            val slow = TimeDecayedMath.DecayedMetric(
                wSum = next.speedSlowWSum.takeIf { it > 1e-9 } ?: next.speedWSum,
                mean = if (next.speedSlowWSum > 1e-9) next.speedSlowMeanKbps else next.speedMeanKbps,
                variance = 0.0,
                lastUpdatedMs = next.speedUpdatedMs,
            ).update(cappedSpeed, nowMs, TimeDecayedMath.SLOW_HALF_LIFE_MS, w)
            next = next.copy(
                speedWSum = fast.wSum,
                speedMeanKbps = fast.mean,
                speedVarKbps = 0.0,
                speedSlowWSum = slow.wSum,
                speedSlowMeanKbps = slow.mean,
                speedUpdatedMs = fast.lastUpdatedMs,
            )
        }

        if (stutterSecPerMin != null && stutterSecPerMin >= 0.0 && stutterSecPerMin.isFinite()) {
            val cappedStutter = stutterSecPerMin.coerceIn(0.0, 60.0)
            val fast = TimeDecayedMath.DecayedMetric(
                wSum = next.stutterWSum,
                mean = next.stutterMeanSecPerMin,
                variance = 0.0,
                lastUpdatedMs = next.stutterUpdatedMs,
            ).update(cappedStutter, nowMs, TimeDecayedMath.FAST_HALF_LIFE_MS, w)
            val slow = TimeDecayedMath.DecayedMetric(
                wSum = next.stutterSlowWSum.takeIf { it > 1e-9 } ?: next.stutterWSum,
                mean = if (next.stutterSlowWSum > 1e-9) next.stutterSlowMeanSecPerMin else next.stutterMeanSecPerMin,
                variance = 0.0,
                lastUpdatedMs = next.stutterUpdatedMs,
            ).update(cappedStutter, nowMs, TimeDecayedMath.SLOW_HALF_LIFE_MS, w)
            next = next.copy(
                stutterWSum = fast.wSum,
                stutterMeanSecPerMin = fast.mean,
                stutterVarSecPerMin = 0.0,
                stutterSlowWSum = slow.wSum,
                stutterSlowMeanSecPerMin = slow.mean,
                stutterUpdatedMs = fast.lastUpdatedMs,
            )
        }

        if (success != null) {
            val m = TimeDecayedMath.DecayedMetric(
                wSum = next.availWSum,
                mean = next.availMean,
                variance = 0.0,
                lastUpdatedMs = next.availUpdatedMs,
            ).update(if (success) 1.0 else 0.0, nowMs, TimeDecayedMath.FAST_HALF_LIFE_MS, w)
            next = next.copy(
                availWSum = m.wSum,
                availMean = m.mean,
                availUpdatedMs = m.lastUpdatedMs,
                consecutiveFailures = if (success) 0 else (next.consecutiveFailures + 1),
                lastError = if (success) null else errorMessage?.take(120),
            )
        }

        if (isProbe) next = next.copy(lastProbedAtMs = nowMs)
        if (isPlayback) next = next.copy(lastPlayedAtMs = nowMs)

        return next.copy(qualityScore = score(next, nowMs))
    }
}

/**
 * 后台静默巡检调度器：
 * 结合「频道热度 + 源排名 + 久未扫描逾期倍数」，保证热门高分源高频保鲜，
 * 同时低频频道和低分/失效源到达长周期后同样会被排到队头复检（永不饿死）。
 */
object ProbePriorityScheduler {
    data class ProbeCandidate(
        val url: String,
        val urlType: String,
        val channelName: String,
        val normalizedChannelHeat: Double,
        val rankInChannel: Int,
        val qualityScore: Double,
        val lastProbedAtMs: Long,
        val consecutiveFailures: Int,
    )

    data class ScheduledProbe(
        val candidate: ProbeCandidate,
        val targetIntervalHours: Double,
        val overdueRatio: Double,
    )

    fun targetIntervalHours(candidate: ProbeCandidate): Double {
        if (candidate.urlType == UrlPerfStatsEntity.TYPE_EPG) return 18.0
        val isHotChannel = candidate.normalizedChannelHeat >= 0.35
        val isDead = candidate.consecutiveFailures >= UrlQualityScorer.CIRCUIT_BREAKER_FAILURES
        return when {
            isHotChannel && candidate.rankInChannel <= 1 && !isDead -> 16.0
            isHotChannel && !isDead -> 60.0
            isHotChannel && isDead -> 120.0
            candidate.rankInChannel == 0 && !isDead -> 72.0
            !isDead -> 120.0
            else -> 168.0
        }
    }

    fun overdueRatio(candidate: ProbeCandidate, nowMs: Long): Double {
        val targetHours = targetIntervalHours(candidate)
        if (candidate.lastProbedAtMs <= 0L) {
            // 从未测过的新源：给予中等偏高初始逾期权重，热台主源最先补测
            val epBoost = if (candidate.urlType == UrlPerfStatsEntity.TYPE_EPG) 1.5 else 0.0
            val rankBoost = if (candidate.rankInChannel == 0) 0.6 else 0.0
            return 1.2 + candidate.normalizedChannelHeat * 2.0 + rankBoost + epBoost
        }
        val elapsedHours = (nowMs - candidate.lastProbedAtMs).coerceAtLeast(0L).toDouble() / TimeDecayedMath.HOUR_MS
        return elapsedHours / targetHours
    }

    fun selectBatch(
        candidates: List<ProbeCandidate>,
        nowMs: Long,
        maxCount: Int = 60,
        minOverdueRatio: Double = 0.85,
    ): List<ScheduledProbe> {
        if (candidates.isEmpty() || maxCount <= 0) return emptyList()
        // 同一 URL 可能挂在多个频道上：按最高优先级的那条去重
        val deduped = HashMap<String, ScheduledProbe>(candidates.size)
        for (c in candidates) {
            val target = targetIntervalHours(c)
            val overdue = overdueRatio(c, nowMs)
            if (overdue < minOverdueRatio) continue
            val entry = ScheduledProbe(c, target, overdue)
            val prev = deduped[c.url]
            if (prev == null || entry.overdueRatio > prev.overdueRatio) {
                deduped[c.url] = entry
            }
        }
        return deduped.values
            .sortedWith(
                compareByDescending<ScheduledProbe> { it.overdueRatio }
                    .thenByDescending { it.candidate.normalizedChannelHeat }
                    .thenByDescending { it.candidate.qualityScore }
            )
            .take(maxCount)
    }
}
