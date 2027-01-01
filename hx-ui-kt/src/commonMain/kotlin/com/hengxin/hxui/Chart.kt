package com.hengxin.hxui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow

private const val THRESHOLD_ALPHA = 0.8f
private const val Y_TICKS = 3
private val AXIS_GAP = 6.dp
private val X_TICK_SPACING = 72.dp

/** 一个时间点的取值, label 用于按住时的气泡 (如 "14:05")。 */
data class Point(val label: String, val value: Float)

/** 参考线 (同 Web KitCombo 的 refs): 虚线, 名字与数值写在线的右端上方。 */
data class ChartRef(val value: Float, val label: String, val color: androidx.compose.ui.graphics.Color)

/**
 * 折线图 (静): 左侧 Y 轴刻度 + 发丝网格, 底部 X 轴时间刻度, 历史灰线 + 极淡渐隐面, 末端 "现在" 主字色点, 标出最大 / 最小值, 可选阈值虚线 (严重色)。
 * 鼠标悬停, 手指按住或横拖显示竖线和该点数值 (竖着滑交给外层滚动); pinned 固定显示某个点 (截图和教学用)。
 * 给了 refs 画参考线并不再另标最大 / 最小; yFormat 写刻度与读数 (如 "¥1,000"); nice 把纵轴取成整刻度 (同 Web niceRange); endLabel 标在最后一个点旁 (现价);
 * color 只认警告 / 严重色与调色板的灰阶系列 (多系列同图时区分), 别的颜色按灰画。
 */
@Composable
fun LineChart(
    points: List<Point>,
    unit: String,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    threshold: Float? = null,
    showExtremes: Boolean = true,
    pinned: Int? = null,
    refs: List<ChartRef> = emptyList(),
    yFormat: ((Float) -> String)? = null,
    nice: Boolean = false,
    endLabel: String? = null,
    color: androidx.compose.ui.graphics.Color? = null,
) {
    if (points.size < 2) return
    val c = Aioa.colors
    // 静: 线是历史线灰; 给了 color 时只认警告 / 严重色与调色板的灰阶系列 (多系列同图), 别的颜色按灰画
    val pal = chartPalette()
    val st = stillInk()
    val tone = color?.let { st.of(it, it.takeIf { s -> s in pal.series } ?: st.trend) } ?: st.trend
    val dot = st.nowOf(color ?: androidx.compose.ui.graphics.Color.Unspecified)
    val measurer = rememberTextMeasurer()
    val (read, touch) = rememberChartRead(points)
    val small = TextStyle(color = c.textSecondary, fontSize = 10.sp)
    val bubble = TextStyle(color = c.background, fontSize = 11.sp, fontFeatureSettings = "tnum")

    Canvas(modifier.fillMaxWidth().height(height).then(touch)) {
        val yText = yFormat ?: ::fmt
        val rawMin = listOfNotNull(points.minOf { it.value }, threshold, refs.minOfOrNull { it.value }).min()
        val rawMax = listOfNotNull(points.maxOf { it.value }, threshold, refs.maxOfOrNull { it.value }).max()
        val (minV, maxV, tickN) = if (nice) niceAxis(rawMin, rawMax) else Triple(rawMin, rawMax, Y_TICKS)
        val yTexts = measurer.measure(yText(maxV), small)
        val left = yTexts.size.width + AXIS_GAP.toPx()
        val top = 14.dp.toPx()
        val bottom = size.height - yTexts.size.height - AXIS_GAP.toPx()
        val w = size.width - left
        val span = (maxV - minV).takeIf { it > 0f } ?: 1f
        val last = points.lastIndex
        fun x(i: Int) = left + i * w / last
        fun y(v: Float) = bottom - (v - minV) / span * (bottom - top)

        for (k in 0 until tickN) {
            val v = minV + span * k / (tickN - 1)
            drawLine(st.hair, Offset(left, y(v)), Offset(size.width, y(v)), 1f)
            val t = measurer.measure(yText(v), small)
            drawText(t, topLeft = Offset(left - AXIS_GAP.toPx() - t.size.width, y(v) - t.size.height / 2))
        }
        val xTicks = (w / X_TICK_SPACING.toPx()).toInt().coerceIn(2, points.size)
        for (k in 0 until xTicks) {
            val i = k * last / (xTicks - 1)
            val t = measurer.measure(points[i].label, small)
            val tx = (x(i) - t.size.width / 2).coerceIn(left, size.width - t.size.width)
            drawText(t, topLeft = Offset(tx, bottom + AXIS_GAP.toPx()))
        }

        val line = Path().apply {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(x(i), y(p.value)) else lineTo(x(i), y(p.value)) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(size.width, bottom)
            lineTo(left, bottom)
            close()
        }
        drawPath(area, st.fade(tone, top, bottom))
        trendLine(st, line, tone)
        threshold?.let {
            drawLine(
                st.crit.copy(alpha = THRESHOLD_ALPHA), Offset(left, y(it)), Offset(size.width, y(it)), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }
        val active = read.point(points.size, left, w, pinned)
        refs.forEach { r ->
            drawLine(st.of(r.color, c.textSecondary), Offset(left, y(r.value)), Offset(size.width, y(r.value)), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            val t = measurer.measure("${r.label} ${yText(r.value)}", small.copy(color = st.of(r.color, c.textSecondary)))
            drawText(t, topLeft = Offset(size.width - t.size.width, (y(r.value) - t.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
        }
        if (showExtremes && refs.isEmpty() && active == null) {
            val hi = points.indices.maxBy { points[it].value }
            val lo = points.indices.minBy { points[it].value }
            label(measurer.measure(fmt(points[hi].value) + unit, small), x(hi), y(points[hi].value) - 14.dp.toPx())
            val loText = measurer.measure(fmt(points[lo].value) + unit, small)
            val loY = minOf(y(points[lo].value) + 3.dp.toPx(), bottom - loText.size.height)
            label(loText, x(lo) + 8.dp.toPx() + loText.size.width / 2, loY)
        }
        val end = Offset(x(last), y(points[last].value))
        trendDot(st, end, dot)
        if (endLabel != null && active == null) {
            val t = measurer.measure(endLabel, small.copy(color = dot))
            drawText(t, topLeft = Offset((end.x - t.size.width).coerceAtLeast(left), (end.y - t.size.height - 6.dp.toPx()).coerceAtLeast(0f)))
        }

        active?.let { i ->
            val px = x(i)
            val py = y(points[i].value)
            drawLine(st.line, Offset(px, top), Offset(px, bottom), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
            drawCircle(c.background, 6.dp.toPx(), Offset(px, py))
            drawCircle(if (i == last) dot else st.now, 4.dp.toPx(), Offset(px, py))
            val text = measurer.measure("${points[i].label}  ${yText(points[i].value)}$unit", bubble)
            val pad = 6.dp.toPx()
            val bw = text.size.width + pad * 2
            val bh = text.size.height + pad
            val bx = (px - bw / 2).coerceIn(left, size.width - bw)
            val by = (py - bh - 10.dp.toPx()).let { if (it < 0f) py + 10.dp.toPx() else it }
            drawRoundRect(st.now, Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2))
            drawText(text, topLeft = Offset(bx + pad, by + pad / 2))
        }
    }
}

private fun DrawScope.label(t: androidx.compose.ui.text.TextLayoutResult, cx: Float, y: Float) {
    val x = (cx - t.size.width / 2).coerceIn(0f, size.width - t.size.width)
    drawText(t, topLeft = Offset(x, y.coerceIn(0f, size.height - t.size.height)))
}

/** 迷你折线, 用于数值卡右侧, 不显示坐标: 历史灰线, 末端 "现在" 一个主字色点。 */
@Composable
fun Sparkline(values: List<Float>, modifier: Modifier = Modifier) {
    if (values.size < 2) return
    val st = stillInk()
    Canvas(modifier) {
        val mn = values.min()
        val span = (values.max() - mn).takeIf { it > 0f } ?: 1f
        val p = Path()
        values.forEachIndexed { i, v ->
            val px = i * size.width / (values.size - 1)
            val py = size.height - (v - mn) / span * size.height
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        trendLine(st, p, st.trend)
        if (st.glow) trendDot(st, Offset(size.width, size.height - (values.last() - mn) / span * size.height), st.nowOf(androidx.compose.ui.graphics.Color.Unspecified))
        else drawCircle(st.now, 2.dp.toPx(), Offset(size.width, size.height - (values.last() - mn) / span * size.height))
    }
}

private val NICE_STEPS = floatArrayOf(1f, 2f, 2.5f, 5f, 10f)
private const val NICE_TICKS = 4

/** 整刻度纵轴 (同 Web niceRange): 步长取 1 / 2 / 2.5 / 5 x 10^n, 返回 下界, 上界, 刻度数。 */
fun niceAxis(lo: Float, hi: Float, ticks: Int = NICE_TICKS): Triple<Float, Float, Int> {
    val raw = ((hi - lo).takeIf { it > 0f } ?: kotlin.math.abs(hi).coerceAtLeast(1f)) / (ticks - 1)
    val mag = 10f.pow(kotlin.math.floor(kotlin.math.log10(raw)))
    val step = (NICE_STEPS.firstOrNull { it * mag >= raw } ?: NICE_STEPS.last()) * mag
    val min = kotlin.math.floor(lo / step) * step
    val max = kotlin.math.ceil(hi / step) * step
    return Triple(min, max, ((max - min) / step).toInt().coerceAtLeast(1) + 1)
}

/** 数值格式: 整数不带小数, 否则保留一位。 */
fun fmt(v: Float): String {
    val r = kotlin.math.round(v * 10f) / 10f
    return if (r == r.toInt().toFloat()) r.toInt().toString() else r.toString()
}
