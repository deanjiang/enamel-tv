package com.github.mytv.core.data.perf

import com.github.mytv.core.data.network.sharedOkHttpClient
import com.github.mytv.core.data.utils.Constants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

data class UrlProbeResult(
    val success: Boolean,
    val latencyMs: Long? = null,
    val speedKbps: Double? = null,
    val bytesRead: Long = 0L,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val error: String? = null,
)

/**
 * 零落盘流式探测器：
 * - 所有响应数据直接流式读入复用的 8KB 内存数组并即时丢弃，绝不向电视闪存写入任何缓存文件；
 * - 对 HLS (.m3u8) 追踪 302 跳转并拉取单条真实媒体分片（若为 Master Playlist 则优先选最高码率流），
 *   同时识别 200 假源 / HTML 跳转页 / 0 码率死流；
 * - 对 EPG (XML / GZIP) 校验头部特征并测真实吞吐；
 * - 单条 URL 读取上限 384 KB 或 1.5s 即刻 `call.cancel()` 断流，省带宽且响应迅速。
 */
object UrlStreamProber {
    private const val STREAM_MAX_BYTES = 384L * 1024L
    private const val STREAM_MAX_READ_MS = 1_500L
    private const val PLAYLIST_MAX_BYTES = 128 * 1024
    private const val EPG_MAX_BYTES = 256L * 1024L
    private const val EPG_MAX_READ_MS = 2_000L
    private const val BUFFER_SIZE = 8192

    suspend fun probeStream(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Long = 5_000L,
    ): UrlProbeResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return@withContext UrlProbeResult(success = false, error = "unsupported_scheme")
        }
        try {
            currentCoroutineContext().ensureActive()
            val req = buildRequest(url, headers)
            val call = sharedOkHttpClient.newCall(req)
            call.timeout().timeout(timeoutMs, TimeUnit.MILLISECONDS)
            val startNs = System.nanoTime()
            call.execute().use { resp ->
                val ttfbMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "http_${resp.code}")
                }
                val finalUrl = resp.request.url.toString()
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "html_response")
                }

                val isLikelyHls = contentType.contains("mpegurl") ||
                    finalUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

                val body = resp.body
                if (isLikelyHls) {
                    val playlistText = readBoundedText(body.byteStream(), PLAYLIST_MAX_BYTES)
                    call.cancel()
                    return@withContext probeHlsContent(
                        playlistText = playlistText,
                        baseUrl = finalUrl,
                        initialTtfbMs = ttfbMs,
                        headers = headers,
                        timeoutMs = timeoutMs,
                        depth = 0,
                    )
                }

                // 未知 MIME（如 php 代理流）：先嗅探首块字节判断是不是 #EXTM3U 或 HTML
                val stream = body.byteStream()
                val buf = ByteArray(BUFFER_SIZE)
                val firstRead = stream.read(buf)
                if (firstRead <= 0) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "empty_body")
                }
                val headPrefix = String(buf, 0, firstRead.coerceAtMost(256), Charsets.UTF_8).trimStart()
                if (headPrefix.startsWith("<!DOCTYPE", ignoreCase = true) ||
                    headPrefix.startsWith("<html", ignoreCase = true)
                ) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "html_body")
                }
                if (headPrefix.startsWith("#EXTM3U")) {
                    val sb = StringBuilder(firstRead + 4096)
                    sb.append(String(buf, 0, firstRead, Charsets.UTF_8))
                    var total = firstRead
                    while (total < PLAYLIST_MAX_BYTES) {
                        currentCoroutineContext().ensureActive()
                        val n = stream.read(buf)
                        if (n <= 0) break
                        val take = minOf(n, PLAYLIST_MAX_BYTES - total)
                        sb.append(String(buf, 0, take, Charsets.UTF_8))
                        total += take
                    }
                    call.cancel()
                    return@withContext probeHlsContent(
                        playlistText = sb.toString(),
                        baseUrl = finalUrl,
                        initialTtfbMs = ttfbMs,
                        headers = headers,
                        timeoutMs = timeoutMs,
                        depth = 0,
                    )
                }

                // 原始 TS/FLV 直播流：仅读入内存丢弃，计算持续吞吐
                val readStartNs = System.nanoTime()
                var bytesRead = firstRead.toLong()
                while (bytesRead < STREAM_MAX_BYTES) {
                    currentCoroutineContext().ensureActive()
                    val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs)
                    if (elapsedMs >= STREAM_MAX_READ_MS) break
                    val n = stream.read(buf)
                    if (n <= 0) break
                    bytesRead += n
                }
                call.cancel()
                val readElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs).coerceAtLeast(1L)
                if (bytesRead < 4096L) {
                    return@withContext UrlProbeResult(
                        success = false,
                        latencyMs = ttfbMs,
                        bytesRead = bytesRead,
                        error = "too_small_${bytesRead}B",
                    )
                }
                val speedKbps = (bytesRead * 8.0) / readElapsedMs.toDouble()
                UrlProbeResult(
                    success = true,
                    latencyMs = ttfbMs,
                    speedKbps = speedKbps,
                    bytesRead = bytesRead,
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            UrlProbeResult(success = false, error = e.javaClass.simpleName + ":" + (e.message ?: ""))
        }
    }

    private suspend fun probeHlsContent(
        playlistText: String,
        baseUrl: String,
        initialTtfbMs: Long,
        headers: Map<String, String>,
        timeoutMs: Long,
        depth: Int,
        knownWidth: Int? = null,
        knownHeight: Int? = null,
    ): UrlProbeResult {
        if (!playlistText.contains("#EXTM3U")) {
            return UrlProbeResult(success = false, latencyMs = initialTtfbMs, error = "invalid_m3u8")
        }
        val lines = playlistText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()

        // Master playlist：优先挑最高 BANDWIDTH 的变体流（贴合高码率画质优先原则）
        if (depth < 2 && lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            val bestVariant = pickHighestBandwidthVariantWithRes(lines, baseUrl)
                ?: return UrlProbeResult(success = false, latencyMs = initialTtfbMs, error = "no_variant")
            val variantReq = buildRequest(bestVariant.url, headers)
            val call = sharedOkHttpClient.newCall(variantReq)
            call.timeout().timeout(timeoutMs, TimeUnit.MILLISECONDS)
            val t0 = System.nanoTime()
            call.execute().use { resp ->
                val dt = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                    call.cancel()
                    return UrlProbeResult(success = false, latencyMs = initialTtfbMs + dt, error = "variant_http_${resp.code}")
                }
                val subText = readBoundedText(resp.body.byteStream(), PLAYLIST_MAX_BYTES)
                val subBase = resp.request.url.toString()
                call.cancel()
                return probeHlsContent(
                    subText, subBase, initialTtfbMs + dt, headers, timeoutMs, depth + 1,
                    knownWidth = bestVariant.width ?: knownWidth,
                    knownHeight = bestVariant.height ?: knownHeight,
                )
            }
        }

        val segmentUrl = pickLatestMediaSegment(lines, baseUrl)
            ?: return UrlProbeResult(success = false, latencyMs = initialTtfbMs, error = "no_segment")

        val segReq = buildRequest(segmentUrl, headers)
        val segCall = sharedOkHttpClient.newCall(segReq)
        segCall.timeout().timeout(timeoutMs, TimeUnit.MILLISECONDS)
        val segStartNs = System.nanoTime()
        segCall.execute().use { segResp ->
            val segTtfbMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - segStartNs).coerceAtLeast(1L)
            val totalTtfbMs = initialTtfbMs + segTtfbMs
            if (!segResp.isSuccessful) {
                segCall.cancel()
                return UrlProbeResult(success = false, latencyMs = totalTtfbMs, error = "seg_http_${segResp.code}")
            }
            val ct = segResp.header("Content-Type").orEmpty().lowercase()
            if (ct.contains("text/html")) {
                segCall.cancel()
                return UrlProbeResult(success = false, latencyMs = totalTtfbMs, error = "seg_html")
            }

            val stream = segResp.body.byteStream()
            val buf = ByteArray(BUFFER_SIZE)
            val readStartNs = System.nanoTime()
            var bytesRead = 0L
            while (bytesRead < STREAM_MAX_BYTES) {
                currentCoroutineContext().ensureActive()
                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs)
                if (elapsedMs >= STREAM_MAX_READ_MS) break
                val n = stream.read(buf)
                if (n <= 0) break
                bytesRead += n
            }
            segCall.cancel()
            val readElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs).coerceAtLeast(1L)
            if (bytesRead < 4096L) {
                return UrlProbeResult(
                    success = false,
                    latencyMs = totalTtfbMs,
                    bytesRead = bytesRead,
                    error = "seg_small_${bytesRead}B",
                )
            }
            val speedKbps = (bytesRead * 8.0) / readElapsedMs.toDouble()
            return UrlProbeResult(
                success = true,
                latencyMs = totalTtfbMs,
                speedKbps = speedKbps,
                bytesRead = bytesRead,
                videoWidth = knownWidth,
                videoHeight = knownHeight,
            )
        }
    }

    suspend fun probeEpg(
        url: String,
        timeoutMs: Long = 6_000L,
    ): UrlProbeResult = withContext(Dispatchers.IO) {
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            return@withContext UrlProbeResult(success = false, error = "unsupported_scheme")
        }
        try {
            currentCoroutineContext().ensureActive()
            val req = buildRequest(url, emptyMap())
            val call = sharedOkHttpClient.newCall(req)
            call.timeout().timeout(timeoutMs, TimeUnit.MILLISECONDS)
            val startNs = System.nanoTime()
            call.execute().use { resp ->
                val ttfbMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
                if (!resp.isSuccessful) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "http_${resp.code}")
                }
                val stream = resp.body.byteStream()
                val buf = ByteArray(BUFFER_SIZE)
                val readStartNs = System.nanoTime()
                val firstRead = stream.read(buf)
                if (firstRead <= 0) {
                    call.cancel()
                    return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "empty_epg")
                }
                val isGzip = firstRead >= 2 && (buf[0].toInt() and 0xFF) == 0x1F && (buf[1].toInt() and 0xFF) == 0x8B
                if (!isGzip) {
                    val prefix = String(buf, 0, firstRead.coerceAtMost(256), Charsets.UTF_8).trimStart()
                    val looksXml = prefix.startsWith("<?xml", ignoreCase = true) ||
                        prefix.startsWith("<tv", ignoreCase = true) ||
                        prefix.contains("<channel") ||
                        prefix.contains("<programme")
                    if (!looksXml) {
                        call.cancel()
                        return@withContext UrlProbeResult(success = false, latencyMs = ttfbMs, error = "non_xml_epg")
                    }
                }
                var bytesRead = firstRead.toLong()
                while (bytesRead < EPG_MAX_BYTES) {
                    currentCoroutineContext().ensureActive()
                    val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs)
                    if (elapsedMs >= EPG_MAX_READ_MS) break
                    val n = stream.read(buf)
                    if (n <= 0) break
                    bytesRead += n
                }
                call.cancel()
                val readElapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - readStartNs).coerceAtLeast(1L)
                val speedKbps = (bytesRead * 8.0) / readElapsedMs.toDouble()
                UrlProbeResult(
                    success = true,
                    latencyMs = ttfbMs,
                    speedKbps = speedKbps,
                    bytesRead = bytesRead,
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            UrlProbeResult(success = false, error = e.javaClass.simpleName + ":" + (e.message ?: ""))
        }
    }

    private fun buildRequest(url: String, headers: Map<String, String>): Request {
        val builder = Request.Builder().url(url).get()
        var hasUa = false
        for ((k, v) in headers) {
            if (k.equals("User-Agent", ignoreCase = true)) hasUa = true
            if (v.isNotBlank()) builder.header(k, v)
        }
        if (!hasUa) {
            builder.header("User-Agent", Constants.VIDEO_PLAYER_USER_AGENT)
        }
        return builder.build()
    }

    private suspend fun readBoundedText(stream: java.io.InputStream, maxBytes: Int): String {
        val buf = ByteArray(BUFFER_SIZE)
        val out = java.io.ByteArrayOutputStream(minOf(maxBytes, 16384))
        var total = 0
        while (total < maxBytes) {
            currentCoroutineContext().ensureActive()
            val n = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (n <= 0) break
            out.write(buf, 0, n)
            total += n
        }
        return out.toString(Charsets.UTF_8.name())
    }

    internal data class VariantPick(val url: String, val width: Int? = null, val height: Int? = null)

    internal fun pickHighestBandwidthVariant(lines: List<String>, baseUrl: String): String? =
        pickHighestBandwidthVariantWithRes(lines, baseUrl)?.url

    internal fun pickHighestBandwidthVariantWithRes(lines: List<String>, baseUrl: String): VariantPick? {
        var bestBw = -1L
        var bestPick: VariantPick? = null
        var pendingBw: Long? = null
        var pendingW: Int? = null
        var pendingH: Int? = null
        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val match = Regex("BANDWIDTH=(\\d+)").find(line)
                pendingBw = match?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                val resMatch = Regex("RESOLUTION=(\\d+)x(\\d+)").find(line)
                pendingW = resMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
                pendingH = resMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
            } else if (!line.startsWith("#") && pendingBw != null) {
                val resolved = resolveUrl(baseUrl, line)
                if (resolved != null && pendingBw >= bestBw) {
                    bestBw = pendingBw
                    bestPick = VariantPick(resolved, pendingW, pendingH)
                }
                pendingBw = null
                pendingW = null
                pendingH = null
            }
        }
        return bestPick
    }

    internal fun pickLatestMediaSegment(lines: List<String>, baseUrl: String): String? {
        // 直播流取倒数第二或最后一个非注释分片 URL，避免最旧分片已从 CDN 过期 404
        val mediaUrls = lines.filter { !it.startsWith("#") && it.isNotBlank() }
        val chosen = mediaUrls.lastOrNull() ?: return null
        return resolveUrl(baseUrl, chosen)
    }

    internal fun resolveUrl(baseUrl: String, relativeOrAbs: String): String? {
        val trimmed = relativeOrAbs.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        return baseUrl.toHttpUrlOrNull()?.resolve(trimmed)?.toString()
    }
}
