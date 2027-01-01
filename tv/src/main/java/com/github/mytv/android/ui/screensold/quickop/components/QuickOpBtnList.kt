package com.github.mytv.android.ui.screensold.quickop.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import kotlinx.coroutines.flow.distinctUntilChanged
import com.github.mytv.core.data.entities.channel.Channel
import com.github.mytv.android.ui.rememberChildPadding
import com.github.mytv.android.ui.screen.settings.settingsVM
import com.github.mytv.android.ui.screensold.videoplayer.VideoPlayerDisplayMode
import com.github.mytv.android.ui.screensold.videoplayer.player.VideoPlayer
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuSubtleRaised
import com.github.mytv.android.ui.theme.LocalDynamicCinemaTokens
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.android.ui.utils.Configs
import com.github.mytv.android.ui.utils.focusOnLaunchedSaveable
import com.github.mytv.core.util.utils.humanizeLanguage
import com.github.mytv.core.util.utils.humanizeAudioChannels
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import com.github.mytv.android.ui.material.LazyRow
import com.github.mytv.android.ui.material.Visibility
import com.github.mytv.android.ui.utils.handleKeyEvents
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.github.mytv.android.ui.utils.tryRequestFocus
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.focusRequester
import com.github.mytv.android.R
import com.github.mytv.core.designsystem.Icon.Filled
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.gestures.Orientation
import com.github.mytv.android.ui.material.scrollFadingEdges

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickOpBtnList(
    modifier: Modifier = Modifier,
    channelProvider: () -> Channel = { Channel.EMPTY },
    channelLineIdxProvider: () -> Int = { 0 },
    playerMetadataProvider: () -> VideoPlayer.Metadata = { VideoPlayer.Metadata() },
    videoPlayerDisplayModeProvider: () -> VideoPlayerDisplayMode = { Configs.videoPlayerDisplayMode },
    videoPlayerIndicatorProvider:() -> Boolean = { true },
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
    /** 「声音」按钮文案（声音来自哪个频道）；null 不显示 */
    fusionAudioLabelProvider: () -> String? = { null },
    onShowFusionAudio: () -> Unit = {},
    onShowMoreSettings: () -> Unit = {},
    onShowDashboardScreen: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val childPadding = rememberChildPadding()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val firstBtnFocusRequester = remember { FocusRequester() }
    val lastBtnFocusRequester = remember { FocusRequester() }
    var hasBtnListFocus by remember { mutableStateOf(false) }
    val playerMetadata = playerMetadataProvider()
    val fusionAudioLabel = fusionAudioLabelProvider()
    val settingsViewModel = settingsVM
    var currentVideoTrack = ""
    var currentAudioTrack = ""
    var currentSubtitleTrack = ""
    val string_channel_line = stringResource(R.string.ui_channel_view_route)

    // 每次打开菜单窗口都确保首项按钮稳妥拿到焦点（等待布局帧，避免首帧落空导致遥控按键失效）
    LaunchedEffect(Unit) {
        repeat(4) {
            withFrameNanos { }
            if (hasBtnListFocus) return@LaunchedEffect
            if (firstBtnFocusRequester.tryRequestFocus()) return@LaunchedEffect
        }
    }

    // 切换频道导致 WebView/播放器按钮组动态变化时，若焦点意外丢失立即自动恢复到首项
    LaunchedEffect(videoPlayerIndicatorProvider()) {
        withFrameNanos { }
        if (!hasBtnListFocus) {
            firstBtnFocusRequester.tryRequestFocus()
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.distinctUntilChanged()
            .collect {
                onUserAction()
            }
    }

    fun focusFirstBtn() {
        coroutineScope.launch {
            listState.scrollToItem(0)
            withFrameNanos { }
            if (!firstBtnFocusRequester.tryRequestFocus()) {
                withFrameNanos { }
                firstBtnFocusRequester.tryRequestFocus()
            }
        }
    }

    fun focusLastBtn() {
        coroutineScope.launch {
            val lastIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            listState.scrollToItem(lastIdx)
            withFrameNanos { }
            if (!lastBtnFocusRequester.tryRequestFocus()) {
                withFrameNanos { }
                lastBtnFocusRequester.tryRequestFocus()
            }
        }
    }

    // 按用途归类为若干极含蓄的微凸陶瓷托盘，槽内按钮聚焦浮起
    LazyRow(
        modifier = modifier.onFocusChanged {
            hasBtnListFocus = it.hasFocus
            if (it.hasFocus) onUserAction()
        },
        state = listState,
        initialFocusRequester = firstBtnFocusRequester,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
    ) { _ ->
        item(key = "group-channel") {
            QuickOpBtnWell {
                QuickOpBtn(
                    modifier = Modifier
                        .focusRequester(firstBtnFocusRequester)
                        .handleKeyEvents(onLeft = { focusLastBtn() }),
                    title = stringResource(R.string.ui_channel_view_source),
                    imageVector = Filled.Subscriptions,
                    onFocused = onUserAction,
                    onSelect = onShowIptvSource,
                )
                QuickOpBtn(
                    title = stringResource(R.string.ui_channel_view_epg),
                    imageVector = Filled.TvGuide,
                    onFocused = onUserAction,
                    onSelect = onShowEpg,
                )
                val lineName by remember {
                    derivedStateOf {
                        channelProvider().lineList.getOrNull(channelLineIdxProvider())?.name
                            ?: "${string_channel_line}%d".format(channelLineIdxProvider() + 1)
                    }
                }
                QuickOpBtn(
                    title = lineName,
                    imageVector = Filled.FormatListBulleted,
                    onFocused = onUserAction,
                    onSelect = onShowChannelLine,
                )
            }
        }

        item(key = "group-playback") {
            QuickOpBtnWell {
                QuickOpBtn(
                    title = stringResource(R.string.ui_channel_view_playback_control),
                    imageVector = Filled.ControlCamera,
                    onFocused = onUserAction,
                    onSelect = onShowVideoPlayerController,
                )
                QuickOpBtn(
                    title = videoPlayerDisplayModeProvider().label,
                    imageVector = Filled.AspectRatio,
                    onFocused = onUserAction,
                    onSelect = onShowVideoPlayerDisplayMode,
                )
                if (videoPlayerIndicatorProvider()) {
                    QuickOpBtn(
                        title = "${stringResource(R.string.ui_channel_view_player1)}${Configs.videoPlayerCore.label}",
                        imageVector = Filled.PlayCircle,
                        onFocused = onUserAction,
                        onSelect = onShowVideoPlayerCore,
                    )
                    QuickOpBtn(
                        title = ForceDecodeLabel(Configs.videoPlayerForceSoftDecode),
                        imageVector = Filled.SettingsInputSvideo,
                        onFocused = onUserAction,
                        onSelect = {
                            Configs.videoPlayerForceSoftDecode = !Configs.videoPlayerForceSoftDecode
                            onVideoPlayerForceSoftDecodeModified()
                        },
                    )
                }
            }
        }

        if (videoPlayerIndicatorProvider()) {
            item(key = "group-enhancement") {
                QuickOpBtnWell {
                    QuickOpBtn(
                        title = SuperResolutionLabel(Configs.videoPlayerSuperResolutionMode),
                        imageVector = Filled.FullHd,
                        onFocused = onUserAction,
                        onSelect = onShowVideoPlayerSuperResolution,
                    )
                    QuickOpBtn(
                        title = FrameInterpolationLabel(
                            Configs.videoPlayerFrameInterpolationMode,
                            Configs.videoPlayerInterpolationTargetFps,
                        ),
                        imageVector = Filled.SyncAlt,
                        onFocused = onUserAction,
                        onSelect = onShowVideoPlayerFrameInterpolation,
                    )
                }
            }

            if (playerMetadata.videoTracks.isNotEmpty() ||
                playerMetadata.audioTracks.isNotEmpty() ||
                playerMetadata.subtitleTracks.isNotEmpty() ||
                fusionAudioLabel != null
            ) {
                item(key = "group-tracks") {
                    QuickOpBtnWell {
                        if (playerMetadata.videoTracks.isNotEmpty()) {
                            QuickOpBtn(
                                title = playerMetadataProvider().video?.shortLabel ?: stringResource(R.string.ui_channel_view_video_track),
                                imageVector = Filled.VideoLibrary,
                                onFocused = onUserAction,
                                onSelect = onShowVideoTracks,
                            )
                        }
                        if (playerMetadata.audioTracks.isNotEmpty()) {
                            QuickOpBtn(
                                title = playerMetadataProvider().audio?.shortLabel ?: stringResource(R.string.ui_channel_view_audio_track),
                                imageVector = Filled.MusicNote,
                                onFocused = onUserAction,
                                onSelect = onShowAudioTracks,
                            )
                        }
                        if (fusionAudioLabel != null) {
                            QuickOpBtn(
                                title = fusionAudioLabel,
                                imageVector = Filled.VolumeUp,
                                onFocused = onUserAction,
                                onSelect = onShowFusionAudio,
                            )
                        }
                        if (playerMetadata.subtitleTracks.isNotEmpty()) {
                            QuickOpBtn(
                                title = playerMetadataProvider().subtitle?.shortLabel ?: stringResource(R.string.ui_channel_view_subtitle),
                                imageVector = Filled.Subtitles,
                                onFocused = onUserAction,
                                onSelect = onShowSubtitleTracks,
                            )
                        }
                    }
                }
            }
        }

        item(key = "group-system") {
            QuickOpBtnWell {
                QuickOpBtn(
                    title = stringResource(R.string.ui_channel_view_cast),
                    imageVector = Filled.Cast,
                    onFocused = onUserAction,
                    onSelect = onShowCast,
                )
                QuickOpBtn(
                    title = stringResource(R.string.ui_channel_view_clear_cache),
                    imageVector = Filled.ClearAll,
                    onFocused = onUserAction,
                    onSelect = onClearCache,
                )
                QuickOpBtn(
                    title = ShowPlayerMetadataLabel(Configs.debugShowVideoPlayerMetadata),
                    imageVector = Filled.Info,
                    onFocused = onUserAction,
                    onSelect = {
                        Configs.debugShowVideoPlayerMetadata = !Configs.debugShowVideoPlayerMetadata
                    },
                )
                QuickOpBtn(
                    title = stringResource(R.string.ui_channel_view_home),
                    imageVector = Filled.Home,
                    onFocused = onUserAction,
                    onSelect = onShowDashboardScreen,
                )
                QuickOpBtn(
                    modifier = Modifier
                        .focusRequester(lastBtnFocusRequester)
                        .handleKeyEvents(onRight = { focusFirstBtn() }),
                    title = stringResource(R.string.ui_dashboard_module_settings),
                    imageVector = Filled.Settings,
                    onFocused = onUserAction,
                    onSelect = onShowMoreSettings,
                )
            }
        }
    }
}

/** 微凸陶瓷分组托盘：极含蓄地轻度隆起以区隔功能组，与代表生效态的浅凹槽及焦点悬浮按钮层次分明 */
@Composable
private fun QuickOpBtnWell(
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .neuSubtleRaised(14.dp)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun ForceDecodeLabel(forceDecode: Boolean): String {
    return if (forceDecode) {
        stringResource(R.string.ui_channel_view_force_soft_decode)
    } else {
        stringResource(R.string.ui_channel_view_auto_decode)
    }
}

@Composable
fun ShowPlayerMetadataLabel(showPlayerMetadata: Boolean): String {
    return if (showPlayerMetadata) {
        stringResource(R.string.ui_debug_hide_player_metadata)
    } else {
        stringResource(R.string.ui_debug_show_player_metadata)
    }
}
@Preview
@Composable
private fun QuickOpBtnListPreview() {
    MyTvTheme {
        QuickOpBtnList()
    }
}

@Composable
fun SuperResolutionLabel(mode: Configs.VideoPlayerSuperResolutionMode): String {
    return stringResource(mode.labelResId)
}

@Composable
fun FrameInterpolationLabel(mode: Configs.VideoPlayerFrameInterpolationMode): String {
    return stringResource(mode.labelResId)
}

@Composable
fun FrameInterpolationLabel(
    mode: Configs.VideoPlayerFrameInterpolationMode,
    targetFps: Configs.VideoPlayerInterpolationTargetFps,
): String {
    val modeLabel = stringResource(mode.labelResId)
    return if (targetFps == Configs.VideoPlayerInterpolationTargetFps.AUTO) {
        modeLabel
    } else {
        "$modeLabel · ${stringResource(targetFps.labelResId)}"
    }
}
