package com.github.mytv.core.data.repositories.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 校验内置 IPTV 源清单（hk_iptv.m3u / cn_iptv.m3u）的结构与跨区一致性，
 * 防止后续导入或脚本导出时混入畸形 URL、重复线路、纯音频流或跨表同源异名冲突。
 */
class BundledM3uValidationTest {

    private data class Entry(
        val name: String,
        val group: String,
        val tvgId: String,
        val url: String,
    )

    private fun resolveAsset(fileName: String): File {
        val candidates = listOf(
            File("../../tv/src/main/assets/$fileName"),
            File("../tv/src/main/assets/$fileName"),
            File("tv/src/main/assets/$fileName"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Cannot locate asset $fileName from ${File(".").absolutePath}")
    }

    private fun parseM3u(fileName: String): List<Entry> {
        val lines = resolveAsset(fileName).readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        assertTrue("$fileName must start with #EXTM3U", lines.firstOrNull()?.startsWith("#EXTM3U") == true)

        val entries = mutableListOf<Entry>()
        var pendingExtinf: String? = null
        val groupRegex = Regex("""group-title="([^"]*)"""")
        val idRegex = Regex("""tvg-id="([^"]*)"""")

        for (line in lines.drop(1)) {
            if (line.startsWith("#EXTINF:")) {
                pendingExtinf = line
            } else if (!line.startsWith("#") && pendingExtinf != null) {
                val ext = pendingExtinf
                pendingExtinf = null
                val name = ext.substringAfterLast(',', "").trim()
                val group = groupRegex.find(ext)?.groupValues?.get(1).orEmpty()
                val tvgId = idRegex.find(ext)?.groupValues?.get(1).orEmpty()
                entries.add(Entry(name = name, group = group, tvgId = tvgId, url = line))
            }
        }
        return entries
    }

    private fun validateSinglePlaylist(fileName: String, minChannels: Int): List<Entry> {
        val entries = parseM3u(fileName)
        val channels = entries.map { it.name }.toSet()
        assertTrue("$fileName channel count (${channels.size}) < $minChannels", channels.size >= minChannels)

        val seenUrls = HashSet<String>()
        val seenNormUrls = HashSet<String>()
        val channelGroups = HashMap<String, MutableSet<String>>()
        val channelIds = HashMap<String, MutableSet<String>>()
        val audioMarkers = listOf("qingting.fm", "cnr.cn", "_audio.m3u8")

        for (e in entries) {
            assertTrue("$fileName blank channel name for ${e.url}", e.name.isNotBlank())
            assertTrue("$fileName blank group-title for ${e.name}", e.group.isNotBlank())
            assertTrue("$fileName blank tvg-id for ${e.name}", e.tvgId.isNotBlank())
            assertTrue(
                "$fileName invalid URL scheme/format: ${e.url}",
                (e.url.startsWith("http://") || e.url.startsWith("https://")) &&
                    !e.url.contains(';') &&
                    !e.url.contains(' '),
            )
            assertTrue(
                "$fileName contains pure-audio stream ${e.url}",
                audioMarkers.none { e.url.contains(it, ignoreCase = true) },
            )
            assertTrue("$fileName duplicate URL: ${e.url}", seenUrls.add(e.url))
            val norm = e.url.removePrefix("https://").removePrefix("http://")
            assertTrue("$fileName http/https duplicate URL: ${e.url}", seenNormUrls.add(norm))

            channelGroups.getOrPut(e.name) { mutableSetOf() }.add(e.group)
            channelIds.getOrPut(e.name) { mutableSetOf() }.add(e.tvgId)
        }

        for ((ch, groups) in channelGroups) {
            assertEquals("$fileName multi-group conflict for $ch: $groups", 1, groups.size)
        }
        for ((ch, ids) in channelIds) {
            assertEquals("$fileName multi-tvg-id conflict for $ch: $ids", 1, ids.size)
        }
        return entries
    }

    @Test
    fun `bundled hk and cn m3u playlists are valid and cross-consistent`() {
        val hk = validateSinglePlaylist("hk_iptv.m3u", minChannels = 100)
        val cn = validateSinglePlaylist("cn_iptv.m3u", minChannels = 95)

        val hkByUrl = hk.associateBy { it.url }
        for (e in cn) {
            val match = hkByUrl[e.url] ?: continue
            assertEquals("Channel name mismatch for shared URL ${e.url}", match.name, e.name)
            assertEquals("Group mismatch for shared URL ${e.url}", match.group, e.group)
        }
    }
}
