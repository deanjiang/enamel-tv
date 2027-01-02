package com.github.mytv.core.data.perf

import com.github.mytv.core.data.local.entities.ChannelWatchStatsEntity
import com.github.mytv.core.data.local.entities.UrlPerfStatsEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeDecayedMathTest {

    private val baseTimeMs = 1_750_000_000_000L

    @Test
    fun `watch heat ignores rapid zapping under 15s and survives 30-day trip`() {
        assertEquals(0.0, TimeDecayedMath.watchDeltaWeight(5_000L), 1e-9)
        assertEquals(0.0, TimeDecayedMath.watchDeltaWeight(14_999L), 1e-9)
        assertTrue(TimeDecayedMath.watchDeltaWeight(15_000L) >= 1.0)
        // 挂机 10 小时有封顶，不会把热度拉爆
        assertEquals(3.0, TimeDecayedMath.watchDeltaWeight(10 * TimeDecayedMath.HOUR_MS), 1e-6)

        // 常看频道累计热度 6.0，出差 30 天未开电视
        val afterTrip = TimeDecayedMath.updateWatchHeat(
            prevScore = 6.0,
            prevUpdatedMs = baseTimeMs,
            deltaWeight = 0.0,
            nowMs = baseTimeMs + 30 * TimeDecayedMath.DAY_MS,
        )
        // 单次空窗期按最大 7 天衰减（半衰期 14 天 -> 保留 2^(-0.5) ≈ 0.707），仍远高于新看一次的 1.0
        assertTrue("Expected heat > 4.0 after 30-day trip, was $afterTrip", afterTrip > 4.0)

        val norm = TimeDecayedMath.normalizedChannelHeatMap(
            listOf(
                ChannelWatchStatsEntity("CCTV-5 体育", heatScore = 6.0, lastWatchedAtMs = baseTimeMs),
                ChannelWatchStatsEntity("翡翠台", heatScore = 3.0, lastWatchedAtMs = baseTimeMs),
            ),
            nowMs = baseTimeMs + 30 * TimeDecayedMath.DAY_MS,
        )
        assertEquals(1.0, norm["CCTV-5 体育"]!!, 1e-6)
        assertEquals(0.5, norm["翡翠台"]!!, 1e-6)
    }

    @Test
    fun `decayed perf stats keep mean after 30-day trip and rapidly adapt to fresh probe`() {
        var entity = UrlQualityScorer.applySample(
            existing = null,
            url = "http://example.com/a.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 500L,
            speedKbps = 2000.0,
            success = true,
            isProbe = true,
        )
        val scoreBeforeTrip = entity.qualityScore
        assertTrue(scoreBeforeTrip > 55.0)

        // 30 天后 CDN 速度飙升到 9000 kbps、时延 400ms
        val after30Days = baseTimeMs + 30 * TimeDecayedMath.DAY_MS
        entity = UrlQualityScorer.applySample(
            existing = entity,
            url = entity.url,
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = after30Days,
            latencyMs = 400L,
            speedKbps = 9000.0,
            success = true,
            isProbe = true,
        )
        // 30 天后旧权重衰减到 ~0.05，新样本占 ~95%，均值应迅速贴近 9000 kbps
        assertTrue("Expected adapted speed > 8200, was ${entity.speedMeanKbps}", entity.speedMeanKbps > 8200.0)
        assertTrue("Expected higher score after upgrade", entity.qualityScore > scoreBeforeTrip)
    }

    @Test
    fun `high bitrate stable stream outranks low bitrate faster stream, while stuttering loses`() {
        var lowBitrateFast: UrlPerfStatsEntity? = null
        var highBitrateStable: UrlPerfStatsEntity? = null
        var highBitrateStutter: UrlPerfStatsEntity? = null

        // 给每条线路喂 5 组样本，建立稳定均值与标准差
        repeat(5) { i ->
            val t = baseTimeMs + i * TimeDecayedMath.HOUR_MS
            lowBitrateFast = UrlQualityScorer.applySample(
                existing = lowBitrateFast,
                url = "http://cdn.test/low.m3u8",
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = t,
                latencyMs = 480L + i * 20L,
                speedKbps = 1100.0 + i * 30.0,
                stutterSecPerMin = 0.0,
                success = true,
                isProbe = true,
            )
            highBitrateStable = UrlQualityScorer.applySample(
                existing = highBitrateStable,
                url = "http://cdn.test/high.m3u8",
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = t,
                latencyMs = 1100L + i * 30L,
                speedKbps = 8500.0 + i * 100.0,
                stutterSecPerMin = 0.0,
                success = true,
                isProbe = true,
            )
            highBitrateStutter = UrlQualityScorer.applySample(
                existing = highBitrateStutter,
                url = "http://cdn.test/stutter.m3u8",
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = t,
                latencyMs = 700L + i * 20L,
                speedKbps = 9000.0,
                stutterSecPerMin = 4.5 + i * 0.2,
                success = true,
                isPlayback = true,
            )
        }

        val low = lowBitrateFast!!
        val high = highBitrateStable!!
        val stutter = highBitrateStutter!!
        assertTrue(
            "High bitrate (${high.qualityScore}) should beat low bitrate (${low.qualityScore})",
            high.qualityScore > low.qualityScore,
        )
        assertTrue(
            "Stable high bitrate (${high.qualityScore}) should beat stuttering stream (${stutter.qualityScore})",
            high.qualityScore > stutter.qualityScore,
        )
        assertTrue(
            "Stable low bitrate (${low.qualityScore}) should beat heavily stuttering stream (${stutter.qualityScore})",
            low.qualityScore > stutter.qualityScore,
        )
    }

    @Test
    fun `circuit breaker penalizes 3 consecutive failures and recovers on success`() {
        var entity: UrlPerfStatsEntity? = UrlQualityScorer.applySample(
            existing = null,
            url = "http://cdn.test/flaky.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 450L,
            speedKbps = 6000.0,
            success = true,
            isProbe = true,
        )
        repeat(3) { i ->
            entity = UrlQualityScorer.applySample(
                existing = entity,
                url = entity!!.url,
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = baseTimeMs + (i + 1) * 60_000L,
                success = false,
                errorMessage = "timeout",
            )
        }
        val broken = entity!!
        assertEquals(3, broken.consecutiveFailures)
        assertTrue("Circuit breaker score should be <= 5.0, was ${broken.qualityScore}", broken.qualityScore <= 5.0)

        // 10 天后首次恢复可用：立即解除熔断（脱离 <=5 的熔断区），连续两次成功即稳步回到健康分
        val recovered1 = UrlQualityScorer.applySample(
            existing = broken,
            url = broken.url,
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs + 10 * TimeDecayedMath.DAY_MS,
            latencyMs = 500L,
            speedKbps = 6000.0,
            success = true,
            isProbe = true,
        )
        assertEquals(0, recovered1.consecutiveFailures)
        assertTrue("First recovery should lift circuit breaker (> 25), was ${recovered1.qualityScore}", recovered1.qualityScore > 25.0)

        val recovered2 = UrlQualityScorer.applySample(
            existing = recovered1,
            url = recovered1.url,
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs + 11 * TimeDecayedMath.DAY_MS,
            latencyMs = 500L,
            speedKbps = 6000.0,
            success = true,
            isProbe = true,
        )
        assertTrue("Sustained recovery should exceed 50, was ${recovered2.qualityScore}", recovered2.qualityScore > 50.0)
    }

    @Test
    fun `probe scheduler prioritizes overdue low-score url without inflating its quality score`() {
        val nowMs = baseTimeMs + 10 * TimeDecayedMath.DAY_MS
        val freshHotTop = ProbePriorityScheduler.ProbeCandidate(
            url = "http://cdn.test/hot_top.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            channelName = "CCTV-5 体育",
            normalizedChannelHeat = 1.0,
            rankInChannel = 0,
            qualityScore = 92.0,
            lastProbedAtMs = nowMs - 4 * TimeDecayedMath.HOUR_MS, // 4h ago -> fresh
            consecutiveFailures = 0,
        )
        val overdueColdDead = ProbePriorityScheduler.ProbeCandidate(
            url = "http://cdn.test/cold_dead.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            channelName = "冷门台",
            normalizedChannelHeat = 0.05,
            rankInChannel = 3,
            qualityScore = 2.0,
            lastProbedAtMs = nowMs - 10 * TimeDecayedMath.DAY_MS, // 10 days ago > 7d target
            consecutiveFailures = 4,
        )
        val dueHotTop = ProbePriorityScheduler.ProbeCandidate(
            url = "http://cdn.test/hot_due.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            channelName = "翡翠台",
            normalizedChannelHeat = 0.9,
            rankInChannel = 0,
            qualityScore = 88.0,
            lastProbedAtMs = nowMs - 20 * TimeDecayedMath.HOUR_MS, // 20h / 16h = 1.25
            consecutiveFailures = 0,
        )

        val batch = ProbePriorityScheduler.selectBatch(
            candidates = listOf(freshHotTop, overdueColdDead, dueHotTop),
            nowMs = nowMs,
            maxCount = 10,
        )
        // freshHotTop (4h/16h = 0.25 < 0.85) 被跳过；10天未测的冷门失效源 (240h/168h = 1.43) 排第一被复查！
        assertEquals(2, batch.size)
        assertEquals("http://cdn.test/cold_dead.m3u8", batch[0].candidate.url)
        assertEquals("http://cdn.test/hot_due.m3u8", batch[1].candidate.url)
        // 质量分本身丝毫未变
        assertEquals(2.0, batch[0].candidate.qualityScore, 1e-9)
    }

    @Test
    fun `hls prober selects highest bandwidth variant and resolves relative segment`() {
        val master = listOf(
            "#EXTM3U",
            "#EXT-X-STREAM-INF:BANDWIDTH=1200000,RESOLUTION=1280x720",
            "720p/index.m3u8",
            "#EXT-X-STREAM-INF:BANDWIDTH=8500000,RESOLUTION=1920x1080",
            "1080p/index.m3u8",
        )
        val best = UrlStreamProber.pickHighestBandwidthVariant(master, "https://cdn.example.com/live/master.m3u8")
        assertEquals("https://cdn.example.com/live/1080p/index.m3u8", best)

        val media = listOf(
            "#EXTM3U",
            "#EXTINF:4.0,",
            "seg_101.ts",
            "#EXTINF:4.0,",
            "seg_102.ts",
        )
        val seg = UrlStreamProber.pickLatestMediaSegment(media, "https://cdn.example.com/live/1080p/index.m3u8")
        assertNotNull(seg)
        assertEquals("https://cdn.example.com/live/1080p/seg_102.ts", seg)
    }

    @Test
    fun `unusable line is quarantined from user cycling while retaining at least best one and recovers on probe`() {
        // 首次尝试就加载失败的 WebView/死链：avail=0, score=0 <= 15 -> 立即判定不可用
        val deadNew = UrlQualityScorer.applySample(
            existing = null,
            url = "https://bad.webview.test/live",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            success = false,
            isPlayback = true,
            errorMessage = "webview_net_err",
        )
        assertTrue(UrlQualityScorer.isUnusableForUser(deadNew))

        // 曾经成功过的好源偶发 1 次失败：不立即剔除；连续失败 2 次才隔离
        var good = UrlQualityScorer.applySample(
            existing = null,
            url = "http://good.cdn.test/live.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 500L,
            speedKbps = 4000.0,
            success = true,
            isProbe = true,
        )
        assertTrue(!UrlQualityScorer.isUnusableForUser(good))
        good = UrlQualityScorer.applySample(good, good.url, UrlPerfStatsEntity.TYPE_STREAM, baseTimeMs + 60_000L, success = false)
        assertTrue(!UrlQualityScorer.isUnusableForUser(good))
        good = UrlQualityScorer.applySample(good, good.url, UrlPerfStatsEntity.TYPE_STREAM, baseTimeMs + 120_000L, success = false)
        assertTrue(UrlQualityScorer.isUnusableForUser(good))

        // 后台定期复查恢复正常后自动解除隔离
        val healed = UrlQualityScorer.applySample(
            existing = deadNew,
            url = deadNew.url,
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs + 7 * TimeDecayedMath.DAY_MS,
            latencyMs = 600L,
            speedKbps = 5000.0,
            success = true,
            isProbe = true,
        )
        assertTrue(!UrlQualityScorer.isUnusableForUser(healed))
    }

    @Test
    fun `multiplicative log-additive scoring drops any single fatal weakness below 35`() {
        val smoothHd = UrlQualityScorer.applySample(
            existing = null,
            url = "http://cdn.test/smooth.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 700L,
            speedKbps = 5000.0,
            stutterSecPerMin = 0.0,
            success = true,
            isPlayback = true,
            videoWidth = 1920,
            videoHeight = 1080,
        )
        assertTrue("Smooth 1080p stream should be GOOD (>=68), was ${smoothHd.qualityScore}", smoothHd.qualityScore >= 68.0)

        val heavyStutter = UrlQualityScorer.applySample(
            existing = null,
            url = "http://cdn.test/heavy_stutter.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 800L,
            speedKbps = 4500.0,
            stutterSecPerMin = 6.0,
            success = true,
            isPlayback = true,
            videoWidth = 1920,
            videoHeight = 1080,
        )
        assertTrue("Heavy stutter (6s/min) should be POOR (<35), was ${heavyStutter.qualityScore}", heavyStutter.qualityScore < 35.0)

        val slowLoad = UrlQualityScorer.applySample(
            existing = null,
            url = "http://cdn.test/slow_load.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 5000L,
            speedKbps = 4500.0,
            stutterSecPerMin = 0.0,
            success = true,
            isPlayback = true,
            videoWidth = 1920,
            videoHeight = 1080,
        )
        assertTrue("5s startup latency should be POOR (<35), was ${slowLoad.qualityScore}", slowLoad.qualityScore < 35.0)

        val crawlSpeed = UrlQualityScorer.applySample(
            existing = null,
            url = "http://cdn.test/crawl_speed.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = baseTimeMs,
            latencyMs = 600L,
            speedKbps = 350.0,
            stutterSecPerMin = 0.0,
            success = true,
            isPlayback = true,
            videoWidth = 1920,
            videoHeight = 1080,
        )
        assertTrue("350kbps speed should be POOR (<35), was ${crawlSpeed.qualityScore}", crawlSpeed.qualityScore < 35.0)
    }

    @Test
    fun `dual-timescale mean drifts toward slow baseline over time T without new samples`() {
        // 先建立较差的长期基线（21天慢衰减均值为高卡顿/慢速）
        var entity: UrlPerfStatsEntity? = null
        repeat(4) { i ->
            entity = UrlQualityScorer.applySample(
                existing = entity,
                url = "http://cdn.test/drift.m3u8",
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = baseTimeMs + i * TimeDecayedMath.DAY_MS,
                latencyMs = 2200L,
                speedKbps = 1200.0,
                stutterSecPerMin = 4.0,
                success = true,
                isPlayback = true,
                videoWidth = 1920,
                videoHeight = 1080,
                sampleWeight = 1.0,
            )
        }
        // 今天突然一次短时 25s 表现极好（权重 25s/300s = 0.083），不会立刻冲掉多天历史
        val day5 = baseTimeMs + 5 * TimeDecayedMath.DAY_MS
        val afterGood = UrlQualityScorer.applySample(
            existing = entity,
            url = "http://cdn.test/drift.m3u8",
            urlType = UrlPerfStatsEntity.TYPE_STREAM,
            nowMs = day5,
            latencyMs = 450L,
            speedKbps = 7000.0,
            stutterSecPerMin = 0.0,
            success = true,
            isPlayback = true,
            videoWidth = 1920,
            videoHeight = 1080,
            sampleWeight = 25_000.0 / 300_000.0,
        )
        // 若连续看好几分钟（多组权重），fastMean 迅速提升并超过 slowMean；
        // 之后若过 10 天不再测，随着快权重衰减，不同计算时间 T 算出的分数会向长期基线回落
        var boosted = afterGood
        repeat(6) { k ->
            boosted = UrlQualityScorer.applySample(
                existing = boosted,
                url = boosted.url,
                urlType = UrlPerfStatsEntity.TYPE_STREAM,
                nowMs = day5 + (k + 1) * 60_000L,
                latencyMs = 450L,
                speedKbps = 7000.0,
                stutterSecPerMin = 0.0,
                success = true,
                isPlayback = true,
                sampleWeight = 0.5,
            )
        }
        val scoreRightNow = UrlQualityScorer.score(boosted, nowMs = day5 + 7 * 60_000L)
        val scoreTenDaysLater = UrlQualityScorer.score(boosted, nowMs = day5 + 10 * TimeDecayedMath.DAY_MS)
        assertTrue(
            "Score at T+10d ($scoreTenDaysLater) should drift below immediate score ($scoreRightNow) toward slow baseline",
            scoreTenDaysLater < scoreRightNow,
        )
    }
}
