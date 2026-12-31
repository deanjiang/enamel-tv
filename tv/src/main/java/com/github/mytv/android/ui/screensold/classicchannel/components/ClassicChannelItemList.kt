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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuFocusPill
import com.github.mytv.android.ui.neu.smoothBackground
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
    channelSourceProvider: () -> IptvSource? = { null },
    channelListProvider: () -> ChannelList = { ChannelList() },
    initialChannelProvider: () -> Channel = { Channel() },
    currentChannelProvider: () -> Channel = { Channel() },
    onChannelSelected: (Channel) -> Unit = {},
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    onChannelFocused: (Channel) -> Unit = { },
    epgListProvider: () -> EpgList = { EpgList() },
    showEpgProgrammeProgressProvider: () -> Boolean = { false },
    inFavoriteModeProvider: () -> Boolean = { false },
    shouldRequestInitialChannelFocusProvider: () -> Boolean = { true },
    onInitialChannelFocusRequestConsumed: () -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val channelGroup = channelGroupProvider()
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

    val listState = rememberClassicChannelListState(
        channelSource, channelGroup, channelList, resolvedInitialChannelIndex,
    )
    // 焦点是实时选择，不是滚动状态的生命周期 key；目录切换才重新初始化。
    var focusedChannelIndex by remember(listState) { mutableIntStateOf(resolvedInitialChannelIndex) }
    val onChannelFocusedDebounce = rememberDebounceState(wait = 100L) {
        channelList.getOrNull(focusedChannelIndex)?.let(onChannelFocused)
    }
    val currentOnUserAction by rememberUpdatedState(onUserAction)
    val shouldRequestInitialFocus = shouldRequestInitialChannelFocusProvider()
    if (shouldRequestInitialFocus && resolvedInitialChannelIndex in channelList.indices) {
        LaunchedEffect(listState, resolvedInitialChannelIndex) {
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == resolvedInitialChannelIndex }) {
                // 只处理显式初焦点请求；挂载目标行后仍由原有行级 effect 交接焦点。
                listState.scrollToItem(max(0, resolvedInitialChannelIndex - 2))
            }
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
        coroutineScope.launch {
            listState.scrollToItem(0)
            firstFocusRequester.tryRequestFocus()
        }
    }
    fun scrollToLast() {
        coroutineScope.launch {
            listState.scrollToItem(channelList.lastIndex)
            lastFocusRequester.tryRequestFocus()
        }
    }

    val density = LocalDensity.current
    val anchorBringIntoViewSpec = remember(density) {
        // 与 LazyColumn 内部一致按整像素取内边距和行距，落点与 LazyListState(index - 2) 逐像素对齐
        with(density) {
            ClassicChannelAnchorBringIntoViewSpec(
                topPaddingPx = ClassicChannelListVerticalPadding.roundToPx().toFloat(),
                spacingPx = ClassicChannelListSpacing.roundToPx().toFloat(),
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .ifElse(
                Configs.uiFocusOptimize,
                Modifier.saveFocusRestorer {
                    itemFocusRequesterList.getOrElse(resolvedInitialChannelIndex) { FocusRequester.Default }
                },
            ),
        state = listState,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(ClassicChannelListSpacing),
        bringIntoViewSpec = anchorBringIntoViewSpec,
    ) { _ ->
        itemsIndexed(
            items = channelList,
            key = { _, channel -> channel.hash },
            contentType = { _, _ -> "channel" },
        ) { index, channel ->
            val initialFocused by remember(index) {
                derivedStateOf { index == initialChannelIndexState.value }
            }
            val recentEpgProgrammeProvider by rememberUpdatedState(
                newValue = { epgListProvider().recentProgramme(channel, epgSourceFollowIptv) }
            )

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
            )
        }
    }
}

@Composable
internal fun rememberClassicChannelListState(
    source: IptvSource?,
    group: ChannelGroup,
    channels: ChannelList,
    initialChannelIndex: Int,
): LazyListState = remember(source, group, channels) {
    // 不把实时焦点作为生命周期 key，也不对频道集合计算全量 hash。进入目录时初始项落在第 3 行；
    // 之后的移焦定位交给 ClassicChannelAnchorBringIntoViewSpec，按键当帧平滑滚到同一位置。
    LazyListState(firstVisibleItemIndex = max(0, initialChannelIndex - ClassicChannelAnchorRows))
}

private val ClassicChannelListVerticalPadding = 2.dp
private val ClassicChannelListSpacing = 3.dp

/** 聚焦行上方保留的行数：焦点固定在第 3 行 */
private const val ClassicChannelAnchorRows = 2

/**
 * 频道列的焦点滚动：把聚焦行固定在第 3 行（上方留两行），与进入目录时 [rememberClassicChannelListState] 的落点一致。
 * 由聚焦行的 bringIntoView 驱动，单按、长按都在按键当帧平滑滚到位，不再等防抖回传后瞬间跳行。
 * 行高按聚焦行自身估算；列表首尾滚不动时动画自行结束；容器放不下三行时退回让聚焦行完整可见。
 */
@OptIn(ExperimentalFoundationApi::class)
private class ClassicChannelAnchorBringIntoViewSpec(
    private val topPaddingPx: Float,
    private val spacingPx: Float,
) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val anchor = topPaddingPx + ClassicChannelAnchorRows * (size + spacingPx)
        return offset - anchor.coerceIn(0f, max(0f, containerSize - size))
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
            focusRequester.tryRequestFocus()
            onInitialFocusRequested()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .neuFocusPill(12.dp) { focusT }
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
        // 3dp Coral focus bar (matches Aerial TV & SmartTube)
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .graphicsLayer { alpha = focusT }
                .clip(RoundedCornerShape(2.dp))
                .background(NeuPalette.Accent)
        )

        // Tabular channel number (skip synthetic "00" for history/favorite rows)
        if (Configs.uiClassicShowChannelNo && channel.index >= 0 && channel.no.isNotBlank() && channel.no != "00") {
            Text(
                text = channel.no,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (isSelected) NeuPalette.Accent else NeuPalette.TertiaryLabel,
                maxLines = 1,
                modifier = Modifier.width(22.dp),
            )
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
                color = if (isSelected && !isFocused) NeuPalette.Accent else NeuPalette.Label,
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
    }
}

/**
 * 面板行内的节目进度细线：视觉与 [ProgressBar]（透明轨道、无端点）逐像素一致，
 * 但只有一个渲染节点、一条已播矩形绘制——面板里每行都挂一条，M3 指示器的
 * 轨道绘制/语义节点/指示器开销按行数放大，不值得。
 */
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
