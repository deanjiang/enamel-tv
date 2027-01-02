package com.github.mytv.core.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * URL 运行态性能统计（同时覆盖直播流 STREAM 与节目单 EPG）。
 *
 * 每个指标仅存 4 个标量（wSum, mean, variance, updatedMs），通过连续时间指数衰减实现 O(1) 存储，
 * 无需保留历史采样列表即可实时推算 90 百分位时延/卡顿与 10 百分位保底速度。
 */
@Entity(tableName = "url_perf_stats")
data class UrlPerfStatsEntity(
    @PrimaryKey val url: String,
    /** "STREAM" 或 "EPG" */
    val urlType: String = TYPE_STREAM,
    // 时延（ln(ms)：快衰减近期均值 + 慢衰减长期基线）
    val latencyLogWSum: Double = 0.0,
    val latencyLogMean: Double = 0.0,
    val latencyLogVar: Double = 0.0,
    val latencySlowWSum: Double = 0.0,
    val latencySlowMean: Double = 0.0,
    val latencyUpdatedMs: Long = 0L,
    // 下载速度 / 实测吞吐（kbps）
    val speedWSum: Double = 0.0,
    val speedMeanKbps: Double = 0.0,
    val speedVarKbps: Double = 0.0,
    val speedSlowWSum: Double = 0.0,
    val speedSlowMeanKbps: Double = 0.0,
    val speedUpdatedMs: Long = 0L,
    // 实播卡顿率（平均每分钟卡顿秒数）
    val stutterWSum: Double = 0.0,
    val stutterMeanSecPerMin: Double = 0.0,
    val stutterVarSecPerMin: Double = 0.0,
    val stutterSlowWSum: Double = 0.0,
    val stutterSlowMeanSecPerMin: Double = 0.0,
    val stutterUpdatedMs: Long = 0L,
    // 可用率（1.0=成功，0.0=失败/超时/停滞）
    val availWSum: Double = 0.0,
    val availMean: Double = 0.0,
    val availUpdatedMs: Long = 0L,
    val consecutiveFailures: Int = 0,
    val lastProbedAtMs: Long = 0L,
    val lastPlayedAtMs: Long = 0L,
    val lastError: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    /** 综合播放质量分（0..100），仅由性能决定，不受久未扫描影响 */
    val qualityScore: Double = DEFAULT_UNPROBED_SCORE,
) {
    companion object {
        const val TYPE_STREAM = "STREAM"
        const val TYPE_EPG = "EPG"
        const val DEFAULT_UNPROBED_SCORE = 55.0
    }
}
