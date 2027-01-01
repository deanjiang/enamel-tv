package com.github.mytv.android.ui.screensold.quickop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.mytv.core.data.entities.channel.Channel
import com.github.mytv.core.data.entities.channel.ChannelList
import com.github.mytv.core.data.entities.epg.EpgList
import com.github.mytv.core.data.entities.epg.EpgList.Companion.recentProgramme
import com.github.mytv.core.data.entities.epg.EpgProgramme
import com.github.mytv.core.data.entities.epg.EpgProgrammeRecent
import com.github.mytv.android.ui.material.VideoOverlayEdge
import com.github.mytv.android.ui.material.VideoOverlayScrim
import com.github.mytv.android.ui.material.VideoOverlayScrimDefaults
import com.github.mytv.android.ui.screen.live.channels.components.LiveChannelsChannelInfo
import com.github.mytv.android.ui.screen.settings.SettingsSubCategories
import com.github.mytv.android.ui.screensold.channel.ChannelTempHudContent
import com.github.mytv.android.ui.screensold.components.rememberScreenAutoCloseState
import com.github.mytv.android.ui.screensold.quickop.components.QuickOpBtnList
import com.github.mytv.android.ui.screensold.videoplayer.VideoPlayerDisplayMode
import com.github.mytv.android.ui.screensold.videoplayer.player.VideoPlayer
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.android.ui.tooling.PreviewWithLayoutGrids
import com.github.mytv.android.ui.utils.Configs
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import dev.chrisbanes.haze.HazeState
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuPanel
import com.github.mytv.android.ui.screensold.components.LocalCeramicSurface
import com.github.mytv.android.ui.rememberChildPadding
import com.github.mytv.android.ui.theme.LocalDynamicCinemaTokens

@Composable
fun QuickOpScreen(
    modifier: Modifier = Modifier,
    hazeStateProvider: () -> HazeState = { HazeState() },
    currentChannelProvider: () -> Channel = { Channel() },
    currentChannelLineIdxProvider: () -> Int = { 0 },
    channelLinePositionProvider: (() -> Pair<Int, Int>)? = null,
    epgListProvider: () -> EpgList = { EpgList() },
    isInTimeShiftProvider: () -> Boolean = { false },
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme? = { null },
    videoPlayerMetadataProvider: () -> VideoPlayer.Metadata = { VideoPlayer.Metadata() },
    videoPlayerRealtimeBitrateProvider: () -> Int? = { null },
    videoPlayerDisplayModeProvider: () -> VideoPlayerDisplayMode = { Configs.videoPlayerDisplayMode },
    videoPlayerIndicatorProvider:()-> Boolean = { true },
    isFavoriteProvider: () -> Boolean = { false },
    isZappingProvider: () -> Boolean = { false },
    recentEpgProgrammeProvider: ((Channel) -> EpgProgrammeRecent?)? = null,
    onShowIptvSource: () -> Unit = {},
    onShowEpg: () -> Unit = {},
    onShowChannelLine: () -> Unit = {},
    onShowVideoPlayerController: () -> Unit = {},
    onShowVideoPlayerDisplayMode: () -> Unit = {},
    onShowVideoPlayerCore: () -> Unit = {},
    onVideoPlayerForceSoftDecodeModified: () -> Unit = {},
    onShowVideoPlayerSuperResolution: () -> Unit = {},
    onShowVideoPlayerFrameInterpolation: () -> Unit = {},
    onShowVideoTracks: () -> Unit = {},
    onShowAudioTracks: () -> Unit = {},
    onShowSubtitleTracks: () -> Unit = {},
    onShowCast: () -> Unit = {},
    /** 「声音」按钮文案；null 不显示（外部投屏等不是频道的播放） */
    fusionAudioLabelProvider: () -> String? = { null },
    onShowFusionAudio: () -> Unit = {},
    onClearCache: () -> Unit = {},
    toSettingsScreen: (SettingsSubCategories?) -> Unit = {},
    toDashboardScreen: () -> Unit = {},
    onChannelUp: () -> Unit = {},
    onChannelDown: () -> Unit = {},
    onClose: () -> Unit = {},
) {
    val screenAutoCloseState = rememberScreenAutoCloseState(onTimeout = onClose)
    val lastZapAtMs = remember { mutableLongStateOf(0L) }

    Box(
        modifier = modifier
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                            val now = SystemClock.uptimeMillis()
                            if (event.nativeKeyEvent.repeatCount == 0 || now - lastZapAtMs.longValue >= 85L) {
                                lastZapAtMs.longValue = now
                                screenAutoCloseState.active()
                                onChannelUp()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                            val now = SystemClock.uptimeMillis()
                            if (event.nativeKeyEvent.repeatCount == 0 || now - lastZapAtMs.longValue >= 85L) {
                                lastZapAtMs.longValue = now
                                screenAutoCloseState.active()
                                onChannelDown()
                            }
                            true
                        }
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyUp) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> true
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            .fillMaxSize(),
    ) {
        QuickOpScreenBottom(
            hazeStateProvider = hazeStateProvider,
            currentChannelProvider = currentChannelProvider,
            currentChannelLineIdxProvider = currentChannelLineIdxProvider,
            channelLinePositionProvider = channelLinePositionProvider,
            epgListProvider = epgListProvider,
            isInTimeShiftProvider = isInTimeShiftProvider,
            currentPlaybackEpgProgrammeProvider = currentPlaybackEpgProgrammeProvider,
            videoPlayerMetadataProvider = videoPlayerMetadataProvider,
            videoPlayerRealtimeBitrateProvider = videoPlayerRealtimeBitrateProvider,
            videoPlayerDisplayModeProvider = videoPlayerDisplayModeProvider,
            videoPlayerIndicatorProvider = videoPlayerIndicatorProvider,
            isFavoriteProvider = isFavoriteProvider,
            isZappingProvider = isZappingProvider,
            recentEpgProgrammeProvider = recentEpgProgrammeProvider,
            onShowIptvSource = onShowIptvSource,
            onShowEpg = onShowEpg,
            onShowChannelLine = onShowChannelLine,
            onShowVideoPlayerController = onShowVideoPlayerController,
            onShowVideoPlayerDisplayMode = onShowVideoPlayerDisplayMode,
            onShowVideoPlayerCore = onShowVideoPlayerCore,
            onVideoPlayerForceSoftDecodeModified = onVideoPlayerForceSoftDecodeModified,
            onShowVideoPlayerSuperResolution = onShowVideoPlayerSuperResolution,
            onShowVideoPlayerFrameInterpolation = onShowVideoPlayerFrameInterpolation,
            onShowVideoTracks = onShowVideoTracks,
            onShowAudioTracks = onShowAudioTracks,
            onShowSubtitleTracks = onShowSubtitleTracks,
            onShowCast = onShowCast,
            fusionAudioLabelProvider = fusionAudioLabelProvider,
            onShowFusionAudio = onShowFusionAudio,
            onShowMoreSettings = { toSettingsScreen(null) },
            onShowDashboardScreen = toDashboardScreen,
            onClearCache = onClearCache,
            onUserAction = { screenAutoCloseState.active() },
        )
    }
}

/**
 * 底部渐变托住信息与按钮两行（高度 = 内容 + VerticalExtent）：信息与换台信息条同一套排版（标签保留），
 * 只少了简介与下一档；按钮在下，只有图标与文字。
 */
@Composable
private fun QuickOpScreenBottom(
    modifier: Modifier = Modifier,
    hazeStateProvider: () -> HazeState = { HazeState() },
    currentChannelProvider: () -> Channel = { Channel() },
    currentChannelLineIdxProvider: () -> Int = { 0 },
    channelLinePositionProvider: (() -> Pair<Int, Int>)? = null,
    epgListProvider: () -> EpgList = { EpgList() },
    isInTimeShiftProvider: () -> Boolean = { false },
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme? = { null },
    videoPlayerMetadataProvider: () -> VideoPlayer.Metadata = { VideoPlayer.Metadata() },
    videoPlayerRealtimeBitrateProvider: () -> Int? = { null },
    videoPlayerDisplayModeProvider: () -> VideoPlayerDisplayMode = { Configs.videoPlayerDisplayMode },
    videoPlayerIndicatorProvider:()-> Boolean = { true },
    isFavoriteProvider: () -> Boolean = { false },
    isZappingProvider: () -> Boolean = { false },
    recentEpgProgrammeProvider: ((Channel) -> EpgProgrammeRecent?)? = null,
    onShowIptvSource: () -> Unit = {},
    onShowEpg: () -> Unit = {},
    onShowChannelLine: () -> Unit = {},
    onShowVideoPlayerController: () -> Unit = {},
    onShowVideoPlayerDisplayMode: () -> Unit = {},
    onShowVideoPlayerCore: () -> Unit = {},
    onVideoPlayerForceSoftDecodeModified: () -> Unit = {},
    onShowVideoPlayerSuperResolution: () -> Unit = {},
    onShowVideoPlayerFrameInterpolation: () -> Unit = {},
    onShowVideoTracks: () -> Unit = {},
    onShowAudioTracks: () -> Unit = {},
    onShowSubtitleTracks: () -> Unit = {},
    onShowCast: () -> Unit = {},
    fusionAudioLabelProvider: () -> String? = { null },
    onShowFusionAudio: () -> Unit = {},
    onShowMoreSettings: () -> Unit = {},
    onShowDashboardScreen: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val epgSourceFollowIptv = Configs.epgSourceFollowIptv
    val childPadding = rememberChildPadding()
    val dynamicCinema = LocalDynamicCinemaTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .neuPanel(26.dp),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides NeuPalette.Label,
                LocalCeramicSurface provides true,
            ) {
            Column(
                modifier = Modifier.padding(top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                QuickOpChannelHeader(
                    currentChannelProvider = currentChannelProvider,
                    currentChannelLineIdxProvider = currentChannelLineIdxProvider,
                    channelLinePositionProvider = channelLinePositionProvider,
                    epgListProvider = epgListProvider,
                    recentEpgProgrammeProvider = recentEpgProgrammeProvider,
                    epgSourceFollowIptv = epgSourceFollowIptv,
                    isInTimeShiftProvider = isInTimeShiftProvider,
                    currentPlaybackEpgProgrammeProvider = currentPlaybackEpgProgrammeProvider,
                    videoPlayerMetadataProvider = videoPlayerMetadataProvider,
                    isZappingProvider = isZappingProvider,
                )

                QuickOpBtnList(
                    channelProvider = currentChannelProvider,
                    channelLineIdxProvider = currentChannelLineIdxProvider,
                    playerMetadataProvider = videoPlayerMetadataProvider,
                    videoPlayerDisplayModeProvider = videoPlayerDisplayModeProvider,
                    videoPlayerIndicatorProvider = videoPlayerIndicatorProvider,
                    onShowIptvSource = onShowIptvSource,
                    onShowEpg = onShowEpg,
                    onShowChannelLine = onShowChannelLine,
                    onShowVideoPlayerController = onShowVideoPlayerController,
                    onShowVideoPlayerDisplayMode = onShowVideoPlayerDisplayMode,
                    onShowVideoPlayerCore = onShowVideoPlayerCore,
                    onVideoPlayerForceSoftDecodeModified = onVideoPlayerForceSoftDecodeModified,
                    onShowVideoPlayerSuperResolution = onShowVideoPlayerSuperResolution,
                    onShowVideoPlayerFrameInterpolation = onShowVideoPlayerFrameInterpolation,
                    onShowMoreSettings = onShowMoreSettings,
                    onShowVideoTracks = onShowVideoTracks,
                    onShowAudioTracks = onShowAudioTracks,
                    onShowDashboardScreen = onShowDashboardScreen,
                    onShowSubtitleTracks = onShowSubtitleTracks,
                    onShowCast = onShowCast,
                    fusionAudioLabelProvider = fusionAudioLabelProvider,
                    onShowFusionAudio = onShowFusionAudio,
                    onClearCache = onClearCache,
                    onUserAction = onUserAction,
                )
            }
            }
        }
    }
}

@Composable
private fun QuickOpChannelHeader(
    currentChannelProvider: () -> Channel,
    currentChannelLineIdxProvider: () -> Int,
    channelLinePositionProvider: (() -> Pair<Int, Int>)?,
    epgListProvider: () -> EpgList,
    recentEpgProgrammeProvider: ((Channel) -> EpgProgrammeRecent?)?,
    epgSourceFollowIptv: Boolean,
    isInTimeShiftProvider: () -> Boolean,
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme?,
    videoPlayerMetadataProvider: () -> VideoPlayer.Metadata,
    isZappingProvider: () -> Boolean,
) {
    val channel = currentChannelProvider()
    val lineTag = channelLinePositionProvider?.invoke()?.let { (pos, total) ->
        if (total > 0) "线路 $pos/$total" else null
    } ?: run {
        val lineCount = channel.lineList.size
        val safeLineIdx = currentChannelLineIdxProvider().coerceIn(0, (lineCount - 1).coerceAtLeast(0))
        if (lineCount > 0) "线路 ${safeLineIdx + 1}/$lineCount" else null
    }
    val isZapping = isZappingProvider()
    val recentEpg = recentEpgProgrammeProvider?.invoke(channel)
        ?: epgListProvider().recentProgramme(channel, epgSourceFollowIptv)
    val nowProg = currentPlaybackEpgProgrammeProvider() ?: recentEpg?.now
    val videoMeta = if (isZapping) null else videoPlayerMetadataProvider().video
    val videoHeight = videoMeta?.height ?: 0
    val resTag = when {
        videoHeight <= 0 -> null
        videoHeight >= 2160 -> "4K"
        videoHeight >= 1080 -> "1080P"
        videoHeight >= 720 -> "720P"
        else -> "${videoHeight}P"
    }
    val fpsTag = videoMeta?.frameRate?.takeIf { it >= 24f }?.let { "${it.toInt()}fps" }

    CompositionLocalProvider(LocalContentColor provides NeuPalette.Label) {
        ChannelTempHudContent(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            channel = channel,
            nowProg = nowProg,
            nextProg = null,
            lineTag = lineTag,
            resTag = resTag,
            fpsTag = fpsTag,
            isInTimeShift = isInTimeShiftProvider(),
            deferLogoLoad = isZapping,
            compact = true,
        )
    }
}

@Preview(device = "id:automotive_1408p_landscape_with_play")
@Composable
private fun QuickOpScreenPreview() {
    MyTvTheme {
        PreviewWithLayoutGrids {
            QuickOpScreen(
                currentChannelProvider = { Channel.EXAMPLE },
                epgListProvider = {
                    EpgList.example(ChannelList(listOf(Channel.EXAMPLE)))
                },
            )
        }
    }
}
