package com.github.mytv.android.ui.screensold.classicchannel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.github.mytv.android.BuildConfig
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuCeramicRow
import com.github.mytv.android.ui.neu.neuInset
import com.github.mytv.android.ui.neu.neuPanel
import com.github.mytv.android.ui.neu.neuRaised
import com.github.mytv.android.ui.screen.update.UpdateViewModel
import com.github.mytv.android.ui.screen.update.updateVM
import com.github.mytv.android.ui.screensold.components.LocalCeramicSurface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import com.github.mytv.android.ui.utils.handleKeyEvents
import com.github.mytv.android.ui.utils.tryRequestFocus
import com.github.mytv.core.data.utils.Constants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.core.view.HapticFeedbackConstantsCompat
import android.view.SoundEffectConstants
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import com.github.mytv.core.data.entities.channel.Channel
import com.github.mytv.core.data.entities.channel.ChannelGroup
import com.github.mytv.core.data.entities.channel.ChannelGroupList
import com.github.mytv.core.data.entities.channel.ChannelGroupList.Companion.channelList
import com.github.mytv.core.data.entities.channel.ChannelGroupList.Companion.channelListUnique
import com.github.mytv.core.data.entities.channel.ChannelList
import com.github.mytv.core.data.entities.epg.EpgList
import com.github.mytv.core.data.entities.epg.EpgList.Companion.match
import com.github.mytv.core.data.entities.epg.EpgList.Companion.recentProgramme
import com.github.mytv.core.data.entities.epg.EpgProgramme
import com.github.mytv.core.data.entities.epg.EpgProgrammeReserveList
import com.github.mytv.core.data.entities.iptvsource.IptvSource
import com.github.mytv.core.data.entities.iptvsource.IptvSourceList
import com.github.mytv.android.ui.material.VideoOverlayEdge
import com.github.mytv.android.ui.material.VideoOverlayScrim
import com.github.mytv.android.ui.material.VideoOverlayScrimDefaults
import com.github.mytv.android.ui.material.Visibility
import com.github.mytv.android.ui.screen.live.channels.components.LiveChannelsChannelInfo
import com.github.mytv.android.ui.screensold.channel.ChannelScreenTopRight
import com.github.mytv.android.ui.screensold.classicchannel.components.ClassicChannelGroupItemList
import com.github.mytv.android.ui.screensold.classicchannel.components.ClassicChannelItemList
import com.github.mytv.android.ui.screensold.classicchannel.components.ClassicEpgItemList
import com.github.mytv.android.ui.screensold.classicchannel.components.ClassicIptvSourceItemList
import com.github.mytv.android.ui.screensold.components.rememberScreenAutoCloseState
import com.github.mytv.android.ui.screensold.videoplayer.player.VideoPlayer
import com.github.mytv.android.ui.theme.LocalDynamicCinemaTokens
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.android.ui.theme.SAFE_AREA_VERTICAL_PADDING
import com.github.mytv.android.ui.tooling.PreviewWithLayoutGrids
import com.github.mytv.android.ui.utils.gridColumns
import kotlin.math.max
import com.github.mytv.android.ui.utils.ChannelChangeSource
import com.github.mytv.android.ui.utils.Configs
import com.github.mytv.android.ui.utils.DevicePerformance
import com.github.mytv.android.ui.utils.IptvSourceLoader
import com.github.mytv.android.ui.utils.IptvSourcePreview
import com.github.mytv.android.ui.utils.IptvSourcePreviewRequest
import com.github.mytv.android.ui.utils.IptvSourcePreviewRequests
import com.github.mytv.android.R
import androidx.compose.ui.res.stringResource
import dev.chrisbanes.haze.HazeState
import com.github.mytv.android.ui.screen.components.PasswordDialog
import com.github.mytv.core.designsystem.Icon.Filled

private val ENCRYPTED_GROUP_REGEX = Regex(".*_\\d+$")

private data class FlattenedChannelCatalog(
    val channels: ChannelList,
    val groupStartIndex: Map<ChannelGroup, Int>,
    val startIndexToGroupName: Map<Int, String>,
    val indexToGroup: List<ChannelGroup>,
    val channelNoByName: Map<String, String>,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClassicChannelScreen(
    modifier: Modifier = Modifier,
    hazeStateProvider: () -> HazeState = { HazeState() },
    channelGroupListProvider: () -> ChannelGroupList = { ChannelGroupList() },
    favoriteChannelListProvider: () -> ChannelList = { ChannelList() },
    historyChannelListProvider: () -> ChannelList = { ChannelList() },
    currentChannelProvider: () -> Channel = { Channel() },
    currentChannelLineIdxProvider: () -> Int = { 0 },
    // 第二个参数是起播来源，第三个是用户点选时所在的分组名（来源为分组时用于换台）
    onChannelSelected: (Channel, ChannelChangeSource, String) -> Unit = { _, _, _ -> },
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    epgListProvider: () -> EpgList = { EpgList() },
    epgProgrammeReserveListProvider: () -> EpgProgrammeReserveList = { EpgProgrammeReserveList() },
    showEpgProgrammeProgressProvider: () -> Boolean = { false },
    onEpgProgrammePlayback: (Channel, EpgProgramme) -> Unit = { _, _ -> },
    onEpgProgrammeReserve: (Channel, EpgProgramme) -> Unit = { _, _ -> },
    onEpgProgrammeLive: (Channel) -> Unit = { _ -> },
    isInTimeShiftProvider: () -> Boolean = { false },
    supportPlaybackProvider: (Channel) -> Boolean = { false },
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme? = { null },
    videoPlayerMetadataProvider: () -> VideoPlayer.Metadata = { VideoPlayer.Metadata() },
    videoPlayerRealtimeBitrateProvider: () -> Int? = { null },
    channelFavoriteEnabledProvider: () -> Boolean = { false },
    channelFavoriteListVisibleProvider: () -> Boolean = { false },
    onChannelFavoriteListVisibleChange: (Boolean) -> Unit = {},
    channelHistoryEnabledProvider: () -> Boolean = { false },
    channelHistoryListVisibleProvider: () -> Boolean = { false },
    onChannelHistoryListVisibleChange: (Boolean) -> Unit = {},
    iptvSourceListProvider: () -> IptvSourceList = { IptvSourceList() },
    currentIptvSourceProvider: () -> IptvSource = { IptvSource() },
    onIptvSourceChanged: (IptvSource, IptvSourcePreview?) -> Unit = { _, _ -> },
    onClose: () -> Unit = {},
) {
    val hazeState = hazeStateProvider()
    val performanceMode = DevicePerformance.isLowPerformance

    var showPasswordDialog by remember { mutableStateOf(false) }
    var pendingGroup by remember { mutableStateOf<ChannelGroup?>(null) }

    val screenAutoCloseState = rememberScreenAutoCloseState(onTimeout = {
        if (!showPasswordDialog) onClose()
    })
    val channelGroupList = channelGroupListProvider()
    val currentChannel = currentChannelProvider()
    val channelFavoriteListVisible = channelFavoriteListVisibleProvider()
    val channelHistoryListVisible = channelHistoryListVisibleProvider()
    val coroutineScope = rememberCoroutineScope()
    val channel_empty_string = stringResource(R.string.ui_channel_empty)
    val all_channels_string = stringResource(R.string.ui_dashboard_module_all_channels)
    val channel_favorite_string = stringResource(R.string.ui_dashboard_module_favorites)
    val channel_history_string = stringResource(R.string.ui_dashboard_module_recently_watched)
    var previewIptvSource by remember { mutableStateOf(currentIptvSourceProvider()) }
    var previewChannelGroupList by remember { mutableStateOf(channelGroupList) }
    // 初始目录已做展示处理，不能把它当成可复用的 RAW 快照。
    var loadedPreview by remember { mutableStateOf<IptvSourcePreview?>(null) }
    val previewRequests = remember(coroutineScope) {
        IptvSourcePreviewRequests(coroutineScope) { IptvSourceLoader.loadPreview(it) }
    }
    DisposableEffect(previewRequests) {
        onDispose { previewRequests.cancel() }
    }
    val emptyChannelGroup = remember {
        ChannelGroup(name = channel_empty_string)
    }
    val emptyChannelGroupList = remember {
        ChannelGroupList(listOf(emptyChannelGroup))
    }
    val epgAlways = Configs.alwaysShowEPGInClassicChannelScreen

    val ClassicPanelScreenFavoriteChannelGroup = remember(channel_favorite_string) { ChannelGroup(name = channel_favorite_string) }
    val ClassicPanelScreenHistoryChannelGroup = remember(channel_history_string) { ChannelGroup(name = channel_history_string) }

    val showAllChannels = Configs.uiClassicShowAllChannels
    val encryptedGroups = Configs.iptvChannelGroupEncrypted
    val allChannelsGroup = remember(channelGroupList, showAllChannels, encryptedGroups, all_channels_string, emptyChannelGroup) {
        if (showAllChannels) {
            ChannelGroup(
                name = all_channels_string,
                channelList = ChannelGroupList(channelGroupList.filter {
                    !encryptedGroups || !it.name.matches(ENCRYPTED_GROUP_REGEX)
                }).channelListUnique,
            )
        } else {
            emptyChannelGroup
        }
    }
    val favoriteEnabled = channelFavoriteEnabledProvider()
    val historyEnabled = channelHistoryEnabledProvider()
    val favoriteList = favoriteChannelListProvider()
    val historyList = historyChannelListProvider()
    // 左侧分组顺序与右侧频道列表方向保持一致：编号小的分组在下方（央视→国际自下而上递增），
    // 按遥控器上键永远是递增方向，下键永远是递减方向；移除冗余的「收藏」分组，仅在最底部保留「最近观看」。
    val currentSourceGroups = remember(channelGroupList, allChannelsGroup, showAllChannels, historyEnabled, ClassicPanelScreenFavoriteChannelGroup, ClassicPanelScreenHistoryChannelGroup) {
        val realList = channelGroupList.filter { it != ClassicPanelScreenFavoriteChannelGroup }
        ChannelGroupList(buildList {
            addAll(realList.asReversed())
            if (showAllChannels) add(allChannelsGroup)
            if (historyEnabled) add(ClassicPanelScreenHistoryChannelGroup)
        })
    }
    val initCurrentGroupIdx by remember {
        mutableStateOf(
            channelGroupList.indexOfFirst { group ->
                group.channelList.any { it.name == currentChannel.name }
            }
        )
    }
    // 同一个频道可能同时出现在多个分组，只按频道名找分组永远落到第一个含它的分组：
    // 在 B 组选台、再开面板光标却回到 A 组。先用上次选台记下的分组名还原，
    // 该分组已不含当前频道（换台/换源/列表变更）时才退回第一个含它的分组。
    // 收藏 / 最近观看是现拼的合成分组，channelList 为空，成员要按实时列表判断。
    val initChannelGroup = remember {
        initialChannelGroup(
            groups = currentSourceGroups,
            lastSelectedGroupName = Configs.classicPanelLastSelectedGroupName,
            currentChannelName = currentChannel.name,
            fallbackGroup = channelGroupList.getOrNull(max(0, initCurrentGroupIdx)),
            channelNamesOf = { group ->
                when {
                    favoriteEnabled && group === ClassicPanelScreenFavoriteChannelGroup ->
                        favoriteList.map { it.name }
                    historyEnabled && group === ClassicPanelScreenHistoryChannelGroup ->
                        historyList.map { it.name }
                    else -> group.channelList.map { it.name }
                }
            },
        )
    }
    // 起播来源决定初始焦点：从主频道页的央视分组点进来，面板就停在那组；
    // 只有来源未知（外部入口）才沿用面板上次停留的收藏 / 最近页。
    val scopeInitialGroup = remember {
        when (Configs.iptvChannelChangeSource) {
            ChannelChangeSource.Favorite -> null
            ChannelChangeSource.History ->
                if (historyEnabled && historyList.any { it.name == currentChannel.name })
                    ClassicPanelScreenHistoryChannelGroup else null
            ChannelChangeSource.All ->
                if (showAllChannels && allChannelsGroup.channelList.any { it.name == currentChannel.name })
                    allChannelsGroup else null
            ChannelChangeSource.Group -> currentSourceGroups.firstOrNull { group ->
                group.name == Configs.iptvChannelChangeGroupName &&
                    group.channelList.any { it.name == currentChannel.name }
            }
            ChannelChangeSource.Auto -> null
        }
    }
    var focusedChannelGroup by remember {
        mutableStateOf(
            scopeInitialGroup ?: if (historyEnabled && channelHistoryListVisible &&
                historyList.any { it.name == currentChannel.name }
            ) {
                ClassicPanelScreenHistoryChannelGroup
            } else {
                initChannelGroup ?: emptyChannelGroup
            }
        )
    }
    val initialFocusedChannel = remember {
        val focusedGroupChannels = when (focusedChannelGroup) {
            ClassicPanelScreenFavoriteChannelGroup -> favoriteList
            ClassicPanelScreenHistoryChannelGroup -> historyList
            else -> focusedChannelGroup.channelList
        }
        if (initCurrentGroupIdx >= 0) {
            currentChannel
        } else {
            focusedGroupChannels.firstOrNull { it.name == currentChannel.name }
                ?: focusedGroupChannels.firstOrNull()
                ?: Channel()
        }
    }
    // 切换分组时才更新列表初始焦点，同组内上下移动焦点只更新 focusedChannelState，
    // 避免整棵 ClassicChannelScreen 与频道列表在每次按上下键时全量重组。
    var groupInitialChannel by remember { mutableStateOf(initialFocusedChannel) }
    val focusedChannelState = remember { mutableStateOf(initialFocusedChannel) }
    var channelGroupListInitialFocusPending by remember { mutableStateOf(false) }
    var channelListInitialFocusPending by remember { mutableStateOf(true) }
    var epgListVisible by remember { mutableStateOf(false) }
    // 打开面板时先出外壳（遮罩/分组栏/占位），频道列表延后一帧再组合：
    // 行内的逐频道 EPG 匹配、台标与焦点申请是大头，拆出首帧后 OK→面板可见明显提前。
    // 频道列表宽度固定 280dp，用等宽占位保证首帧布局不跳。
    var channelListReady by remember { mutableStateOf(true) }
    // 节目单面板过渡状态：右键展开后需等展开动画真正结束（布局稳定）再请求节目焦点，
    // 否则焦点会在动画中被裁剪的布局里交接失败，导致整个面板丢焦点。
    val epgListTransitionState = remember { MutableTransitionState(epgListVisible) }
    val epgListTransition = rememberTransition(epgListTransitionState, label = "epgListVisibility")
    var epgListInitialFocusPending by remember { mutableStateOf(false) }
    LaunchedEffect(epgListVisible) {
        epgListTransitionState.targetState = epgListVisible
        // 面板收起时丢弃未消费的焦点请求，避免它滞留在频道浏览之后才被意外接管。
        if (!epgListVisible) epgListInitialFocusPending = false
    }
    var sourceListVisible by remember { mutableStateOf(false) }
    // 源面板过渡状态：持有后可在退出动画真正结束（布局稳定）再请求分组焦点，避免与收起动画竞争丢焦点。
    val sourceListTransitionState = remember { MutableTransitionState(sourceListVisible) }
    val sourceListTransition = rememberTransition(sourceListTransitionState, label = "sourceListVisibility")
    LaunchedEffect(sourceListVisible) {
        sourceListTransitionState.targetState = sourceListVisible
    }
    var groupWidth by remember { mutableIntStateOf(0) }
    // 左边缘渐变的实际宽度：右下角频道信息的底部渐变据此避开交叠，交界处不叠加变浓
    var startScrimWidthPx by remember { mutableIntStateOf(0) }
    var channelListWidth by remember { mutableIntStateOf(0) }
    var epgListIsFocused by remember { mutableStateOf(false) }
    // 固定三栏 Aerial Ceramic 布局（24 + 168 + 20 + 312 + 20 + 340 + 24 = 908dp <= 960dp），
    // 三栏无需水平滑动即可完整同屏显示！
    val showSourceListFeature = Configs.uiClassicShowSourceList && iptvSourceListProvider().size > 1
    val panelAnimated =
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q && !performanceMode
    val offsetXPx = 0

    fun saveLastSelectedGroupName(name: String) {
        Configs.classicPanelLastSelectedGroupName = name
    }
    fun getLastSelectedGroupName(): String? = Configs.classicPanelLastSelectedGroupName
    fun channelListForGroup(group: ChannelGroup): ChannelList =
        if (previewIptvSource == currentIptvSourceProvider() && group == ClassicPanelScreenFavoriteChannelGroup) {
            favoriteChannelListProvider()
        } else if (previewIptvSource == currentIptvSourceProvider() && group == ClassicPanelScreenHistoryChannelGroup) {
            historyChannelListProvider()
        } else {
            group.channelList
        }
    fun focusFirstAvailableChannel(group: ChannelGroup) {
        val channels = channelListForGroup(group)
        val currentChannelName = currentChannelProvider().name
        val target = channels.firstOrNull { it.name == currentChannelName }
            ?: channels.firstOrNull()
            ?: Channel()
        groupInitialChannel = target
        focusedChannelState.value = target
    }

    val realGroups = remember(previewIptvSource, channelGroupList, previewChannelGroupList) {
        if (previewIptvSource == currentIptvSourceProvider()) channelGroupList else previewChannelGroupList
    }
    val showPoorQuality = Configs.uiShowPoorQualityChannels
    val showUnprobed = Configs.uiShowUnprobedChannels
    val currentChannelName = currentChannel.name
    fun isChannelVisibleByQuality(channel: Channel): Boolean {
        // 当前正在播放的频道始终保留在列表中，避免因质量过滤导致打开面板时找不到自身而焦点跳回顶部
        if (channel.name == currentChannelName) return true
        if (showPoorQuality && showUnprobed) return true
        if (!com.github.mytv.core.data.stores.AppStores.initialized) return true
        return when (com.github.mytv.core.data.stores.AppStores.perfStats.getChannelQualityTier(channel.lineList)) {
            com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.POOR -> showPoorQuality
            com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.UNPROBED -> showUnprobed
            else -> true
        }
    }

    // 完整连续频道目录（自下而上递增：编号最小的 #1 在最底部，编号最大的 #N 在最顶部），
    // 保证遥控器上键永远递增频道号、下键永远递减频道号，且与左侧分组方向完全一致。
    // 同时维护「分组 -> 该组最小编号频道的显示索引」与「显示索引 -> 所属分组」的 O(1) 双向映射。
    // 过滤低质量/未扫描频道时，严格保留原始 unfilteredIndex 对应的频道号，不重排编号。
    val flattenedCatalog = remember(realGroups, encryptedGroups, showPoorQuality, showUnprobed, currentChannelName) {
        val naturalChannels = ArrayList<Channel>()
        val naturalIndexToGroup = ArrayList<ChannelGroup>()
        val groupNaturalFirstIndex = HashMap<ChannelGroup, Int>()
        val channelNoByName = HashMap<String, String>()
        var unfilteredIndex = 0
        for (group in realGroups) {
            if (encryptedGroups && group.name.matches(ENCRYPTED_GROUP_REGEX)) continue
            if (group.channelList.isEmpty()) continue
            for (ch in group.channelList) {
                val naturalNo = (unfilteredIndex + 1).toString().padStart(2, '0')
                unfilteredIndex++
                val resolvedNo = ch.no.takeIf { ch.index >= 0 && it.isNotBlank() && it != "00" } ?: naturalNo
                channelNoByName.putIfAbsent(ch.name, resolvedNo)
                if (!isChannelVisibleByQuality(ch)) continue
                if (!groupNaturalFirstIndex.containsKey(group)) {
                    groupNaturalFirstIndex[group] = naturalChannels.size
                }
                naturalChannels.add(ch)
                naturalIndexToGroup.add(group)
            }
        }
        val total = naturalChannels.size
        val displayChannels = naturalChannels.asReversed()
        val displayIndexToGroup = naturalIndexToGroup.asReversed()
        val groupStartIndex = HashMap<ChannelGroup, Int>(groupNaturalFirstIndex.size)
        val groupBoundaryLabel = HashMap<Int, String>(groupNaturalFirstIndex.size)
        for ((group, naturalFirst) in groupNaturalFirstIndex) {
            val displayIdx = total - 1 - naturalFirst
            groupStartIndex[group] = displayIdx
            groupBoundaryLabel[displayIdx] = group.name.substringBeforeLast("_")
        }
        FlattenedChannelCatalog(
            channels = ChannelList(displayChannels),
            groupStartIndex = groupStartIndex,
            startIndexToGroupName = groupBoundaryLabel,
            indexToGroup = displayIndexToGroup,
            channelNoByName = channelNoByName,
        )
    }

    // 当前正在播放频道所对应的真实分组：驱动左侧分组栏浅槽高亮，
    // 仅在真正切换播放频道时变化，点击或浏览其他分组时保持不动。
    val playingChannelGroup = remember(realGroups, currentChannel.name) {
        realGroups.firstOrNull { group ->
            group.channelList.any { it.name == currentChannel.name }
        } ?: emptyChannelGroup
    }

    val isSyntheticGroup = previewIptvSource == currentIptvSourceProvider() && (
        focusedChannelGroup == ClassicPanelScreenFavoriteChannelGroup ||
            focusedChannelGroup == ClassicPanelScreenHistoryChannelGroup
    )
    var jumpRequestSeq by remember { mutableIntStateOf(0) }
    var channelJumpRequest by remember { mutableStateOf<Triple<Int, Int, Boolean>?>(null) }
    var regionSettingsOpen by remember { mutableStateOf(false) }
    var regionSettingsFocusPending by remember { mutableStateOf(false) }
    var groupEdgeFocusSeq by remember { mutableIntStateOf(0) }
    var groupEdgeFocusRequest by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    val settingsBtnFocusRequester = remember { FocusRequester() }
    val updateViewModel = updateVM
    var focusedRealChannelIndex by remember {
        mutableIntStateOf(
            flattenedCatalog.channels.indexOfFirst { it.name == initialFocusedChannel.name }.coerceAtLeast(0)
        )
    }

    fun jumpToGroupFirstChannel(group: ChannelGroup, requestFocus: Boolean) {
        if (previewIptvSource == currentIptvSourceProvider() &&
            (group == ClassicPanelScreenFavoriteChannelGroup || group == ClassicPanelScreenHistoryChannelGroup)
        ) {
            focusedChannelGroup = group
            focusFirstAvailableChannel(group)
            if (requestFocus) channelListInitialFocusPending = true
            return
        }
        focusedChannelGroup = group
        val startIdx = flattenedCatalog.groupStartIndex[group]
        if (startIdx != null && startIdx in flattenedCatalog.channels.indices) {
            val firstCh = flattenedCatalog.channels[startIdx]
            groupInitialChannel = firstCh
            focusedChannelState.value = firstCh
            focusedRealChannelIndex = startIdx
            jumpRequestSeq += 1
            channelJumpRequest = Triple(startIdx, jumpRequestSeq, requestFocus)
        } else {
            focusFirstAvailableChannel(group)
            if (requestFocus) channelListInitialFocusPending = true
        }
    }

    val showChannelInfoFeature = Configs.uiClassicShowChannelInfo

    ClassicChannelScreenWrapper(
        modifier = modifier.offset { IntOffset(x = offsetXPx, y = 0) },
        hazeState = hazeState,
        offsetXProvider = { offsetXPx },
        onScrimWidthChanged = { startScrimWidthPx = it },
        onClose = onClose,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides NeuPalette.Label,
            LocalCeramicSurface provides true,
        ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // 订阅源列表仅在配置了多个源且开关启用时显示
            if (showSourceListFeature) {
                Box {
                    Visibility(
                        { sourceListVisible },
                        animateLevel = 5,
                        transitionState = sourceListTransitionState,
                    ) {
                        CeramicOverlayColumnPanel(
                            title = stringResource(R.string.ui_channel_view_source),
                            width = 160.dp,
                        ) {
                            ClassicIptvSourceItemList(
                                modifier = Modifier
                                    .focusProperties {
                                        onExit = {
                                            val direction = requestedFocusDirection
                                            if (direction != FocusDirection.Right || previewChannelGroupList == emptyChannelGroupList) {
                                                cancelFocusChange()
                                            }
                                        }
                                    },
                                iptvSourceListProvider = iptvSourceListProvider,
                                currentIptvSourceProvider = currentIptvSourceProvider,
                                onIptvSourceFocused = { source ->
                                    if (previewIptvSource != source) {
                                        previewIptvSource = source
                                        val request = IptvSourcePreviewRequest(source, Configs.iptvSourceCacheTime)
                                        previewRequests.select(
                                            request,
                                            onLoading = {
                                                loadedPreview = null
                                                previewChannelGroupList = emptyChannelGroupList
                                            },
                                            onLoaded = { result ->
                                                if (iptvSourceListProvider().any { it == source }) {
                                                    loadedPreview = result
                                                    previewChannelGroupList = result.channels
                                                    sourceSelectionTargetGroupIndex(result.channels) { it.name != channel_empty_string }
                                                        ?.let { focusedChannelGroup = result.channels[it] }
                                                }
                                            },
                                            onFailure = { previewChannelGroupList = emptyChannelGroupList },
                                        )
                                    }
                                },
                                onIptvSourceSelected = {
                                    if (previewChannelGroupList == emptyChannelGroupList) return@ClassicIptvSourceItemList
                                    sourceListVisible = false
                                    coroutineScope.launch {
                                        if (panelAnimated) {
                                            snapshotFlow {
                                                sourceListTransition.currentState == false &&
                                                    sourceListTransition.currentState == sourceListTransition.targetState &&
                                                    !sourceListTransition.isRunning
                                            }.filter { it }.first()
                                        } else {
                                            withFrameNanos { }
                                        }
                                        channelGroupListInitialFocusPending = true
                                    }
                                },
                                onUserAction = { screenAutoCloseState.active() },
                            )
                        }
                    }
                }
            }

            // Column 1: 频道分组 Ceramic Panel (168dp)，标题左侧「频道」、右侧紧凑圆形设置按钮
            CeramicOverlayColumnPanel(
                title = "频道",
                width = 168.dp,
                modifier = Modifier.onSizeChanged { groupWidth = it.width },
                headerAction = {
                    CircularCeramicSettingsButton(
                        focusRequester = settingsBtnFocusRequester,
                        isActive = regionSettingsOpen,
                        onFocused = {
                            screenAutoCloseState.active()
                            epgListVisible = false
                            regionSettingsOpen = true
                        },
                        onSelect = {
                            screenAutoCloseState.active()
                            epgListVisible = false
                            regionSettingsOpen = true
                            regionSettingsFocusPending = true
                        },
                        onMoveUp = {
                            groupEdgeFocusSeq += 1
                            groupEdgeFocusRequest = false to groupEdgeFocusSeq
                        },
                        onMoveDown = {
                            groupEdgeFocusSeq += 1
                            groupEdgeFocusRequest = true to groupEdgeFocusSeq
                        },
                        onMoveRight = {
                            regionSettingsOpen = true
                            regionSettingsFocusPending = true
                        },
                    )
                },
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ClassicChannelGroupItemList(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .focusProperties {
                                onExit = {
                                    val direction = requestedFocusDirection
                                    when {
                                        !sourceListVisible && direction == FocusDirection.Left && showSourceListFeature -> {
                                            sourceListVisible = true
                                            cancelFocusChange()
                                        }
                                        direction == FocusDirection.Left && !showSourceListFeature -> {
                                            cancelFocusChange()
                                        }
                                        sourceListVisible && direction == FocusDirection.Right -> {
                                            sourceListVisible = false
                                            cancelFocusChange()
                                        }
                                        else -> {
                                        }
                                    }
                                }
                            },
                        channelSourceProvider = { previewIptvSource },
                        channelGroupListProvider = {
                            if (previewIptvSource == currentIptvSourceProvider()) {
                                currentSourceGroups
                            } else {
                                previewChannelGroupList
                            }
                        },
                        initialChannelGroupProvider = { focusedChannelGroup },
                        activeChannelGroupProvider = { playingChannelGroup },
                        isGroupSelectionActiveProvider = { true },
                        onChannelGroupFocused = { group ->
                            regionSettingsOpen = false
                            regionSettingsFocusPending = false
                            channelListInitialFocusPending = false
                            if (Configs.iptvChannelGroupEncrypted && group.name.matches(ENCRYPTED_GROUP_REGEX)) {
                                pendingGroup = group
                                showPasswordDialog = true
                            } else if (group != focusedChannelGroup) {
                                // 在左侧分组栏主动上下切换了不同分组时，右侧频道列表平滑预览到该分组第一个频道
                                jumpToGroupFirstChannel(group, requestFocus = false)
                                if (previewIptvSource == currentIptvSourceProvider()) {
                                    onChannelFavoriteListVisibleChange(group == ClassicPanelScreenFavoriteChannelGroup)
                                    onChannelHistoryListVisibleChange(group == ClassicPanelScreenHistoryChannelGroup)
                                }
                            }
                        },
                        onChannelGroupSelected = { group ->
                            regionSettingsOpen = false
                            regionSettingsFocusPending = false
                            if (!Configs.iptvChannelGroupEncrypted || !group.name.matches(ENCRYPTED_GROUP_REGEX)) {
                                // 用户主动点击分组：立即跳转到该分组对应的第一个频道并聚焦（浅槽仍保持在正在播放频道所属分组）
                                jumpToGroupFirstChannel(group, requestFocus = true)
                                if (previewIptvSource == currentIptvSourceProvider()) {
                                    onChannelFavoriteListVisibleChange(group == ClassicPanelScreenFavoriteChannelGroup)
                                    onChannelHistoryListVisibleChange(group == ClassicPanelScreenHistoryChannelGroup)
                                }
                            }
                        },
                        onMoveDownPastLast = {
                            settingsBtnFocusRequester.tryRequestFocus()
                        },
                        onMoveUpPastFirst = {
                            settingsBtnFocusRequester.tryRequestFocus()
                        },
                        focusEdgeRequestProvider = { groupEdgeFocusRequest },
                        onFocusEdgeRequestConsumed = { groupEdgeFocusRequest = null },
                        shouldRequestInitialFocusProvider = { channelGroupListInitialFocusPending },
                        onInitialFocusRequested = { channelGroupListInitialFocusPending = false },
                        onUserAction = { screenAutoCloseState.active() },
                    )
                    if (updateViewModel.isUpdateAvailable) {
                        Text(
                            text = "发现新版本 v${updateViewModel.latestRelease.version}，可在设置中更新",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                            ),
                            color = NeuPalette.SecondaryLabel,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Column 2: 区域设置 Ceramic Panel 或 频道列表 Ceramic Panel (同宽 312dp，切换零位移)
            if (regionSettingsOpen) {
                RegionSettingsColumnPanel(
                    currentIptvSourceProvider = currentIptvSourceProvider,
                    shouldRequestFocus = regionSettingsFocusPending,
                    onFocusConsumed = { regionSettingsFocusPending = false },
                    onExitLeft = { settingsBtnFocusRequester.tryRequestFocus() },
                    onRegionSelected = { region ->
                        screenAutoCloseState.active()
                        val existingList = Configs.iptvSourceList.value
                        val targetSource = existingList.firstOrNull {
                            it.url.equals(region.assetUrl, ignoreCase = true)
                        } ?: IptvSource(
                            name = "${region.name}精选电视源",
                            url = region.assetUrl,
                        ).also { created ->
                            Configs.iptvSourceList = IptvSourceList(existingList + created)
                        }
                        if (currentIptvSourceProvider().url != targetSource.url) {
                            onIptvSourceChanged(targetSource, null)
                        }
                    },
                )
            } else {
            val displayedChannels = if (isSyntheticGroup) {
                val raw = when (focusedChannelGroup) {
                    ClassicPanelScreenFavoriteChannelGroup -> favoriteChannelListProvider()
                    ClassicPanelScreenHistoryChannelGroup -> historyChannelListProvider()
                    else -> focusedChannelGroup.channelList
                }
                ChannelList(raw.filter(::isChannelVisibleByQuality))
            } else if (flattenedCatalog.channels.isNotEmpty()) {
                flattenedCatalog.channels
            } else {
                ChannelList(focusedChannelGroup.channelList.filter(::isChannelVisibleByQuality))
            }
            val listIdentityKey: Any = if (isSyntheticGroup) focusedChannelGroup else "all_real_channels"
            val listBadge = if (isSyntheticGroup) {
                "${displayedChannels.size}"
            } else if (displayedChannels.isNotEmpty()) {
                val logicalNo = (displayedChannels.size - focusedRealChannelIndex).coerceIn(1, displayedChannels.size)
                "$logicalNo/${displayedChannels.size}"
            } else {
                "0"
            }
            CeramicOverlayColumnPanel(
                title = focusedChannelGroup.name.substringBeforeLast("_").ifBlank { "频道列表" },
                badge = listBadge,
                width = 312.dp,
                modifier = Modifier.onSizeChanged { channelListWidth = it.width },
            ) {
                if (channelListReady) {
                    ClassicChannelItemList(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties {
                                onExit = {
                                    val direction = requestedFocusDirection
                                    if (epgListVisible && direction == FocusDirection.Left) {
                                        epgListVisible = false
                                    } else if (!epgListVisible && direction == FocusDirection.Right) {
                                        val epg = epgListProvider().match(focusedChannelState.value, Configs.epgSourceFollowIptv)
                                        if (epg != null && epg.programmeList.isNotEmpty()) {
                                            epgListVisible = true
                                        }
                                        cancelFocusChange()
                                    } else if (epgListVisible && direction == FocusDirection.Right && !epgAlways) {
                                        val epg = epgListProvider().match(focusedChannelState.value, Configs.epgSourceFollowIptv)
                                        if (epg != null && epg.programmeList.isNotEmpty()) {
                                            coroutineScope.launch {
                                                withFrameNanos { }
                                                epgListInitialFocusPending = true
                                            }
                                            cancelFocusChange()
                                        }
                                    }
                                }
                            },
                        channelGroupProvider = { focusedChannelGroup },
                        listIdentityKeyProvider = { listIdentityKey },
                        channelSourceProvider = { previewIptvSource },
                        channelListProvider = { displayedChannels },
                        epgListProvider = epgListProvider,
                        initialChannelProvider = { groupInitialChannel },
                        currentChannelProvider = currentChannelProvider,
                        onChannelSelected = { channel ->
                            if (previewIptvSource != currentIptvSourceProvider()) {
                                val preview = loadedPreview
                                if (preview == null || preview.request.source != previewIptvSource ||
                                    iptvSourceListProvider().none { it == previewIptvSource }
                                ) return@ClassicChannelItemList
                                loadedPreview = null
                                onIptvSourceChanged(previewIptvSource, preview)
                            }
                            val resolvedGroup = if (!isSyntheticGroup) {
                                flattenedCatalog.indexToGroup.getOrNull(focusedRealChannelIndex) ?: focusedChannelGroup
                            } else {
                                focusedChannelGroup
                            }
                            saveLastSelectedGroupName(resolvedGroup.name)
                            val changeSource = when {
                                resolvedGroup == ClassicPanelScreenFavoriteChannelGroup ->
                                    ChannelChangeSource.Favorite
                                resolvedGroup == ClassicPanelScreenHistoryChannelGroup ->
                                    ChannelChangeSource.History
                                showAllChannels && resolvedGroup == allChannelsGroup ->
                                    ChannelChangeSource.All
                                else -> ChannelChangeSource.Group
                            }
                            onChannelSelected(channel, changeSource, resolvedGroup.name)
                        },
                        onChannelFavoriteToggle = onChannelFavoriteToggle,
                        onChannelFocused = { channel -> focusedChannelState.value = channel },
                        onChannelFocusedIndex = { index, channel ->
                            if (!isSyntheticGroup) {
                                focusedRealChannelIndex = index
                                groupInitialChannel = channel
                                val ownerGroup = flattenedCatalog.indexToGroup.getOrNull(index)
                                if (ownerGroup != null && ownerGroup != focusedChannelGroup) {
                                    focusedChannelGroup = ownerGroup
                                }
                            }
                        },
                        groupHeaderAtIndexProvider = { index ->
                            if (isSyntheticGroup) null else flattenedCatalog.startIndexToGroupName[index]
                        },
                        channelNoProvider = { ch ->
                            flattenedCatalog.channelNoByName[ch.name]
                                ?: ch.no.takeIf { ch.index >= 0 && it.isNotBlank() && it != "00" }
                        },
                        jumpRequestProvider = { channelJumpRequest },
                        onJumpRequestConsumed = { channelJumpRequest = null },
                        showEpgProgrammeProgressProvider = showEpgProgrammeProgressProvider,
                        onUserAction = { screenAutoCloseState.active() },
                        inFavoriteModeProvider = { isSyntheticGroup },
                        shouldRequestInitialChannelFocusProvider = { channelListInitialFocusPending },
                        onInitialChannelFocusRequestConsumed = { channelListInitialFocusPending = false },
                    )
                } else {
                    Box(Modifier.fillMaxSize())
                }
            }
            }

            // Column 3: 节目单 Ceramic Panel (340dp, 按右键展开，同屏无位移、无全屏动画层)
            if (!regionSettingsOpen && !sourceListVisible && (epgListVisible || epgAlways)) {
                ClassicEpgColumnPanel(
                    focusedChannelProvider = { focusedChannelState.value },
                    epgListProvider = epgListProvider,
                    epgProgrammeReserveListProvider = epgProgrammeReserveListProvider,
                    supportPlaybackProvider = supportPlaybackProvider,
                    currentPlaybackEpgProgrammeProvider = currentPlaybackEpgProgrammeProvider,
                    onEpgProgrammePlayback = { ch, prog ->
                        saveLastSelectedGroupName(focusedChannelGroup.name)
                        onEpgProgrammePlayback(ch, prog)
                    },
                    onEpgProgrammeReserve = onEpgProgrammeReserve,
                    onEpgProgrammeLive = { ch ->
                        saveLastSelectedGroupName(focusedChannelGroup.name)
                        onEpgProgrammeLive(ch)
                    },
                    onFocusChanged = { epgListIsFocused = it },
                    onUserAction = { screenAutoCloseState.active() },
                    shouldRequestInitialFocusProvider = { epgListInitialFocusPending && !epgAlways },
                    onInitialFocusRequested = { epgListInitialFocusPending = false },
                )
            }
        }
        }
    }
    val epgSourceFollowIptv = Configs.epgSourceFollowIptv
    
    Visibility(
        { !epgAlways && !sourceListVisible && !epgListVisible && showChannelInfoFeature },
        animateLevel = 5,
    ) {
        Box(Modifier.fillMaxSize()) {
            // 底部渐变托住右下角的当前频道信息（高度 = 内容 + VerticalExtent），不画底板；
            // 只铺右半屏（BottomEnd，不叠 haze），不压到左侧选台列表、不和左侧渐变叠成一片
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(),
            ) {
                VideoOverlayScrim(
                    edge = VideoOverlayEdge.BottomEnd,
                    startScrimWidthPxProvider = { startScrimWidthPx },
                    modifier = Modifier.matchParentSize(),
                )

                LiveChannelsChannelInfo(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth(0.5f)
                        .padding(
                            top = VideoOverlayScrimDefaults.VerticalExtent,
                            start = SAFE_AREA_VERTICAL_PADDING.dp,
                            end = SAFE_AREA_VERTICAL_PADDING.dp,
                            bottom = SAFE_AREA_VERTICAL_PADDING.dp,
                        ),
                    channelProvider = currentChannelProvider,
                    channelLineIdxProvider = currentChannelLineIdxProvider,
                    recentEpgProgrammeProvider = {
                        epgListProvider().recentProgramme(currentChannelProvider(), epgSourceFollowIptv)
                    },
                    isInTimeShiftProvider = isInTimeShiftProvider,
                    currentPlaybackEpgProgrammeProvider = currentPlaybackEpgProgrammeProvider,
                    playerMetadataProvider = videoPlayerMetadataProvider,
                    realtimeBitrateProvider = videoPlayerRealtimeBitrateProvider,
                    dense = true,
                    showChannelLogo = false,
                )
            }
        }
    }
    Visibility({showPasswordDialog}, animateLevel = 5) {
        PasswordDialog(
            onConfirm = {
                pendingGroup?.let {
                    focusedChannelGroup = it
                    focusFirstAvailableChannel(it)
                    if (previewIptvSource == currentIptvSourceProvider()) {
                        onChannelFavoriteListVisibleChange(it == ClassicPanelScreenFavoriteChannelGroup)
                        onChannelHistoryListVisibleChange(it == ClassicPanelScreenHistoryChannelGroup)
                    }
                }
                showPasswordDialog = false
            },
            onDismiss = {
                showPasswordDialog = false
                pendingGroup = null
            },
            password = pendingGroup?.name?.substringAfterLast("_") ?: "",
        )
    }
}

/**
 * 各栏不画底色与外框，整块放在一片左边缘渐变上：渐变宽度 = 当前露出的内容右缘 + SideExtent
 * （展开节目单时内容整体左移，渐变跟着收放）。渐变在布局阶段量完内容后再定宽，偏移动画只触发重新布局。
 */
@Composable
private fun ClassicEpgColumnPanel(
    focusedChannelProvider: () -> Channel,
    epgListProvider: () -> EpgList,
    epgProgrammeReserveListProvider: () -> EpgProgrammeReserveList,
    supportPlaybackProvider: (Channel) -> Boolean,
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme?,
    onEpgProgrammePlayback: (Channel, EpgProgramme) -> Unit,
    onEpgProgrammeReserve: (Channel, EpgProgramme) -> Unit,
    onEpgProgrammeLive: (Channel) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onUserAction: () -> Unit,
    shouldRequestInitialFocusProvider: () -> Boolean,
    onInitialFocusRequested: () -> Unit,
) {
    val focusedChannel = focusedChannelProvider()
    val reservations = epgProgrammeReserveListProvider()
    val channelReservations = remember(reservations, focusedChannel.name) {
        EpgProgrammeReserveList(reservations.filter { it.channel == focusedChannel.name })
    }
    CeramicOverlayColumnPanel(
        title = focusedChannel.name.ifBlank { "节目单" },
        badge = "节目单",
        width = 340.dp,
    ) {
        ClassicEpgItemList(
            modifier = Modifier
                .fillMaxSize()
                .onFocusChanged { onFocusChanged(it.hasFocus) },
            epgProvider = { epgListProvider().match(focusedChannel, Configs.epgSourceFollowIptv) },
            epgProgrammeReserveListProvider = { channelReservations },
            supportPlaybackProvider = { supportPlaybackProvider(focusedChannel) },
            currentPlaybackEpgProgrammeProvider = currentPlaybackEpgProgrammeProvider,
            onEpgProgrammePlayback = { onEpgProgrammePlayback(focusedChannel, it) },
            onEpgProgrammeReserve = { onEpgProgrammeReserve(focusedChannel, it) },
            onEpgProgrammeLive = { onEpgProgrammeLive(focusedChannel) },
            onUserAction = onUserAction,
            shouldRequestInitialFocusProvider = shouldRequestInitialFocusProvider,
            onInitialFocusRequested = onInitialFocusRequested,
        )
    }
}

@Composable
private fun CircularCeramicSettingsButton(
    focusRequester: FocusRequester,
    isActive: Boolean,
    onFocused: () -> Unit,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveRight: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(32.dp)
            .then(
                if (isActive && !isFocused) {
                    Modifier.neuInset(corner = 16.dp)
                } else {
                    Modifier.neuRaised(corner = 16.dp, focusProgress = { if (isFocused) 1f else 0f }, circle = true)
                }
            )
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .handleKeyEvents(
                onSelect = onSelect,
                onUp = onMoveUp,
                onDown = onMoveDown,
                onRight = onMoveRight,
                onLeft = {},
            )
            .focusable(interactionSource = interactionSource),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Filled.Settings,
            contentDescription = "设置",
            tint = if (isFocused || isActive) NeuPalette.Accent else NeuPalette.SecondaryLabel,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun RegionSettingsColumnPanel(
    currentIptvSourceProvider: () -> IptvSource,
    shouldRequestFocus: Boolean,
    onFocusConsumed: () -> Unit,
    onExitLeft: () -> Unit,
    onRegionSelected: (Constants.BuiltInRegion) -> Unit,
) {
    val regions = Constants.BUILT_IN_REGIONS
    val currentUrl = currentIptvSourceProvider().url
    val firstRegionRequester = remember { FocusRequester() }
    val updateViewModel = updateVM
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        updateViewModel.checkIfStale(maxAgeMs = UpdateViewModel.SETTINGS_MAX_AGE_MS)
    }

    LaunchedEffect(shouldRequestFocus) {
        if (shouldRequestFocus) {
            withFrameNanos { }
            if (firstRegionRequester.tryRequestFocus()) {
                onFocusConsumed()
            } else {
                withFrameNanos { }
                firstRegionRequester.tryRequestFocus()
                onFocusConsumed()
            }
        }
    }

    CeramicOverlayColumnPanel(
        title = "设置",
        badge = "区域",
        width = 312.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "频道源区域",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = NeuPalette.SecondaryLabel,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
            )

            regions.forEachIndexed { idx, region ->
                val isSelected = currentUrl.equals(region.assetUrl, ignoreCase = true) ||
                    (regions.size == 1 && idx == 0)
                val interactionSource = remember { MutableInteractionSource() }
                var isFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .neuCeramicRow(
                            corner = 12.dp,
                            isFocused = { isFocused },
                            isActive = { isSelected },
                        )
                        .then(if (idx == 0) Modifier.focusRequester(firstRegionRequester) else Modifier)
                        .onFocusChanged { isFocused = it.isFocused }
                        .handleKeyEvents(
                            onSelect = { onRegionSelected(region) },
                            onLeft = onExitLeft,
                            onRight = {},
                        )
                        .focusable(interactionSource = interactionSource)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(20.dp)
                            .graphicsLayer { alpha = if (isFocused || isSelected) 1f else 0f }
                            .clip(RoundedCornerShape(2.dp))
                            .background(NeuPalette.Accent)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = region.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (isSelected) NeuPalette.Accent else NeuPalette.Label,
                            maxLines = 1,
                        )
                        Text(
                            text = region.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = if (isFocused) NeuPalette.Label.copy(alpha = 0.72f) else NeuPalette.SecondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = "频道过滤",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = NeuPalette.SecondaryLabel,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp),
            )

            RegionFilterToggleRow(
                label = "低质量频道",
                dotColor = androidx.compose.ui.graphics.Color(0xFFA94442),
                checked = Configs.uiShowPoorQualityChannels,
                onSelectValue = { Configs.uiShowPoorQualityChannels = it },
                onExitLeft = onExitLeft,
            )

            RegionFilterToggleRow(
                label = "未扫描频道",
                dotColor = androidx.compose.ui.graphics.Color(0xFFB8C0CC),
                checked = Configs.uiShowUnprobedChannels,
                onSelectValue = { Configs.uiShowUnprobedChannels = it },
                onExitLeft = onExitLeft,
            )

            Text(
                text = "无操作自动息屏",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                color = NeuPalette.SecondaryLabel,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp),
            )

            IdleSleepTimeoutRow(
                selectedMinutes = Configs.playbackIdleSleepMinutes,
                onSelectMinutes = { Configs.playbackIdleSleepMinutes = it },
                onExitLeft = onExitLeft,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "应用更新",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = NeuPalette.SecondaryLabel,
                )
                Text(
                    text = "当前 v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = NeuPalette.TertiaryLabel,
                )
            }

            SettingsUpdateRow(
                updateViewModel = updateViewModel,
                onExitLeft = onExitLeft,
                onClick = {
                    if (updateViewModel.isUpdateAvailable) {
                        updateViewModel.startDownloadAndUpdate()
                    } else {
                        updateViewModel.checkIfStale(force = true)
                    }
                },
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "每个区域使用对应网络实测构建的专属 M3U 频道源，新增区域后可在此直接切换。",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                ),
                color = NeuPalette.TertiaryLabel,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun SettingsUpdateRow(
    updateViewModel: UpdateViewModel,
    onExitLeft: () -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val hasUpdate = updateViewModel.isUpdateAvailable
    val isChecking = updateViewModel.isChecking
    val isUpdating = updateViewModel.isUpdating
    val failed = updateViewModel.lastCheckFailed
    val latestVer = updateViewModel.latestRelease.version

    val title = when {
        isUpdating -> "正在下载更新..."
        hasUpdate -> "发现新版本 v$latestVer"
        isChecking -> "正在检查更新..."
        else -> "检查更新"
    }
    val subtitle = when {
        hasUpdate -> "点击立即下载并安装"
        failed -> "检查失败，点击重试"
        else -> "每 3 小时自动检查 · 仅手动安装"
    }
    val badgeText = when {
        isUpdating -> "下载中"
        hasUpdate -> "立即升级"
        isChecking -> "检查中"
        failed -> "重试"
        else -> "已是最新"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .neuCeramicRow(
                corner = 12.dp,
                isFocused = { isFocused },
                isActive = { hasUpdate },
            )
            .onFocusChanged { isFocused = it.isFocused }
            .handleKeyEvents(
                onSelect = onClick,
                onLeft = onExitLeft,
                onRight = {},
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .graphicsLayer { alpha = if (isFocused || hasUpdate) 1f else 0f }
                .clip(RoundedCornerShape(2.dp))
                .background(NeuPalette.Accent),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isFocused || hasUpdate) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (hasUpdate) NeuPalette.Accent else NeuPalette.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = if (isFocused) NeuPalette.Label.copy(alpha = 0.72f) else NeuPalette.SecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (hasUpdate || isFocused) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (hasUpdate || isFocused) NeuPalette.Accent else NeuPalette.SecondaryLabel,
            maxLines = 1,
        )
    }
}

@Composable
private fun RegionFilterToggleRow(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color,
    checked: Boolean,
    onSelectValue: (Boolean) -> Unit,
    onExitLeft: () -> Unit,
) {
    val showRequester = remember { FocusRequester() }
    val hideRequester = remember { FocusRequester() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = NeuPalette.Label,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        FilterOptionChip(
            text = "显示",
            active = checked,
            focusRequester = showRequester,
            onSelect = { onSelectValue(true) },
            onLeft = onExitLeft,
            onRight = { hideRequester.tryRequestFocus() },
        )
        FilterOptionChip(
            text = "隐藏",
            active = !checked,
            focusRequester = hideRequester,
            onSelect = { onSelectValue(false) },
            onLeft = { showRequester.tryRequestFocus() },
            onRight = {},
        )
    }
}

@Composable
private fun FilterOptionChip(
    text: String,
    active: Boolean,
    focusRequester: FocusRequester,
    onSelect: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val fg = if (isFocused || active) NeuPalette.Accent else NeuPalette.SecondaryLabel
    Box(
        modifier = Modifier
            .neuCeramicRow(
                corner = 18.dp,
                isFocused = { isFocused },
                isActive = { active },
            )
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused }
            .handleKeyEvents(
                onSelect = onSelect,
                onLeft = onLeft,
                onRight = onRight,
            )
            .focusable(interactionSource = interactionSource)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (isFocused || active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun IdleSleepTimeoutRow(
    selectedMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onExitLeft: () -> Unit,
) {
    val options = listOf(2 to "2分钟", 360 to "6小时", 720 to "12小时", 0 to "关闭")
    val requesters = remember { List(options.size) { FocusRequester() } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { idx, (minutes, label) ->
            FilterOptionChip(
                text = label,
                active = selectedMinutes == minutes,
                focusRequester = requesters[idx],
                onSelect = { onSelectMinutes(minutes) },
                onLeft = {
                    if (idx == 0) onExitLeft() else requesters[idx - 1].tryRequestFocus()
                },
                onRight = {
                    if (idx + 1 < requesters.size) requesters[idx + 1].tryRequestFocus()
                },
            )
        }
    }
}

@Composable
private fun CeramicOverlayColumnPanel(
    title: String,
    width: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    badge: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .neuPanel(26.dp)
            .padding(horizontal = 12.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(start = 8.dp, end = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                ),
                color = NeuPalette.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (headerAction != null) {
                headerAction()
            } else if (!badge.isNullOrBlank()) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = NeuPalette.SecondaryLabel,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun ClassicChannelScreenWrapper(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    offsetXProvider: () -> Int = { 0 },
    onClose: () -> Unit = {},
    onScrimWidthChanged: (Int) -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.28f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClose() }) },
    ) {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures(onTap = { }) }
                .padding(ClassicPanelOuterPadding),
        ) {
            content()
        }
    }
}

private val ClassicPanelOuterPadding = 24.dp

@Composable
private fun ClassicPanelScreenShowEpgTip(
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { 
                    scope.launch {
                        view.performHapticFeedback(HapticFeedbackConstantsCompat.KEYBOARD_TAP)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                    onTap() 
                })
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 竖排单字提示改成一个箭头，没有底条
        Icon(
            painter = painterResource(Filled.ChevronRightRes),
            contentDescription = stringResource(R.string.ui_channel_view_schedule),
            modifier = Modifier.size(20.dp),
            tint = LocalDynamicCinemaTokens.current.videoOverlay.contentVariant,
        )
    }
}

@Composable
private fun ClassicPanelScreenShowSourceTip(
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { 
                    scope.launch {
                        view.performHapticFeedback(HapticFeedbackConstantsCompat.KEYBOARD_TAP)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                    onTap() 
                })
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(Filled.ChevronLeftRes),
            contentDescription = stringResource(R.string.ui_channel_view_subscription_left),
            modifier = Modifier.size(20.dp),
            tint = LocalDynamicCinemaTokens.current.videoOverlay.contentVariant,
        )
    }
}

@Preview(device = "id:automotive_1408p_landscape_with_play")
@Composable
private fun ClassicChannelScreenPreview() {
    MyTvTheme {
        PreviewWithLayoutGrids {
            ClassicChannelScreen(
                channelGroupListProvider = { ChannelGroupList.EXAMPLE },
                currentChannelProvider = { ChannelGroupList.EXAMPLE.first().channelList.first() },
                currentChannelLineIdxProvider = { 0 },
                epgListProvider = { EpgList.example(ChannelGroupList.EXAMPLE.channelList) },
                showEpgProgrammeProgressProvider = { true },
                iptvSourceListProvider = { IptvSourceList.EXAMPLE },
                currentIptvSourceProvider = { IptvSourceList.EXAMPLE.first() },
            )
        }
    }
}
