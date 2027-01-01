package com.github.mytv.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.github.mytv.core.data.local.entities.ChannelWatchStatsEntity
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity

@Dao
interface PerfStatsDao {
    @Query("SELECT * FROM channel_watch_stats ORDER BY heatScore DESC")
    suspend fun getAllChannelWatchStats(): List<ChannelWatchStatsEntity>

    @Query("SELECT * FROM channel_watch_stats WHERE channelName = :channelName LIMIT 1")
    suspend fun getChannelWatchStat(channelName: String): ChannelWatchStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelWatchStat(entity: ChannelWatchStatsEntity)

    @Query("SELECT * FROM url_perf_stats ORDER BY qualityScore DESC")
    suspend fun getAllUrlPerfStats(): List<UrlPerfStatsEntity>

    @Query("SELECT * FROM url_perf_stats WHERE url = :url LIMIT 1")
    suspend fun getUrlPerfStat(url: String): UrlPerfStatsEntity?

    @Query("SELECT * FROM url_perf_stats WHERE urlType = :urlType ORDER BY qualityScore DESC")
    suspend fun getUrlPerfStatsByType(urlType: String): List<UrlPerfStatsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUrlPerfStat(entity: UrlPerfStatsEntity)
}
