package com.github.mytv.android.ui.screensold.classicchannel.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuCeramicRow
import com.github.mytv.android.ui.material.LazyColumn
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.github.mytv.android.ui.material.DenseListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import com.github.mytv.android.R
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import com.github.mytv.core.data.entities.channel.ChannelGroup
import com.github.mytv.core.data.entities.channel.ChannelGroupList
import com.github.mytv.core.data.entities.iptvsource.IptvSource
import com.github.mytv.android.ui.material.ProgressIndicator
import com.github.mytv.android.ui.material.rememberDebounceState
import com.github.mytv.android.ui.material.scrollFadingEdges
import com.github.mytv.android.ui.theme.LocalDynamicCinemaTokens
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.core.designsystem.Icon.Filled
import com.github.mytv.android.ui.utils.Configs
import com.github.mytv.android.ui.utils.focusOnLaunchedSaveable
import com.github.mytv.android.ui.utils.handleKeyEvents
import com.github.mytv.android.ui.utils.ifElse
import com.github.mytv.android.ui.utils.saveFocusRestorer
import com.github.mytv.android.ui.utils.tryRequestFocus
import kotlin.math.max

private val ENCRYPTED_GROUP_REGEX = Regex(".*_\\d+$")

@Composable
fun ClassicChannelGroupItemList(
    modifier: Modifier = Modifier,
    channelSourceProvider: () -> IptvSource = { IptvSource() },
    channelGroupListProvider: () -> ChannelGroupList = { ChannelGroupList() },
    initialChannelGroupProvider: () -> ChannelGroup = { ChannelGroup() },
    activeChannelGroupProvider: () -> ChannelGroup = initialChannelGroupProvider,
    isGroupSelectionActiveProvider: () -> Boolean = { true },
    onChannelGroupFocused: (ChannelGroup) -> Unit = {},
    onChannelGroupSelected: (ChannelGroup) -> Unit = {},
    onMoveDownPastLast: (() -> Unit)? = null,
    onMoveUpPastFirst: (() -> Unit)? = null,
    focusEdgeRequestProvider: () -> Pair<Boolean, Int>? = { null },
    onFocusEdgeRequestConsumed: () -> Unit = {},
    shouldRequestInitialFocusProvider: () -> Boolean = { false },
    onInitialFocusRequested: () -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val channelGroupList = channelGroupListProvider()
    val channelSource = channelSourceProvider()
    val initialChannelGroup = initialChannelGroupProvider()
    val activeChannelGroup = activeChannelGroupProvider()
    val itemFocusRequesterList = remember(channelGroupList) { List(channelGroupList.size) { FocusRequester() } }
    var focusedChannelGroup by remember(channelSource) {
        mutableStateOf(
            initialChannelGroup
        )
    }
    val shouldRequestInitialFocus = shouldRequestInitialFocusProvider()

    val density = androidx.compose.ui.platform.LocalDensity.current
    val estimatedGroupRowHeightPx = remember(density) { with(density) { 48.dp.roundToPx() } }
    val verticalPaddingPx = remember(density) { with(density) { 12.dp.roundToPx() } }

    BoxWithConstraints(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
        val initialIdx = channelGroupList.indexOf(initialChannelGroup).coerceAtLeast(0)
        val initialCenterOffset = -((constraints.maxHeight - verticalPaddingPx - estimatedGroupRowHeightPx) / 2).coerceAtLeast(0)
        val listState = rememberLazyListState(initialIdx, initialCenterOffset)

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { _ ->
                onUserAction()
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
                        this@performFling.performFling(initialVelocity * 0.7f) 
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
            withFrameNanos { }
            firstFocusRequester.tryRequestFocus()
        }
    }
    fun scrollToLast() {
        coroutineScope.launch {
            listState.scrollToItem(channelGroupList.lastIndex)
            withFrameNanos { }
            lastFocusRequester.tryRequestFocus()
        }
    }

    // 频道列表上下滚动跨越分组边界时，同步高亮并保证生效分组在可视区域内（不抢走右侧焦点）
    LaunchedEffect(initialChannelGroup, channelGroupList) {
        focusedChannelGroup = initialChannelGroup
        val idx = channelGroupList.indexOf(initialChannelGroup)
        if (idx >= 0) {
            val visible = listState.layoutInfo.visibleItemsInfo
            if (visible.isNotEmpty() && visible.none { it.index == idx }) {
                val viewportH = listState.layoutInfo.viewportSize.height
                val itemH = visible.first().size
                val centerOffset = -((viewportH - itemH) / 2).coerceAtLeast(0)
                listState.animateScrollToItem(idx, centerOffset)
            }
        }
    }

    val focusEdgeRequest = focusEdgeRequestProvider()
    LaunchedEffect(focusEdgeRequest, channelGroupList, itemFocusRequesterList) {
        if (focusEdgeRequest != null && channelGroupList.isNotEmpty()) {
            val (toFirst, _) = focusEdgeRequest
            val targetIdx = if (toFirst) 0 else channelGroupList.lastIndex
            listState.scrollToItem(targetIdx)
            withFrameNanos { }
            itemFocusRequesterList.getOrNull(targetIdx)?.tryRequestFocus()
            onFocusEdgeRequestConsumed()
        }
    }

    LaunchedEffect(shouldRequestInitialFocus, channelGroupList, focusedChannelGroup, itemFocusRequesterList) {
        if (shouldRequestInitialFocus && channelGroupList.isNotEmpty()) {
            val targetIndex = channelGroupList.indexOf(focusedChannelGroup)
            if (targetIndex < 0) return@LaunchedEffect
            val viewportH = listState.layoutInfo.viewportSize.height
            val itemH = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
            val centerOffset = if (viewportH > 0 && itemH > 0) -((viewportH - itemH) / 2).coerceAtLeast(0) else 0
            listState.scrollToItem(targetIndex, centerOffset)
            withFrameNanos { }
            val focused = itemFocusRequesterList.getOrElse(targetIndex) { FocusRequester.Default }
                .tryRequestFocus()
            if (focused) onInitialFocusRequested()
        }
    }

    val emptyGroupName = stringResource(R.string.ui_channel_empty)
    // 加载中的占位分组画的是加载指示器，不按文字算宽
    val groupNames = remember(channelGroupList, emptyGroupName) {
        channelGroupList.map { if (it.name == emptyGroupName) "" else it.displayName() }
    }
    val listWidth = rememberClassicListWidth(groupNames)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .ifElse(
                Configs.uiFocusOptimize,
                Modifier.saveFocusRestorer {
                    val index = channelGroupList.indexOf(focusedChannelGroup).takeIf { it >= 0 } ?: 0
                    itemFocusRequesterList.getOrElse(index) { FocusRequester.Default }
                }
            ),
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) { _ ->
        itemsIndexed(channelGroupList, key = { index, channelGroup -> channelGroup.hashCode() * 31 + index }) { index, channelGroup ->
            // 浅槽始终代表当前正在播放的频道所对应的分组，浏览或点击其他分组但未真正切台前不改变浅槽位置
            val isSelected = isGroupSelectionActiveProvider() && channelGroup == activeChannelGroup
            ClassicChannelGroupItem(
                modifier = Modifier
                    .ifElse(
                        index == 0,
                        Modifier
                            .handleKeyEvents(onUp = {
                                if (onMoveUpPastFirst != null) onMoveUpPastFirst() else scrollToLast()
                            })
                    )
                    .ifElse(
                        index == channelGroupList.lastIndex,
                        Modifier
                            .handleKeyEvents(onDown = {
                                if (onMoveDownPastLast != null) onMoveDownPastLast() else scrollToFirst()
                            })
                    ),
                channelGroupProvider = { channelGroup },
                isSelectedProvider = { isSelected },
                focusRequesterProvider = { itemFocusRequesterList[index] },
                onFocused = {
                    focusedChannelGroup = channelGroup
                    onChannelGroupFocused(channelGroup)
                },
                onSelected = { onChannelGroupSelected(channelGroup) },
            )
        }
    }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClassicChannelGroupItem(
    modifier: Modifier = Modifier,
    channelGroupProvider: () -> ChannelGroup = { ChannelGroup() },
    isSelectedProvider: () -> Boolean = { false },
    focusRequesterProvider: () -> FocusRequester = { FocusRequester() },
    onFocused: () -> Unit = {},
    onSelected: () -> Unit = {},
) {
    val channelGroup = channelGroupProvider()
    val isSelected = isSelectedProvider()
    val dynamicCinema = LocalDynamicCinemaTokens.current
    val videoOverlay = dynamicCinema.videoOverlay

    val focusRequester = focusRequesterProvider()
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val focusT = if (isFocused) 1f else 0f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .neuCeramicRow(
                corner = 12.dp,
                isFocused = { isFocused },
                isActive = { isSelected },
            )
            .focusRequester(focusRequester)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .handleKeyEvents(
                onSelect = {
                    onFocused()
                    onSelected()
                },
                onLongSelect = onFocused,
            )
            .focusable(interactionSource = interactionSource)
            .padding(start = 8.dp, end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .graphicsLayer { alpha = if (isFocused || isSelected) 1f else 0f }
                .clip(RoundedCornerShape(2.dp))
                .background(NeuPalette.Accent)
        )
        if (channelGroup.name == stringResource(R.string.ui_channel_empty)) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
                ProgressIndicator(color = NeuPalette.Accent)
            }
        } else {
            Text(
                text = channelGroup.displayName(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isSelected) NeuPalette.Accent else NeuPalette.Label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f),
            )
        }
    }
}

/** 分组显示名：加密分组去掉末尾的“_密码” */
private fun ChannelGroup.displayName(): String =
    if (Configs.iptvChannelGroupEncrypted && name.matches(ENCRYPTED_GROUP_REGEX)) {
        name.substringBeforeLast("_")
    } else {
        name
    }

/** 订阅源 / 分组 / 频道列表的左右留白：行不画框、焦点胶囊不放大，只留一点免得相邻两栏的胶囊贴在一起 */
internal val ClassicListHorizontalPadding = 4.dp

/** 行内除名称外的固定宽度：行左右边距 12dp × 2 + 名称与 ✓ 的间距 4dp + ✓ 16dp */
private val ClassicListItemExtraWidth = 44.dp
private val ClassicListMinWidth = 96.dp
private val ClassicListMaxWidth = 140.dp

/**
 * 订阅源 / 分组栏宽度贴合内容：最宽名称 + 列表左右留白 + 行内固定宽度，夹在 96dp~140dp 之间；
 * 名称更长时照旧截断、聚焦时跑马灯。名称一律按选中时的加粗来量，免得选中后变宽被截。
 * LazyColumn 不支持固有尺寸测量，所以直接按数据量文字，列表变了才重算。
 */
@Composable
internal fun rememberClassicListWidth(names: List<String>): Dp {
    val textMeasurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    return remember(names, style, textMeasurer, density) {
        // 一次排版量完：不折行时多行文字的宽度就是最长那一行
        val textWidth = with(density) {
            textMeasurer.measure(
                names.joinToString("\n"),
                style = style,
                softWrap = false,
                skipCache = true,
            ).size.width.toDp()
        }
        (textWidth + ClassicListHorizontalPadding * 2 + ClassicListItemExtraWidth)
            .coerceIn(ClassicListMinWidth, ClassicListMaxWidth)
    }
}

@Preview
@Composable
private fun ClassicChannelGroupItemListPreview() {
    MyTvTheme {
        ClassicChannelGroupItemList(
            channelGroupListProvider = { ChannelGroupList.EXAMPLE },
            initialChannelGroupProvider = { ChannelGroupList.EXAMPLE.first() },
        )
    }
}
