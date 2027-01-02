package com.github.mytv.android.ui.screensold.classicchannel.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuCeramicRow
import com.github.mytv.android.ui.neu.smoothBackground
import androidx.compose.runtime.withFrameNanos
import com.github.mytv.android.ui.utils.Configs
import com.github.mytv.android.ui.material.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.mytv.android.ui.material.DenseListItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.github.mytv.core.data.entities.channel.Channel
import com.github.mytv.core.data.entities.channel.ChannelGroup
import com.github.mytv.core.data.entities.channel.ChannelList
import com.github.mytv.core.data.entities.epg.EpgList
import com.github.mytv.core.data.entities.epg.EpgList.Companion.recentProgramme
import com.github.mytv.core.data.entities.epg.EpgProgramme.Companion.progress
import com.github.mytv.core.data.entities.epg.EpgProgrammeRecent
import com.github.mytv.core.data.entities.iptvsource.IptvSource
import com.github.mytv.android.ui.material.ProgressBar
import com.github.mytv.android.ui.material.rememberDebounceState
import com.github.mytv.android.ui.material.scrollFadingEdges
import com.github.mytv.android.ui.screen.channels.components.ChannelsChannelItemLogo
import com.github.mytv.android.ui.screen.channels.components.rememberEpgProgrammeRecent
import com.github.mytv.android.ui.screen.components.PlayingIndicator
import com.github.mytv.android.ui.theme.LocalDynamicCinemaTokens
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.android.ui.utils.handleKeyEvents
import com.github.mytv.android.ui.utils.ifElse
import com.github.mytv.android.ui.utils.saveFocusRestorer
import com.github.mytv.android.ui.utils.tryRequestFocus
import kotlin.math.max

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ClassicChannelItemList(
    modifier: Modifier = Modifier,
    shape: Shape = LocalDynamicCinemaTokens.current.shapes.pill,
    channelGroupProvider: () -> ChannelGroup = { ChannelGroup() },
    listIdentityKeyProvider: (() -> Any)? = null,
    channelSourceProvider: () -> IptvSource? = { null },
    channelListProvider: () -> ChannelList = { ChannelList() },
    initialChannelProvider: () -> Channel = { Channel() },
    currentChannelProvider: () -> Channel = { Channel() },
    onChannelSelected: (Channel) -> Unit = {},
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    onChannelFocused: (Channel) -> Unit = { },
    onChannelFocusedIndex: ((Int, Channel) -> Unit)? = null,
    groupHeaderAtIndexProvider: ((Int) -> String?)? = null,
    channelNoProvider: ((Channel) -> String?)? = null,
    jumpRequestProvider: () -> Triple<Int, Int, Boolean>? = { null },
    onJumpRequestConsumed: () -> Unit = {},
    epgListProvider: () -> EpgList = { EpgList() },
    showEpgProgrammeProgressProvider: () -> Boolean = { false },
    inFavoriteModeProvider: () -> Boolean = { false },
    shouldRequestInitialChannelFocusProvider: () -> Boolean = { true },
    onInitialChannelFocusRequestConsumed: () -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val channelGroup = channelGroupProvider()
    val listIdentityKey = listIdentityKeyProvider?.invoke() ?: channelGroup
    val channelSource = channelSourceProvider()
    val channelList = channelListProvider()
    val initialChannel = initialChannelProvider()
    val firstIndexByName = remember(channelList) {
        buildMap {
            channelList.forEachIndexed { index, channel ->
                if (channel.name !in this) put(channel.name, index)
            }
        }
    }
    val resolvedInitialChannelIndex = firstIndexByName[initialChannel.name] ?: 0
    // 列表 DSL 只捕获这个 State、不捕获随防抖回传变化的索引值：回传时可见行不必全部重新执行，
    // 只有 initialFocused 翻转的两行重组。
    val initialChannelIndexState = rememberUpdatedState(resolvedInitialChannelIndex)
    val epgSourceFollowIptv = Configs.epgSourceFollowIptv
    val itemFocusRequesterList =
        remember(channelList) { List(channelList.size) { FocusRequester() } }

    val density = LocalDensity.current
    val estimatedRowHeightPx = remember(density) { with(density) { 54.dp.roundToPx() } }
    val verticalPaddingPx = remember(density) { with(density) { 12.dp.roundToPx() } }

    BoxWithConstraints(modifier = modifier.fillMaxHeight().fillMaxWidth()) {
        val initialCenterOffset = -((constraints.maxHeight - verticalPaddingPx - estimatedRowHeightPx) / 2).coerceAtLeast(0)
        val listState = rememberClassicChannelListState(
            channelSource, listIdentityKey, channelList, resolvedInitialChannelIndex, initialCenterOffset,
        )
        // 焦点是实时选择，不是滚动状态的生命周期 key；目录切换才重新初始化。
        var focusedChannelIndex by remember(listState) { mutableIntStateOf(resolvedInitialChannelIndex) }
        val onChannelFocusedDebounce = rememberDebounceState(wait = 100L) {
            channelList.getOrNull(focusedChannelIndex)?.let(onChannelFocused)
        }
        val currentOnUserAction by rememberUpdatedState(onUserAction)

        suspend fun scrollCenteredTo(targetIndex: Int) {
            if (targetIndex !in channelList.indices) return
            val viewportH = listState.layoutInfo.viewportSize.height
            val itemH = estimatedRowHeightPx
            if (viewportH > 0) {
                val centerOffset = -((viewportH - itemH) / 2).coerceAtLeast(0)
                listState.scrollToItem(targetIndex, centerOffset)
            } else {
                listState.scrollToItem(max(0, targetIndex - 4))
                withFrameNanos { }
                val measuredViewportH = listState.layoutInfo.viewportSize.height
                if (measuredViewportH > 0) {
                    val centerOffset = -((measuredViewportH - itemH) / 2).coerceAtLeast(0)
                    listState.scrollToItem(targetIndex, centerOffset)
                }
            }
        }

        val shouldRequestInitialFocus = shouldRequestInitialChannelFocusProvider()
        if (shouldRequestInitialFocus && resolvedInitialChannelIndex in channelList.indices) {
            LaunchedEffect(listState, resolvedInitialChannelIndex, shouldRequestInitialFocus) {
                val req = itemFocusRequesterList.getOrNull(resolvedInitialChannelIndex) ?: return@LaunchedEffect
                repeat(6) {
                    if (req.tryRequestFocus()) {
                        onInitialChannelFocusRequestConsumed()
                        return@LaunchedEffect
                    }
                    withFrameNanos { }
                }
            }
        }

    // 左侧分组点击/切换跳转请求：(targetIndex, seq, requestFocus)
    val jumpRequest = jumpRequestProvider()
    LaunchedEffect(jumpRequest, listState, channelList) {
        if (jumpRequest != null && channelList.isNotEmpty()) {
            val (rawIdx, _, shouldFocus) = jumpRequest
            val targetIdx = rawIdx.coerceIn(0, channelList.lastIndex)
            focusedChannelIndex = targetIdx
            scrollCenteredTo(targetIdx)
            if (shouldFocus) {
                withFrameNanos { }
                val req = itemFocusRequesterList.getOrNull(targetIdx)
                if (req?.tryRequestFocus() != true) {
                    withFrameNanos { }
                    req?.tryRequestFocus()
                }
            }
            onJumpRequestConsumed()
        }
    }
    LaunchedEffect(listState, onChannelFocusedDebounce) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { _ ->
                currentOnUserAction()
                onChannelFocusedDebounce.send()
            }
    }

    val coroutineScope = rememberCoroutineScope()
    val firstFocusRequester = remember(itemFocusRequesterList) { itemFocusRequesterList.firstOrNull() ?: FocusRequester.Default }
    val lastFocusRequester = remember(itemFocusRequesterList) { itemFocusRequesterList.lastOrNull() ?: FocusRequester.Default }
    val baseFlingBehavior = ScrollableDefaults.flingBehavior()
    val flingBehavior = remember {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                return if (initialVelocity.isFinite()) {
                    baseFlingBehavior.run { 
                        this@performFling.performFling(initialVelocity * 0.5f) 
                    }
                } else {
                    0f
                }
            }
        }
    }
    fun scrollToFirst() {
        if (channelList.isEmpty()) return
        coroutineScope.launch {
            listState.scrollToItem(0)
            withFrameNanos { }
            firstFocusRequester.tryRequestFocus()
        }
    }
    fun scrollToLast() {
        if (channelList.isEmpty()) return
        coroutineScope.launch {
            listState.scrollToItem(channelList.lastIndex)
            withFrameNanos { }
            lastFocusRequester.tryRequestFocus()
        }
    }

    val centerBringIntoViewSpec = remember { ClassicChannelCenterBringIntoViewSpec() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .ifElse(
                Configs.uiFocusOptimize,
                Modifier.saveFocusRestorer {
                    val restoreIdx = focusedChannelIndex.takeIf { it in channelList.indices }
                        ?: resolvedInitialChannelIndex
                    itemFocusRequesterList.getOrElse(restoreIdx) { FocusRequester.Default }
                },
            ),
        state = listState,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(ClassicChannelListSpacing),
        bringIntoViewSpec = centerBringIntoViewSpec,
    ) { _ ->
        itemsIndexed(
            items = channelList,
            key = { index, channel -> "${index}_${channel.hash}" },
            contentType = { _, _ -> "channel" },
        ) { index, channel ->
            val initialFocused by remember(index) {
                derivedStateOf { index == initialChannelIndexState.value }
            }
            val recentEpgProgrammeProvider by rememberUpdatedState(
                newValue = { epgListProvider().recentProgramme(channel, epgSourceFollowIptv) }
            )
            val groupHeader = groupHeaderAtIndexProvider?.invoke(index)

            Column(modifier = Modifier.fillMaxWidth()) {
                ClassicChannelItem(
                    modifier = Modifier
                        .ifElse(
                            index == 0,
                            Modifier
                                .handleKeyEvents(onUp = { scrollToLast() })
                        )
                        .ifElse(
                            index == channelList.lastIndex,
                            Modifier
                                .handleKeyEvents(onDown = { scrollToFirst() })
                        ),
                    shape = shape,
                    channelProvider = { channel },
                    onChannelSelected = { onChannelSelected(channel) },
                    onChannelFavoriteToggle = {
                        if (inFavoriteModeProvider()) {
                            if (channelList.size == 1) {
                                focusManager.moveFocus(FocusDirection.Left)
                            } else if (channelList.first().equals(channel)) {
                                focusManager.moveFocus(FocusDirection.Down)
                            } else if (channelList.last().equals(channel)) {
                                focusManager.moveFocus(FocusDirection.Up)
                            } else {
                                focusManager.moveFocus(FocusDirection.Down)
                            }
                        }
                        onChannelFavoriteToggle(channel)
                    },
                    onChannelFocused = {
                        focusedChannelIndex = index
                        onChannelFocusedIndex?.invoke(index, channel)
                        onChannelFocusedDebounce.send()
                    },
                    recentEpgProgrammeProvider = recentEpgProgrammeProvider,
                    showEpgProgrammeProgressProvider = showEpgProgrammeProgressProvider,
                    focusRequesterProvider = { itemFocusRequesterList[index] },
                    initialFocusedProvider = { initialFocused },
                    shouldRequestInitialFocusProvider = {
                        shouldRequestInitialChannelFocusProvider()
                    },
                    onInitialFocusRequested = onInitialChannelFocusRequestConsumed,
                    isSelectedProvider = { channel.name == currentChannelProvider().name },
                    channelNoOverride = channelNoProvider?.invoke(channel),
                )

                // 自下而上递增列表的分组起点标示：放在该分组首个（编号最小）频道下方，
                // 与下方上一分组末尾频道隔开 14dp 空白区，不参与焦点切换。
                if (!groupHeader.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = 5.dp,
                                bottom = if (index < channelList.lastIndex) 14.dp else 4.dp,
                                start = 12.dp,
                                end = 12.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "▲ $groupHeader",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = NeuPalette.SecondaryLabel,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(NeuPalette.Hairline.copy(alpha = 0.7f)),
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
internal fun rememberClassicChannelListState(
    source: IptvSource?,
    listIdentityKey: Any,
    channels: ChannelList,
    initialChannelIndex: Int,
    initialScrollOffset: Int = 0,
): LazyListState = remember(source, listIdentityKey, channels) {
    // 初始直接落在视口居中位置，首帧即精确居中，避免打开窗口后向上跳动。
    LazyListState(
        firstVisibleItemIndex = initialChannelIndex.coerceAtLeast(0),
        firstVisibleItemScrollOffset = initialScrollOffset,
    )
}

private val ClassicChannelListSpacing = 3.dp

/**
 * 频道列的居中焦点滚动：把当前聚焦行保持在窗口垂直中央附近；
 * 只有滚到列表最顶部或最底部几项时才自然贴边，避免用户找不到当前选中位置。
 */
@OptIn(ExperimentalFoundationApi::class)
private class ClassicChannelCenterBringIntoViewSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        if (containerSize <= 0f) return 0f
        val centerAnchor = ((containerSize - size) / 2f).coerceAtLeast(0f)
        return offset - centerAnchor
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClassicChannelItem(
    modifier: Modifier = Modifier,
    shape: Shape = LocalDynamicCinemaTokens.current.shapes.pill,
    channelProvider: () -> Channel = { Channel() },
    onChannelSelected: () -> Unit = {},
    onChannelFavoriteToggle: () -> Unit = {},
    onChannelFocused: () -> Unit = {},
    recentEpgProgrammeProvider: () -> EpgProgrammeRecent? = { null },
    showEpgProgrammeProgressProvider: () -> Boolean = { false },
    focusRequesterProvider: () -> FocusRequester = { FocusRequester() },
    initialFocusedProvider: () -> Boolean = { false },
    shouldRequestInitialFocusProvider: () -> Boolean = { true },
    onInitialFocusRequested: () -> Unit = {},
    isSelectedProvider: () -> Boolean = { false },
    channelNoOverride: String? = null,
) {
    val channel = channelProvider()
    val isSelected = isSelectedProvider()
    val showEpgProgrammeProgress = showEpgProgrammeProgressProvider()
    val focusRequester = focusRequesterProvider()
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val recentEpgProgramme = rememberEpgProgrammeRecent(
        provider = recentEpgProgrammeProvider,
        enabled = true,
    )
    val nowProgramme = recentEpgProgramme?.now
    val focusT = if (isFocused) 1f else 0f

    val initialFocused = initialFocusedProvider()
    val shouldRequestInitialFocus = shouldRequestInitialFocusProvider()
    LaunchedEffect(initialFocused, shouldRequestInitialFocus) {
        if (initialFocused && shouldRequestInitialFocus) {
            if (focusRequester.tryRequestFocus()) {
                onInitialFocusRequested()
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .neuCeramicRow(
                corner = 12.dp,
                isFocused = { isFocused },
                isActive = { isSelected },
            )
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onChannelFocused()
            }
            .handleKeyEvents(
                onSelect = onChannelSelected,
                onLongSelect = onChannelFavoriteToggle,
            )
            .focusable(interactionSource = interactionSource)
            .padding(start = 8.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 3dp Coral indicator bar (shown on both focused & active/playing rows)
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .graphicsLayer { alpha = if (isFocused || isSelected) 1f else 0f }
                .clip(RoundedCornerShape(2.dp))
                .background(NeuPalette.Accent)
        )

        // Tabular channel number (支持在「最近观看」等合成列表中通过 catalog 补齐真实频道号)
        val displayChannelNo = channelNoOverride
            ?: channel.no.takeIf { channel.index >= 0 && it.isNotBlank() && it != "00" }
        if (Configs.uiClassicShowChannelNo) {
            if (!displayChannelNo.isNullOrBlank()) {
                Text(
                    text = displayChannelNo,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isSelected) NeuPalette.Accent else NeuPalette.TertiaryLabel,
                    maxLines = 1,
                    modifier = Modifier.width(22.dp),
                )
            } else {
                Spacer(modifier = Modifier.width(22.dp))
            }
        }

        // Crisp dark-slate rounded badge so both white & colorful TV logos read clearly on porcelain
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 28.dp)
                .smoothBackground(NeuPalette.LogoPlate, 7.dp)
                .padding(horizontal = 5.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChannelsChannelItemLogo(
                modifier = Modifier.fillMaxSize(),
                channelProvider = { channel },
            ) {
                Text(
                    text = channel.name.take(2),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = NeuPalette.HudLabel,
                    maxLines = 1,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = channel.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (isSelected) NeuPalette.Accent else NeuPalette.Label,
            )
            if (nowProgramme != null && nowProgramme.title.isNotBlank()) {
                Text(
                    text = nowProgramme.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = if (isFocused) NeuPalette.Label.copy(alpha = 0.72f) else NeuPalette.SecondaryLabel,
                )
                if (showEpgProgrammeProgress) {
                    EpgProgressLine(
                        progress = nowProgramme.progress(),
                        color = NeuPalette.Accent,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .width(110.dp)
                            .height(2.dp),
                    )
                }
            }
        }

        if (isSelected) {
            PlayingIndicator(color = NeuPalette.Accent)
        }

        ChannelQualityDot(lineList = channel.lineList)
    }
}

/**
 * 面板行内的节目进度细线：视觉与 [ProgressBar]（透明轨道、无端点）逐像素一致，
 * 但只有一个渲染节点、一条已播矩形绘制——面板里每行都挂一条，M3 指示器的
 * 轨道绘制/语义节点/指示器开销按行数放大，不值得。
 */
@Composable
internal fun ChannelQualityDot(
    lineList: List<com.github.mytv.core.data.entities.channel.ChannelLine>,
    modifier: Modifier = Modifier,
) {
    val qualityTier = remember(lineList) {
        if (com.github.mytv.core.data.stores.AppStores.initialized) {
            com.github.mytv.core.data.stores.AppStores.perfStats.getChannelQualityTier(lineList)
        } else {
            com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.UNPROBED
        }
    }
    val dotColor = when (qualityTier) {
        com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.GOOD -> Color(0xFF4CAF6A)
        com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.POOR -> Color(0xFFA94442)
        com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.FAIR -> Color(0xFFE5D5A6)
        com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.UNPROBED -> Color(0xFFB8C0CC)
    }
    val dotModifier = if (qualityTier == com.github.mytv.core.data.perf.PerfStatsRepository.ChannelQualityTier.FAIR) {
        modifier.size(6.5.dp).clip(CircleShape).background(dotColor).border(0.5.dp, Color(0xFFD0BC86), CircleShape)
    } else {
        modifier.size(6.5.dp).clip(CircleShape).background(dotColor)
    }
    Box(modifier = dotModifier)
}

@Composable
private fun EpgProgressLine(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.drawBehind {
            if (clamped > 0f) {
                drawRect(color = color, size = Size(size.width * clamped, size.height))
            }
        },
    )
}

@Preview(device = "id:automotive_1408p_landscape_with_play")
@Composable
private fun ClassicChannelItemListPreview() {
    MyTvTheme {
        Row {
            ClassicChannelItemList(
                channelListProvider = { ChannelList.EXAMPLE },
                initialChannelProvider = { ChannelList.EXAMPLE.first() },
                epgListProvider = { EpgList.example(ChannelList.EXAMPLE) },
                showEpgProgrammeProgressProvider = { true },
            )
        }
    }
}

@Preview(device = "id:automotive_1408p_landscape_with_play")
@Composable
private fun ClassicChannelItemListWithChannelLogoPreview() {
    MyTvTheme {
        Row {
            ClassicChannelItemList(
                channelListProvider = { ChannelList.EXAMPLE },
                initialChannelProvider = { ChannelList.EXAMPLE.first() },
                epgListProvider = { EpgList.example(ChannelList.EXAMPLE) },
                showEpgProgrammeProgressProvider = { true },
            )
        }
    }
}
