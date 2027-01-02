package com.github.mytv.core.data.utils

import com.github.mytv.core.data.entities.epgsource.EpgSource
import com.github.mytv.core.data.entities.epgsource.EpgSourceList
import com.github.mytv.core.data.entities.iptvsource.IptvSource
import com.github.mytv.core.data.entities.iptvsource.IptvSourceList
import java.util.Locale

/**
 * 常量
 */
object Constants {
    /**
     * 应用 标题
     */
    const val APP_TITLE = "电视"

    /**
     * 应用 代码仓库
     */
    const val APP_REPO = "https://github.com/deanjiang/enamel-tv"

    /**
     * 交流群 telegram
     */
    const val GROUP_TELEGRAM = "https://t.me/mytv_android_channel"

    /**
     * 内置区域频道源定义（每个区域对应各自实测优化的内置 M3U，与 iptv-sources/regions/<id>/ 一一对应）
     */
    data class BuiltInRegion(
        val id: String,
        val name: String,
        val subtitle: String,
        val assetUrl: String,
    )

    val BUILT_IN_REGIONS: List<BuiltInRegion> = listOf(
        BuiltInRegion(
            id = "cn",
            name = "中国大陆",
            subtitle = "中国大陆网络出口 · 124 个频道 / 523 条线路",
            assetUrl = "asset://cn_iptv.m3u",
        ),
        BuiltInRegion(
            id = "hk",
            name = "香港",
            subtitle = "香港网络出口 · 130 个频道 / 576 条线路",
            assetUrl = "asset://hk_iptv.m3u",
        ),
    )

    /**
     * 根据系统/电视区域设置选择默认电视源：中国大陆（CN）优先使用大陆源，其余地区统一使用香港源。
     */
    fun defaultRegionIndex(locale: Locale = Locale.getDefault()): Int {
        val targetId = if (locale.country.equals("CN", ignoreCase = true)) "cn" else "hk"
        return BUILT_IN_REGIONS.indexOfFirst { it.id == targetId }.takeIf { it >= 0 } ?: 0
    }

    /**
     * 订阅源
     */
    val IPTV_SOURCE_LIST = IptvSourceList(
        BUILT_IN_REGIONS.map { region ->
            IptvSource(
                name = "${region.name}精选电视源",
                url = region.assetUrl,
            )
        }
    )
    /*  历史列表大小 */
    const val MAX_CHANNEL_HISTORY_SIZE = 15

    /**
     * 订阅源缓存时间（毫秒）
     */
    const val IPTV_SOURCE_CACHE_TIME = 1000 * 60 * 60L // 24小时

    /**
     * 节目单来源
     */
    val EPG_SOURCE_LIST = EpgSourceList(
        listOf(
            EpgSource(
                name = "范明明节目单",
                url = "https://live.fanmingming.com/e.xml",
            ),
            EpgSource(
                name = "默认节目单 综合",
                url = "https://gitee.com/mytv-android/myepg/raw/master/output/epg.gz",
            ),
        )
    )

    /**
     * 节目单刷新时间阈值（小时）
     */
    const val EPG_REFRESH_TIME_THRESHOLD = 0 // 全天允许首次刷新

    /**
     * 网页源央视频Cookie
     */
    const val HYBRID_YANGSHIPIN_COOKIE = ""
    
    /**
     * 频道图标提供
     *
     * {name} 频道名称
     *
     * {name|lowercase} 转成小写
     *
     * {name|uppercase} 转成大写
     *
     */
    const val CHANNEL_LOGO_PROVIDER = "https://live.fanmingming.com/tv/{name}.png"

    /**
     * GitHub加速代理地址（默认线路）。清单与设置页共见 GithubMirror：
     * ghp.ci 已不再解析，换用 2026-11-17 实测可用的 gh-proxy.org。
     */
    const val GITHUB_PROXY = "https://gh-proxy.org/"

    /**
     * Git最新版本信息
     */
    val GIT_RELEASE_LATEST_URL = mapOf(
        "stable" to "https://api.github.com/repos/deanjiang/enamel-tv/releases/latest",
        "beta" to "https://api.github.com/repos/deanjiang/enamel-tv/releases/latest",
        "dev" to "https://api.github.com/repos/deanjiang/enamel-tv/releases/latest",
    )

    /**
     * 网络请求重试次数
     */
    const val NETWORK_RETRY_COUNT = 10L

    /**
     * 网络请求重试间隔时间（毫秒）
     */
    const val NETWORK_RETRY_INTERVAL = 1000L

    /**
     * 播放器 userAgent
     */
    const val VIDEO_PLAYER_USER_AGENT = "Mytv.Android"

    /**
     * 播放器加载超时
     */
    const val VIDEO_PLAYER_LOAD_TIMEOUT = 1000L * 10 // 10秒

    /**
     * 播放器加载超时（WebView）
     */
    const val WEBVIEW_LOAD_TIMEOUT = 1000L * 10 // 10秒

    /**
     * 播放器加载缓存时间
     */
    const val VIDEO_PLAYER_BUFFER_TIME = 0L

    /**
     * 播放器 停滞重试超时（0=关闭）
     */
    const val VIDEO_PLAYER_STALL_RETRY_TIMEOUT = 0L

    /**
     * 日志历史最大保留条数
     */
    const val LOG_HISTORY_MAX_SIZE = 100

    /**
     * 界面 临时频道界面显示时间
     */
    const val UI_TEMP_CHANNEL_SCREEN_SHOW_DURATION = 2000L // 2秒

    /**
     * 界面 超时未操作自动关闭界面
     */
    const val UI_SCREEN_AUTO_CLOSE_DELAY = 1000L * 15 // 15秒

    /**
     * 界面 时间显示前后范围
     */
    const val UI_TIME_SCREEN_SHOW_DURATION = 1000L * 30 // 前后30秒

    /**
     * 界面 缓冲指示起显延迟：短于该时长的缓冲不上屏
     */
    const val UI_BUFFERING_INDICATOR_DELAY = 200L // 200毫秒

    /**
     * 直播进度 最大回退时间
     */
    const val LIVE_SEEKTO_MAX_REWIND_HOURS = 48L // 48小时
    const val LIVE_SEEKTO_MAX_REWIND_TIME = LIVE_SEEKTO_MAX_REWIND_HOURS * 60 * 60 * 1000 // 48小时转毫秒

    const val DEFAULT_LOCAL_SYNC_FILE_PATH =  "file:///storage/emulated/0/Download/"

    const val APP_AUTHORITY = "android"
    const val APP_SCHEME = "mytv"
}