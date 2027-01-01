package com.github.mytv.core.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 频道观看热度统计（连续时间指数衰减，只存标量，不保留历史明细）。
 */
@Entity(tableName = "channel_watch_stats")
data class ChannelWatchStatsEntity(
    @PrimaryKey val channelName: String,
    val heatScore: Double = 0.0,
    val watchCount: Int = 0,
    val totalWatchMs: Long = 0L,
    val lastWatchedAtMs: Long = 0L,
)
