package com.github.mytv.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.github.mytv.core.data.local.dao.EpgDao
import com.github.mytv.core.data.local.dao.LibraryDao
import com.github.mytv.core.data.local.dao.PerfStatsDao
import com.github.mytv.core.data.local.dao.RefreshRecordDao
import com.github.mytv.core.data.local.entities.ChannelEpgMatchEntity
import com.github.mytv.core.data.local.entities.ChannelEntity
import com.github.mytv.core.data.local.entities.ChannelGroupEntity
import com.github.mytv.core.data.local.entities.ChannelLineEntity
import com.github.mytv.core.data.local.entities.ChannelWatchStatsEntity
import com.github.mytv.core.data.local.entities.EpgChannelEntity
import com.github.mytv.core.data.local.entities.EpgProgrammeEntity
import com.github.mytv.core.data.local.entities.EpgSourceEntity
import com.github.mytv.core.data.local.entities.IptvSourceEntity
import com.github.mytv.core.data.local.entities.RefreshRecordEntity
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity

@Database(
    entities = [
        IptvSourceEntity::class,
        EpgSourceEntity::class,
        ChannelGroupEntity::class,
        ChannelEntity::class,
        ChannelLineEntity::class,
        EpgChannelEntity::class,
        EpgProgrammeEntity::class,
        ChannelEpgMatchEntity::class,
        RefreshRecordEntity::class,
        ChannelWatchStatsEntity::class,
        UrlPerfStatsEntity::class,
    ],
    version = 5,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun epgDao(): EpgDao
    abstract fun refreshRecordDao(): RefreshRecordDao
    abstract fun perfStatsDao(): PerfStatsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN channelNumber INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `channel_watch_stats` (
                        `channelName` TEXT NOT NULL,
                        `heatScore` REAL NOT NULL,
                        `watchCount` INTEGER NOT NULL,
                        `totalWatchMs` INTEGER NOT NULL,
                        `lastWatchedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`channelName`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `url_perf_stats` (
                        `url` TEXT NOT NULL,
                        `urlType` TEXT NOT NULL,
                        `latencyLogWSum` REAL NOT NULL,
                        `latencyLogMean` REAL NOT NULL,
                        `latencyLogVar` REAL NOT NULL,
                        `latencyUpdatedMs` INTEGER NOT NULL,
                        `speedWSum` REAL NOT NULL,
                        `speedMeanKbps` REAL NOT NULL,
                        `speedVarKbps` REAL NOT NULL,
                        `speedUpdatedMs` INTEGER NOT NULL,
                        `stutterWSum` REAL NOT NULL,
                        `stutterMeanSecPerMin` REAL NOT NULL,
                        `stutterVarSecPerMin` REAL NOT NULL,
                        `stutterUpdatedMs` INTEGER NOT NULL,
                        `availWSum` REAL NOT NULL,
                        `availMean` REAL NOT NULL,
                        `availUpdatedMs` INTEGER NOT NULL,
                        `consecutiveFailures` INTEGER NOT NULL,
                        `lastProbedAtMs` INTEGER NOT NULL,
                        `lastPlayedAtMs` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `qualityScore` REAL NOT NULL,
                        PRIMARY KEY(`url`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN videoWidth INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN videoHeight INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN latencySlowWSum REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN latencySlowMean REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN speedSlowWSum REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN speedSlowMeanKbps REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN stutterSlowWSum REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE url_perf_stats ADD COLUMN stutterSlowMeanSecPerMin REAL NOT NULL DEFAULT 0.0")
                db.execSQL(
                    """
                    UPDATE url_perf_stats SET
                        latencySlowWSum = latencyLogWSum,
                        latencySlowMean = latencyLogMean,
                        speedSlowWSum = speedWSum,
                        speedSlowMeanKbps = speedMeanKbps,
                        stutterSlowWSum = stutterWSum,
                        stutterSlowMeanSecPerMin = stutterMeanSecPerMin
                    """.trimIndent()
                )
            }
        }
    }
}
