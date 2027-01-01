// HX-UI: 无对应件。荧光画法 (原 Neon.kt 改良, 对齐展板 v6): 线 = 两层模糊光晕 + 本色线 + 白芯提亮, 现在点带光晕, 线下三段渐变面; 平 = 静的灰阶画法。由 HxLook.chart 选
package com.hengxin.hxui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.dp

/** 给画笔加高斯模糊 (sigma, px); 0 清掉。安卓用 BlurMaskFilter, 桌面用 Skia MaskFilter。 */
internal expect fun Paint.blur(sigmaPx: Float)

/**
 * 荧光的参数 (展板 v6 gen.py 的 glow / dot / area): 线宽 2dp; 外晕 5 倍宽 12% 模糊 6dp, 内晕 2.2 倍宽 30% 模糊 2dp, 本色线, 0.45 倍宽白芯 50%;
 * 现在点 12dp 14% + 6.5dp 35% + 3.2dp 白; 线下面 28% → 6% (60% 处) → 0。浅色底上光晕按 [LIGHT] 减弱, 不加白芯。
 */
object ChartGlow {
    val WIDTH = 2.dp
    val PLAIN_WIDTH = 1.5.dp
    const val OUTER_K = 5f
    const val OUTER_A = 0.12f
    val OUTER_BLUR = 6.dp
    const val INNER_K = 2.2f
    const val INNER_A = 0.30f
    val INNER_BLUR = 2.dp
    const val CORE_K = 0.45f
    const val CORE_A = 0.5f
    val DOT_HALO = 12.dp
    const val DOT_HALO_A = 0.14f
    val DOT_RING = 6.5.dp
    const val DOT_RING_A = 0.35f
    val DOT_CORE = 3.2.dp
    const val FILL_TOP = 0.28f
    const val FILL_MID = 0.06f
    const val FILL_MID_AT = 0.6f
    const val BAR_A = 0.45f
    val BAR_BLUR = 5.dp
    const val LIGHT = 0.7f
}

private fun DrawScope.blurStroke(path: Path, color: Color, width: Float, sigma: Float) = drawIntoCanvas { cv ->
    val p = Paint().apply {
        this.color = color
        style = PaintingStyle.Stroke
        strokeWidth = width
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
        isAntiAlias = true
        blur(sigma)
    }
    cv.drawPath(path, p)
}


/** 走势线: 荧光时光晕 + 芯, 平时一根 1.5dp 线。width 不给时按风格取 (荧光 2dp, 平 1.5dp)。 */
fun DrawScope.trendLine(st: StillInk, path: Path, color: Color, width: Float = (if (st.glow) ChartGlow.WIDTH else ChartGlow.PLAIN_WIDTH).toPx()) {
    val line = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (!st.glow) {
        drawPath(path, color, style = line)
        return
    }
    val k = if (st.dark) 1f else ChartGlow.LIGHT
    blurStroke(path, color.copy(alpha = color.alpha * ChartGlow.OUTER_A * k), width * ChartGlow.OUTER_K, ChartGlow.OUTER_BLUR.toPx())
    blurStroke(path, color.copy(alpha = color.alpha * ChartGlow.INNER_A * k), width * ChartGlow.INNER_K, ChartGlow.INNER_BLUR.toPx())
    drawPath(path, color, style = line)
    if (st.dark) drawPath(path, Color.White.copy(alpha = ChartGlow.CORE_A), style = Stroke(width * ChartGlow.CORE_K, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 线下的面: 荧光时三段渐变 (贴线 28%), 平时静的极淡渐隐 ([StillInk.fade])。 */
fun trendFill(st: StillInk, color: Color, top: Float, bottom: Float): Brush = st.fade(color, top, bottom)

/** 现在点: 荧光时外晕 + 同色环 + 白芯, 平时静的实心点 + 淡外圈 ([nowDot])。 */
fun DrawScope.trendDot(st: StillInk, at: Offset, color: Color) {
    if (!st.glow) {
        nowDot(at, color)
        return
    }
    val k = if (st.dark) 1f else ChartGlow.LIGHT
    drawCircle(color.copy(alpha = ChartGlow.DOT_HALO_A * k), ChartGlow.DOT_HALO.toPx(), at)
    drawCircle(color.copy(alpha = ChartGlow.DOT_RING_A * k), ChartGlow.DOT_RING.toPx(), at)
    if (!st.dark) drawCircle(color, ChartGlow.DOT_CORE.toPx() + 1.dp.toPx(), at)
    drawCircle(Color.White, ChartGlow.DOT_CORE.toPx(), at)
}

/** 亮柱 (现在那根) 身后的同色模糊光: 只在荧光时画, 先画它再画柱。 */
fun DrawScope.trendGlow(st: StillInk, topLeft: Offset, size: Size, color: Color, r: CornerRadius) {
    if (st.glow) drawIntoCanvas { cv ->
        val k = if (st.dark) 1f else ChartGlow.LIGHT
        val p = Paint().apply { this.color = color.copy(alpha = ChartGlow.BAR_A * k); isAntiAlias = true; blur(ChartGlow.BAR_BLUR.toPx()) }
        cv.drawPath(Path().apply { addRoundRect(RoundRect(Rect(topLeft, size), r)) }, p)
    }
}
