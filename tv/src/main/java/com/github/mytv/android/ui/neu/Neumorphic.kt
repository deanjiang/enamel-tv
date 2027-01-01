package com.github.mytv.android.ui.neu

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

/**
 * Unified Aerial TV + Apple TV Ceramic Neumorphic & Translucent Glass design tokens.
 * Matches Aerial TV Control Center and SmartTube 3-column Settings 1:1.
 */
object NeuPalette {
    val SurfaceTop = Color(0xFFF6F9FD)
    val Surface = Color(0xFFEDF1F7)
    val SurfaceBottom = Color(0xFFE4EAF3)

    val WellTop = Color(0xFFDFE6F0)
    val WellBottom = Color(0xFFEEF2F8)
    val WellShadow = Color(0xFFB0BFD3)
    val WellShadowTight = Color(0xFF96A7BF)

    val RaisedRestTop = Color(0xFFF6F8FC)
    val RaisedRestBottom = Color(0xFFE7EDF5)
    val RaisedFocusTop = Color(0xFFFFFFFF)
    val RaisedFocusBottom = Color(0xFFEEF3F9)
    val OuterShadow = Color(0xFFAAB8CC)
    val OuterShadowTight = Color(0xFF92A3BC)

    val Label = Color(0xFF1E293B)
    val SecondaryLabel = Color(0xFF5D6D82)
    val TertiaryLabel = Color(0xFF8C9BB0)
    val Hairline = Color(0xFFCFD8E6)

    val Accent = Color(0xFFE85B3A)
    val AccentSoft = Color(0xFFF27B58)
    val Danger = Color(0xFFD93829)
    val Green = Color(0xFF22A06B)
    val Scrim = Color(0x4D000000)

    // Apple TV dark frosted glass HUD tokens (used over live fullscreen video)
    val HudGlassTop = Color(0xEC161C28)
    val HudGlassBottom = Color(0xE30D111A)
    val HudLabel = Color(0xFFF8FAFC)
    val HudSecondary = Color(0xB8E2E8F0)
    val HudTrack = Color(0x38FFFFFF)
    val LogoPlate = Color(0xFF243044)
}

@Composable
fun NeuGroupWell(
    modifier: Modifier = Modifier,
    corner: Dp = 15.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neuInset(corner)
            .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

fun Modifier.neuPanel(corner: Dp = 26.dp, bottomCorners: Boolean = true): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 18.dp.roundToPx()
    val bmp = if (w > 0 && h > 0) bakeNeuPanel(w, h, r, bottomCorners, pad, density) else null
    onDrawBehind {
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = IntSize(bmp.width, bmp.height),
            )
        }
    }
}

/** Apple TV floating dark translucent glass pill HUD for live video overlays (channel OSD, quick bar). */
fun Modifier.appleGlassHud(corner: Dp = 24.dp): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 16.dp.roundToPx()
    val bmp = if (w > 0 && h > 0) bakeAppleGlassHud(w, h, r, pad, density) else null
    onDrawBehind {
        if (bmp != null) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = IntSize(bmp.width, bmp.height),
            )
        }
    }
}

fun Modifier.neuInset(corner: Dp = 15.dp, deep: Boolean = false): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val bmp = if (w > 0 && h > 0) bakeNeuInset(w, h, r, deep, density) else null
    onDrawBehind {
        if (bmp != null) {
            drawImage(image = bmp, dstSize = IntSize(w, h))
        }
    }
}

fun Modifier.neuRaised(
    corner: Dp = 12.dp,
    focusProgress: () -> Float,
    circle: Boolean = false,
): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = if (circle) minOf(w, h) / 2f else corner.toPx()
    val pad = 11.dp.roundToPx()
    val restBmp = if (w > 0 && h > 0) bakeNeuRaised(w, h, r, circle, focused = false, pad = pad, density = density) else null
    val focusBmp = if (w > 0 && h > 0) bakeNeuRaised(w, h, r, circle, focused = true, pad = pad, density = density) else null
    onDrawBehind {
        if (restBmp == null || focusBmp == null) return@onDrawBehind
        val t = focusProgress().coerceIn(0f, 1f)
        val offset = IntOffset(-pad, -pad)
        val dst = IntSize(restBmp.width, restBmp.height)
        if (t <= 0.001f) {
            drawImage(restBmp, dstOffset = offset, dstSize = dst)
        } else if (t >= 0.999f) {
            drawImage(focusBmp, dstOffset = offset, dstSize = dst)
        } else {
            drawImage(restBmp, dstOffset = offset, dstSize = dst, alpha = 1f - t)
            drawImage(focusBmp, dstOffset = offset, dstSize = dst, alpha = t)
        }
    }
}

fun Modifier.neuFocusPill(
    corner: Dp = 12.dp,
    focusProgress: () -> Float,
): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 11.dp.roundToPx()
    val focusBmp = if (w > 0 && h > 0) bakeNeuRaised(w, h, r, circle = false, focused = true, pad = pad, density = density) else null
    onDrawBehind {
        if (focusBmp == null) return@onDrawBehind
        val t = focusProgress().coerceIn(0f, 1f)
        if (t > 0.001f) {
            drawImage(
                focusBmp,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = IntSize(focusBmp.width, focusBmp.height),
                alpha = t,
            )
        }
    }
}

/**
 * 极含蓄的微凸陶瓷分组托盘：仅做轻微隆起以区分功能分组，
 * 避免与代表「当前生效/选中」的浅凹槽语义混淆，且绝不抢夺焦点悬浮按钮的立体层次。
 */
fun Modifier.neuSubtleRaised(
    corner: Dp = 14.dp,
): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 7.dp.roundToPx()
    val bmp = if (w > 0 && h > 0) bakeNeuSubtleRaised(w, h, r, pad, density) else null
    onDrawBehind {
        if (bmp != null) {
            drawImage(
                bmp,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = IntSize(bmp.width, bmp.height),
            )
        }
    }
}

/**
 * 陶瓷列表行三态绘制：
 * - 普通态：透明平铺于陶瓷底面
 * - 生效/选中态（isActive && !isFocused）：浅凹槽（neuInset），无需额外对勾即可直观辨识
 * - 焦点态（isFocused）：纯白瓷悬浮凸起胶囊（neuRaised focused）
 */
fun Modifier.neuCeramicRow(
    corner: Dp = 12.dp,
    isFocused: () -> Boolean,
    isActive: () -> Boolean,
): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 11.dp.roundToPx()
    val insetBmp = if (w > 0 && h > 0) bakeNeuInset(w, h, r, deep = false, density = density) else null
    val focusBmp = if (w > 0 && h > 0) bakeNeuRaised(w, h, r, circle = false, focused = true, pad = pad, density = density) else null
    onDrawBehind {
        if (isFocused()) {
            if (focusBmp != null) {
                drawImage(
                    focusBmp,
                    dstOffset = IntOffset(-pad, -pad),
                    dstSize = IntSize(focusBmp.width, focusBmp.height),
                )
            }
        } else if (isActive()) {
            if (insetBmp != null) {
                drawImage(insetBmp, dstSize = IntSize(w, h))
            }
        }
    }
}

fun Modifier.neuInsetToRaised(
    corner: Dp = 14.dp,
    focusProgress: () -> Float,
): Modifier = drawWithCache {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val r = corner.toPx()
    val pad = 11.dp.roundToPx()
    val insetBmp = if (w > 0 && h > 0) bakeNeuInset(w, h, r, deep = false, density = density) else null
    val focusBmp = if (w > 0 && h > 0) bakeNeuRaised(w, h, r, circle = false, focused = true, pad = pad, density = density) else null
    onDrawBehind {
        if (insetBmp == null || focusBmp == null) return@onDrawBehind
        val t = focusProgress().coerceIn(0f, 1f)
        if (t < 0.999f) {
            drawImage(insetBmp, dstSize = IntSize(w, h), alpha = 1f - t)
        }
        if (t > 0.001f) {
            drawImage(
                focusBmp,
                dstOffset = IntOffset(-pad, -pad),
                dstSize = IntSize(focusBmp.width, focusBmp.height),
                alpha = t,
            )
        }
    }
}

private fun shapePath(rect: Rect, radius: Float, bottomRadius: Float, circle: Boolean): AndroidPath {
    if (circle) {
        return AndroidPath().apply {
            addOval(rect.left, rect.top, rect.right, rect.bottom, AndroidPath.Direction.CW)
        }
    }
    return smoothRectPath(rect, radius, bottomRadius).asAndroidPath()
}

private fun bakeAppleGlassHud(
    w: Int,
    h: Int,
    radius: Float,
    pad: Int,
    density: Float,
): ImageBitmap = baked(listOf("apple-hud", w, h, radius.roundToInt(), pad)) {
    val totalW = w + pad * 2
    val totalH = h + pad * 2
    val bitmap = createBitmap(totalW, totalH)
    val canvas = Canvas(bitmap)
    val rect = Rect(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
    val path = smoothRectPath(rect, radius).asAndroidPath()

    // Soft cinema drop shadow
    canvas.save()
    canvas.translate(0f, 5f * density)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(128, 4, 8, 16)
            maskFilter = BlurMaskFilter((11f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    // Deep frosted dark glass fill
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                intArrayOf(NeuPalette.HudGlassTop.toArgb(), NeuPalette.HudGlassBottom.toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        },
    )

    // Apple TV specular top-catchlight rim
    val stroke = 1.0f * density
    val rimRect = Rect(
        rect.left + stroke / 2f,
        rect.top + stroke / 2f,
        rect.right - stroke / 2f,
        rect.bottom - stroke / 2f,
    )
    val rimPath = smoothRectPath(rimRect, (radius - stroke / 2f).coerceAtLeast(0f)).asAndroidPath()
    canvas.drawPath(
        rimPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                rimRect.left, rimRect.top, rimRect.left, rimRect.bottom,
                intArrayOf(
                    Color.White.copy(alpha = 0.28f).toArgb(),
                    Color.White.copy(alpha = 0.08f).toArgb(),
                    Color.White.copy(alpha = 0.04f).toArgb(),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        },
    )

    bitmap.frozenDisplay().asImageBitmap()
}

private fun bakeNeuPanel(
    w: Int,
    h: Int,
    radius: Float,
    bottomCorners: Boolean,
    pad: Int,
    density: Float,
): ImageBitmap = baked(listOf("neu-panel", w, h, radius.roundToInt(), bottomCorners, pad)) {
    val totalW = w + pad * 2
    val totalH = h + pad * 2
    val bitmap = createBitmap(totalW, totalH)
    val canvas = Canvas(bitmap)
    val bottomR = if (bottomCorners) radius else 0f
    val panelRect = Rect(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
    val path = smoothRectPath(panelRect, radius, bottomR).asAndroidPath()

    canvas.save()
    canvas.translate(0f, 5f * density)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(92, 10, 18, 32)
            maskFilter = BlurMaskFilter((12f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    canvas.save()
    canvas.translate(-1.5f * density, -1.5f * density)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(38, 255, 255, 255)
            maskFilter = BlurMaskFilter((4f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    val isWidePanel = w > h * 1.4f
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (isWidePanel) {
                // 宽幅横向面板采用纯纵向瓷白渐变，确保左右水平亮度完全一致，避免左侧托盘显得偏暗
                LinearGradient(
                    panelRect.left, panelRect.top, panelRect.left, panelRect.bottom,
                    intArrayOf(Color(0xFFF4F7FC).toArgb(), NeuPalette.Surface.toArgb(), Color(0xFFE6ECF4).toArgb()),
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    panelRect.left, panelRect.top, panelRect.right, panelRect.bottom,
                    intArrayOf(NeuPalette.SurfaceTop.toArgb(), NeuPalette.Surface.toArgb(), NeuPalette.SurfaceBottom.toArgb()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        },
    )

    val stroke = 1.25f * density
    val rimRect = Rect(
        panelRect.left + stroke / 2f,
        panelRect.top + stroke / 2f,
        panelRect.right - stroke / 2f,
        panelRect.bottom - stroke / 2f,
    )
    val rimPath = smoothRectPath(rimRect, (radius - stroke / 2f).coerceAtLeast(0f), (bottomR - stroke / 2f).coerceAtLeast(0f)).asAndroidPath()
    canvas.drawPath(
        rimPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = if (isWidePanel) {
                LinearGradient(
                    rimRect.left, rimRect.top, rimRect.left, rimRect.bottom,
                    intArrayOf(
                        Color.White.copy(alpha = 0.95f).toArgb(),
                        Color.White.copy(alpha = 0.42f).toArgb(),
                        NeuPalette.WellShadow.copy(alpha = 0.34f).toArgb(),
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    rimRect.left, rimRect.top, rimRect.right, rimRect.bottom,
                    intArrayOf(
                        Color.White.copy(alpha = 0.95f).toArgb(),
                        Color.White.copy(alpha = 0.35f).toArgb(),
                        NeuPalette.WellShadow.copy(alpha = 0.38f).toArgb(),
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        },
    )

    bitmap.frozenDisplay().asImageBitmap()
}

private fun bakeNeuInset(
    w: Int,
    h: Int,
    radius: Float,
    deep: Boolean,
    density: Float,
): ImageBitmap = baked(listOf("neu-inset", w, h, radius.roundToInt(), deep)) {
    val content = createBitmap(w, h)
    val canvas = Canvas(content)
    val rect = Rect(0f, 0f, w.toFloat(), h.toFloat())
    val innerPath = smoothRectPath(rect, radius).asAndroidPath()

    val topColor = if (deep) Color(0xFFD8E1ED) else NeuPalette.WellTop
    val botColor = if (deep) Color(0xFFE9EFF6) else NeuPalette.WellBottom
    canvas.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(topColor.toArgb(), botColor.toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        },
    )

    val margin = (24f * density).coerceAtLeast(24f)
    val donut = AndroidPath().apply {
        fillType = AndroidPath.FillType.EVEN_ODD
        addRect(-margin, -margin, w + margin, h + margin, AndroidPath.Direction.CW)
        addPath(innerPath)
    }

    val broadShift = (if (deep) 3.8f else 3.0f) * density
    val broadBlur = (if (deep) 6.5f else 5.2f) * density
    canvas.save()
    canvas.translate(broadShift, broadShift)
    canvas.drawPath(
        donut,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NeuPalette.WellShadow.copy(alpha = if (deep) 0.90f else 0.78f).toArgb()
            maskFilter = BlurMaskFilter(broadBlur.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    val tightShift = (if (deep) 1.6f else 1.2f) * density
    val tightBlur = (if (deep) 2.2f else 1.8f) * density
    canvas.save()
    canvas.translate(tightShift, tightShift)
    canvas.drawPath(
        donut,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NeuPalette.WellShadowTight.copy(alpha = if (deep) 0.52f else 0.40f).toArgb()
            maskFilter = BlurMaskFilter(tightBlur.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    val lightShift = (if (deep) 3.0f else 2.6f) * density
    val lightBlur = (if (deep) 5.5f else 4.6f) * density
    canvas.save()
    canvas.translate(-lightShift, -lightShift)
    canvas.drawPath(
        donut,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.copy(alpha = 0.94f).toArgb()
            maskFilter = BlurMaskFilter(lightBlur.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    val stroke = 1.0f * density
    val rimPath = smoothRectPath(
        Rect(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f),
        (radius - stroke / 2f).coerceAtLeast(0f),
    ).asAndroidPath()
    canvas.drawPath(
        rimPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    NeuPalette.WellShadowTight.copy(alpha = 0.42f).toArgb(),
                    Color.Transparent.toArgb(),
                    Color.White.copy(alpha = 0.92f).toArgb(),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
        },
    )

    val out = createBitmap(w, h)
    val outCanvas = Canvas(out)
    outCanvas.drawPath(innerPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
    outCanvas.drawBitmap(
        content, 0f, 0f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) },
    )
    content.recycle()

    out.frozenDisplay().asImageBitmap()
}

private fun bakeNeuRaised(
    w: Int,
    h: Int,
    radius: Float,
    circle: Boolean,
    focused: Boolean,
    pad: Int,
    density: Float,
): ImageBitmap = baked(listOf("neu-raised", w, h, radius.roundToInt(), circle, focused, pad)) {
    val totalW = w + pad * 2
    val totalH = h + pad * 2
    val bitmap = createBitmap(totalW, totalH)
    val canvas = Canvas(bitmap)
    val rect = Rect(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
    val path = shapePath(rect, radius, radius, circle)

    val hlShift = (if (focused) 3.0f else 2.2f) * density
    val hlBlur = (if (focused) 5.5f else 4.2f) * density
    canvas.save()
    canvas.translate(-hlShift, -hlShift)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.copy(alpha = if (focused) 0.95f else 0.85f).toArgb()
            maskFilter = BlurMaskFilter(hlBlur.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    val shX = (if (focused) 3.8f else 2.8f) * density
    val shY = (if (focused) 4.8f else 3.4f) * density
    val shBlur = (if (focused) 7.5f else 5.5f) * density
    canvas.save()
    canvas.translate(shX, shY)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NeuPalette.OuterShadow.copy(alpha = if (focused) 0.85f else 0.65f).toArgb()
            maskFilter = BlurMaskFilter(shBlur.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    if (focused) {
        canvas.save()
        canvas.translate(1.2f * density, 1.8f * density)
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NeuPalette.OuterShadowTight.copy(alpha = 0.40f).toArgb()
                maskFilter = BlurMaskFilter((2.2f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
            },
        )
        canvas.restore()
    }

    val topC = if (focused) NeuPalette.RaisedFocusTop else NeuPalette.RaisedRestTop
    val botC = if (focused) NeuPalette.RaisedFocusBottom else NeuPalette.RaisedRestBottom
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(topC.toArgb(), botC.toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        },
    )

    val stroke = 1.0f * density
    val rimRect = Rect(
        rect.left + stroke / 2f,
        rect.top + stroke / 2f,
        rect.right - stroke / 2f,
        rect.bottom - stroke / 2f,
    )
    val rimPath = shapePath(rimRect, (radius - stroke / 2f).coerceAtLeast(0f), (radius - stroke / 2f).coerceAtLeast(0f), circle)
    canvas.drawPath(
        rimPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                rimRect.left, rimRect.top, rimRect.right, rimRect.bottom,
                intArrayOf(
                    Color.White.copy(alpha = 0.98f).toArgb(),
                    Color.White.copy(alpha = 0.40f).toArgb(),
                    NeuPalette.WellShadow.copy(alpha = if (focused) 0.42f else 0.30f).toArgb(),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        },
    )

    bitmap.frozenDisplay().asImageBitmap()
}

private fun bakeNeuSubtleRaised(
    w: Int,
    h: Int,
    radius: Float,
    pad: Int,
    density: Float,
): ImageBitmap = baked(listOf("neu-subtle-raised", w, h, radius.roundToInt(), pad)) {
    val totalW = w + pad * 2
    val totalH = h + pad * 2
    val bitmap = createBitmap(totalW, totalH)
    val canvas = Canvas(bitmap)
    val rect = Rect(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
    val path = smoothRectPath(rect, radius).asAndroidPath()

    // 极轻柔的左上受光高光
    canvas.save()
    canvas.translate(-1.0f * density, -1.0f * density)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.White.copy(alpha = 0.72f).toArgb()
            maskFilter = BlurMaskFilter((2.4f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    // 极含蓄的右下浅投影（远弱于焦点悬浮态）
    canvas.save()
    canvas.translate(1.4f * density, 1.8f * density)
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NeuPalette.OuterShadow.copy(alpha = 0.36f).toArgb()
            maskFilter = BlurMaskFilter((3.2f * density).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        },
    )
    canvas.restore()

    // 贴近面板底色且略微提亮的纵向细腻瓷白渐变，保证所有横向排列的分组托盘明暗完全一致
    canvas.drawPath(
        path,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                intArrayOf(Color(0xFFF6F9FD).toArgb(), Color(0xFFEDF2F9).toArgb()),
                null,
                Shader.TileMode.CLAMP,
            )
        },
    )

    // 极细微的陶瓷边缘反光轮廓
    val stroke = 0.9f * density
    val rimRect = Rect(
        rect.left + stroke / 2f,
        rect.top + stroke / 2f,
        rect.right - stroke / 2f,
        rect.bottom - stroke / 2f,
    )
    val rimPath = smoothRectPath(rimRect, (radius - stroke / 2f).coerceAtLeast(0f)).asAndroidPath()
    canvas.drawPath(
        rimPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                rimRect.left, rimRect.top, rimRect.left, rimRect.bottom,
                intArrayOf(
                    Color.White.copy(alpha = 0.90f).toArgb(),
                    Color.White.copy(alpha = 0.30f).toArgb(),
                    NeuPalette.WellShadow.copy(alpha = 0.22f).toArgb(),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        },
    )

    bitmap.frozenDisplay().asImageBitmap()
}
