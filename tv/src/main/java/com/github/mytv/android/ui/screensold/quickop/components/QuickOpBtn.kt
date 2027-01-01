package com.github.mytv.android.ui.screensold.quickop.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.neuFocusPill
import com.github.mytv.android.ui.utils.handleKeyEvents

/** 快捷操作按钮内边距 */
internal val QuickOpBtnHorizontalPadding = 14.dp

/**
 * 快捷操作按钮：陶瓷拟物化风格——平放于微凸托盘内，聚焦时浮起为纯白瓷立体按钮并辅以橘色图标高亮。
 * 使用 onFocusChanged 同步追踪 FocusTarget 焦点态 + handleKeyEvents + focusable(interactionSource)，
 * 与频道列表行完全一致，确保任意模式下焦点视觉与遥控导航始终同步。
 */
@Composable
fun QuickOpBtn(
    modifier: Modifier = Modifier,
    title: String,
    imageVector: ImageVector? = null,
    onFocused: () -> Unit = {},
    onSelect: () -> Unit = {},
    onLongSelect: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
        ),
        LocalContentColor provides if (isFocused) NeuPalette.Label else NeuPalette.Label.copy(alpha = 0.85f),
    ) {
        Row(
            modifier = modifier
                .height(38.dp)
                .neuFocusPill(11.dp) { if (isFocused) 1f else 0f }
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) onFocused()
                }
                .handleKeyEvents(
                    onSelect = onSelect,
                    onLongSelect = onLongSelect,
                )
                .focusable(interactionSource = interactionSource)
                .padding(horizontal = QuickOpBtnHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            imageVector?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = if (isFocused) NeuPalette.Accent else NeuPalette.SecondaryLabel,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(text = title, modifier = Modifier.animateContentSize())
        }
    }
}
