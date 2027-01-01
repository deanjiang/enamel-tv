package com.github.mytv.core.data.repositories.git.parser

import android.os.Build
import com.github.mytv.core.data.entities.git.GitRelease
import com.github.mytv.core.data.utils.Globals
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

/**
 * GitHub Release 解析（支持按设备 ABI 自动选择 APK 资产）
 */
class GithubGitReleaseParser : GitReleaseParser {
    override fun isSupport(url: String): Boolean {
        return url.contains("github.com")
    }

    override suspend fun parse(data: String, assetTag: String): GitRelease {
        val jsonElement = Globals.json.parseToJsonElement(data)
        val json = if (jsonElement is kotlinx.serialization.json.JsonArray) {
            jsonElement[0].jsonObject
        } else {
            jsonElement.jsonObject
        }

        val assets = json["assets"]?.jsonArray.orEmpty().map { it.jsonObject }
        val asset = pickBestApkAsset(assets, assetTag)
            ?: throw IllegalStateException("Release 中未找到可安装的 APK 资产")

        val assetName = asset["name"]?.jsonPrimitive?.content.orEmpty()
        val downloadUrl = asset["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
        val body = json["body"]?.jsonPrimitive?.content.orEmpty()
        val tagName = json["tag_name"]?.jsonPrimitive?.content.orEmpty()
            .trim()
            .removePrefix("v")
            .removePrefix("V")
        val checksum = ReleaseAssetMetadata.checksum(body, assetName, asset)
        return GitRelease(
            version = tagName,
            downloadUrl = downloadUrl,
            description = ReleaseAssetMetadata.description(body),
            apkSize = checksum.size,
            sha256 = checksum.sha256,
        )
    }

    private fun pickBestApkAsset(assets: List<JsonObject>, assetTag: String): JsonObject? {
        val apks = assets.filter {
            val name = it["name"]?.jsonPrimitive?.content.orEmpty().lowercase(Locale.US)
            val url = it["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
            name.endsWith(".apk") && url.isNotEmpty()
        }
        if (apks.isEmpty()) return null

        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull()?.lowercase(Locale.US).orEmpty()
        val tag = assetTag.lowercase(Locale.US)

        if (primaryAbi.isNotEmpty()) {
            apks.firstOrNull {
                val n = it["name"]!!.jsonPrimitive.content.lowercase(Locale.US)
                n.contains(primaryAbi) && (tag.isEmpty() || n.contains(tag))
            }?.let { return it }
            apks.firstOrNull {
                it["name"]!!.jsonPrimitive.content.lowercase(Locale.US).contains(primaryAbi)
            }?.let { return it }
        }
        apks.firstOrNull {
            it["name"]!!.jsonPrimitive.content.lowercase(Locale.US).contains("universal")
        }?.let { return it }
        return apks.first()
    }
}
