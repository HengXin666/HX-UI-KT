// HX-UI: 无对应件。数据卡右侧的语义图表: 历史灰, 只有 "现在" 是主字色 (静, Still.kt); 计划虚线, 目标空心环, 区间带, 轴上直接标 avg 与当前值; 柱图只亮当前柱; 都能按住读数。
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

val DATA_CHART_H = 64.dp
private val AXIS_W = 30.dp
// 图下刻度行: 离图 8dp, 11sp 字 (新稿 axis2 margin-top 8), 字的中线在图底下 13.5dp
private val TICK_ROW = 19.dp
private val TICK_MID = 13.5.dp
private const val LINE_ALPHA = 0.55f
private const val PAD = 0.12f
private const val LABEL_SP = 11
private val PLAIN_GAP = 4.dp
private const val BAR_W = 0.62f
// 状态格: 格高, 格间缝, 圆角
val STATUS_H = 22.dp
/** 状态格与细刻度条的格缝。 */
val STATUS_GAP = 2.dp
private val CELL_R = 2.dp

/** 区间色块: from / to 是横向比例 (0..1), label 写在色块左上。 */
data class ChartBand(val from: Float, val to: Float, val label: String = "")

/** 横轴刻度: at 是横向比例 (0..1); now 标出这一格是 "现在" (读屏与对齐用, 画法同其他刻度)。 */
data class ChartTick(val at: Float, val label: String, val now: Boolean = false)

private class Ink(val line: Color, val faint: Color, val text: Color, val strong: Color, val tm: TextMeasurer, val chart: ChartInk)

@Composable
private fun ink(): Ink {
    val c = Aioa.colors
    val ci = chartInk()
    return Ink(c.textSecondary.copy(alpha = LINE_ALPHA), ci.grid, c.textTertiary, c.text, rememberTextMeasurer(), ci)
}

private fun DrawScope.label(k: Ink, s: String, x: Float, y: Float, color: Color = k.text, bold: Boolean = false, right: Boolean = false) {
    val r = k.tm.measure(s, TextStyle(fontSize = LABEL_SP.sp, color = color, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, fontFeatureSettings = "tnum"))
    val left = (if (right) x - r.size.width else x).coerceIn(0f, (size.width - r.size.width).coerceAtLeast(0f))
    drawText(r, topLeft = Offset(left, y - r.size.height / 2f))
}

private val DASH = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))

/** 轴上的几个标注, 按给的先后排优先级, 太挤的 (竖向不到一行字高加 2dp) 只留先给的那个。 */
private fun DrawScope.axis(k: Ink, marks: List<Triple<Float, String, Color>>) {
    val gap = LABEL_SP.sp.toPx() + 2.dp.toPx()
    val kept = mutableListOf<Float>()
    marks.forEach { (y, s, col) ->
        if (kept.none { abs(it - y) < gap }) {
            kept += y
            label(k, s, size.width, y, col, bold = col != k.text, right = true)
        }
    }
}

/** 横轴刻度: 起点靠左, 终点靠右, 中间的居中; 一律三级字 (新稿 axis2)。 */
private fun DrawScope.drawTicks(k: Ink, ticks: List<ChartTick>, w: Float, y: Float) {
    ticks.forEach { t ->
        val r = k.tm.measure(t.label, TextStyle(fontSize = LABEL_SP.sp, color = k.text, fontFeatureSettings = "tnum"))
        val x = when {
            t.at <= 0f -> 0f
            t.at >= 1f -> w - r.size.width
            else -> t.at * w - r.size.width / 2f
        }
        drawText(r, topLeft = Offset(x.coerceIn(0f, (size.width - r.size.width).coerceAtLeast(0f)), y - r.size.height / 2f))
    }
}

/**
 * 走势图: past 是历史灰线 + 极淡渐隐面, 画在 [0, now] (现在线左边), 末端 "现在" 是主字色点 (accent 只认警告 / 严重色, 过线时给这一点与计划线);
 * plan 画在 [now, 1] 是主字色虚线; avg 是灰虚线, "均值" 写在线的左端 (不进右轴), target 是右端空心环, band 是发丝区间带; step 为真画阶梯线 (价格, 档位)。
 * 右轴只标 当前值, 上沿 (带 unit), 下沿, 挤了按这个先后留; ticks 一般给起点时间与 "现在"。按住横拖读数 (tip 给第 i 个点的文字, 默认写数值)。
 */
@Composable
fun TrendChart(
    past: List<Float>,
    accent: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    now: Float = 1f,
    plan: List<Float> = emptyList(),
    avg: Float? = null,
    target: Float? = null,
    band: ChartBand? = null,
    ticks: List<ChartTick> = emptyList(),
    lo: Float? = null,
    hi: Float? = null,
    step: Boolean = false,
    fmt: (Float) -> String = { it.roundToInt().toString() },
    unit: String = "",
    height: Dp = DATA_CHART_H,
    tip: ((Int) -> String)? = null,
) {
    if (past.isEmpty()) return
    val k = ink()
    val st = stillInk()
    val dot = st.nowOf(accent)
    val bg = Aioa.colors.background
    val (read, touch) = rememberChartRead(past)
    val all = past + plan + listOfNotNull(avg, target)
    val rawLo = lo ?: all.min()
    val rawHi = hi ?: all.max()
    val span = (rawHi - rawLo).takeIf { it > 0f } ?: 1f
    val bottom = lo ?: (rawLo - span * PAD)
    val top = hi ?: (rawHi + span * PAD)
    Canvas(modifier.fillMaxWidth().height(height + if (ticks.isEmpty()) 0.dp else TICK_ROW).then(touch)) {
        val w = size.width - AXIS_W.toPx()
        val h = height.toPx()
        val t0 = 6.dp.toPx()
        fun y(v: Float) = t0 + (top - v) / (top - bottom) * (h - t0)
        val nowX = w * now.coerceIn(0f, 1f)
        listOf(top, bottom).forEach { drawLine(st.hair, Offset(0f, y(it)), Offset(w, y(it)), 1f) }
        band?.let { b ->
            drawRect(st.hair, Offset(w * b.from, t0), Size(w * (b.to - b.from), h - t0))
            if (b.label.isNotEmpty()) label(k, b.label, w * b.from + 4.dp.toPx(), t0 + 7.dp.toPx())
        }
        avg?.let {
            drawLine(k.line, Offset(0f, y(it)), Offset(w, y(it)), 1f, pathEffect = DASH)
            // 写在线左端上方; 和区间带的字挤在一起时改到右端线下方
            val up = y(it) - 7.dp.toPx()
            val crowded = band?.label?.isNotEmpty() == true && abs(up - (t0 + 7.dp.toPx())) < LABEL_SP.sp.toPx() * 2
            if (crowded) label(k, AVG_LABEL, w - 2.dp.toPx(), y(it) + 7.dp.toPx(), right = true) else label(k, AVG_LABEL, 0f, up)
        }
        val dx = if (past.size > 1) nowX / (past.size - 1) else 0f
        val pts = past.mapIndexed { i, v -> Offset(i * dx, y(v)) }
        val line = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                if (step) lineTo(pts[i].x, pts[i - 1].y)
                lineTo(pts[i].x, pts[i].y)
            }
        }
        val stroke = 1.5f.dp.toPx()
        drawPath(Path().apply { addPath(line); lineTo(pts.last().x, h); lineTo(0f, h); close() }, st.fade(st.trend, t0, h))
        trendLine(st, line, st.trend)
        if (now < 1f) drawLine(st.hair, Offset(nowX, t0), Offset(nowX, h), 1f)
        val cur = pts.last()
        if (plan.isNotEmpty()) {
            val px = (w - nowX) / plan.size
            val f = Path().apply {
                moveTo(cur.x, cur.y)
                plan.forEachIndexed { i, v -> val x = nowX + (i + 1) * px; if (step) lineTo(x, y(if (i == 0) past.last() else plan[i - 1])); lineTo(x, y(v)) }
            }
            drawPath(f, dot, style = Stroke(stroke, pathEffect = DASH))
        }
        target?.let { drawCircle(st.now, 3.5f.dp.toPx(), Offset(w, y(it)), style = Stroke(stroke)) }
        trendDot(st, cur, dot)
        val marks = buildList {
            add(Triple(y(past.last()), fmt(past.last()) + unit, k.strong))
            add(Triple(y(top), fmt(top) + unit, k.text))
            add(Triple(y(bottom), fmt(bottom), k.text))
            target?.let { add(Triple(y(it), fmt(it), k.strong)) }
        }
        axis(k, marks)
        if (ticks.isNotEmpty()) drawTicks(k, ticks, w, h + TICK_MID.toPx())
        read.point(past.size, 0f, nowX.coerceAtLeast(1f))?.let { i -> chartTip(k.tm, pts[i], tip?.invoke(i) ?: (fmt(past[i]) + unit), if (i == past.lastIndex) dot else st.line, st.now, bg, t0, h) }
    }
}

/**
 * 柱图: 历史柱平时是中性深灰 (荧光时是压暗的线色), 只有 current 那根是主字色 (荧光时是线色带光晕) (accent 只认警告 / 严重色, 过线时给这一根), 按住横拖逐根读数 (tip 给第 i 根的文字, 默认写 刻度 + 数值)。
 * axis 为真是数据卡画法: 右轴标上沿与 0, 两条发丝线, 当前柱头上标值, target 是灰虚线, labels 与柱一一对应写在柱下;
 * axis 为假是新稿的整宽柱: 不画轴与网格, 柱只有顶部圆角, 柱缝更窄, 横轴只写 ticks (起点, 中段, "现在")。
 */
@Composable
fun FocusBars(
    values: List<Float>,
    accent: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    current: Int = values.lastIndex,
    labels: List<String> = emptyList(),
    target: Float? = null,
    lo: Float = 0f,
    hi: Float? = null,
    fmt: (Float) -> String = { it.roundToInt().toString() },
    unit: String = "",
    height: Dp = DATA_CHART_H,
    tip: ((Int) -> String)? = null,
    axis: Boolean = true,
    ticks: List<ChartTick> = emptyList(),
) {
    if (values.isEmpty()) return
    val k = ink()
    val st = stillInk()
    val lit = st.nowOf(accent)
    val bg = Aioa.colors.background
    val (read, touch) = rememberChartRead(values)
    val top = hi ?: (listOfNotNull(values.max(), target).max().takeIf { it > lo } ?: (lo + 1f))
    val below = labels.isNotEmpty() || ticks.isNotEmpty()
    Canvas(modifier.fillMaxWidth().height(height + if (below) TICK_ROW else 0.dp).then(touch)) {
        val w = if (axis) size.width - AXIS_W.toPx() else size.width
        val h = height.toPx()
        val t0 = if (axis) 12.dp.toPx() else 0f
        fun y(v: Float) = t0 + (top - v.coerceIn(lo, top)) / (top - lo) * (h - t0)
        if (axis) listOf(top, lo).forEach { drawLine(st.hair, Offset(0f, y(it)), Offset(w, y(it)), 1f) }
        val slot = w / values.size
        val bw = if (axis) slot * BAR_W else slot - PLAIN_GAP.toPx()
        val r = 2.dp.toPx()
        val focus = read.slot(values.size, 0f, w) ?: current
        values.forEachIndexed { i, v ->
            val vy = y(v)
            val col = if (i == current) lit else if (i == focus) st.barFocus else st.barHist
            val x = i * slot + (slot - bw) / 2
            val bh = (h - vy).coerceAtLeast(1f)
            if (i == current) trendGlow(st, Offset(x, vy), Size(bw, bh), col, CornerRadius(r))
            if (axis) drawRoundRect(col, Offset(x, vy), Size(bw, bh), CornerRadius(r))
            else drawPath(Path().apply { addRoundRect(RoundRect(Rect(x, vy, x + bw, h), topLeft = CornerRadius(r), topRight = CornerRadius(r))) }, col)
            labels.getOrNull(i)?.takeIf { it.isNotEmpty() }?.let { s ->
                label(k, s, i * slot + slot / 2 - 5.dp.toPx(), h + 9.dp.toPx(), if (i == focus) k.strong else k.text, bold = i == focus)
            }
        }
        if (ticks.isNotEmpty()) drawTicks(k, ticks, w, h + TICK_MID.toPx())
        if (axis) {
            target?.let { drawLine(k.line, Offset(0f, y(it)), Offset(w, y(it)), 1f, pathEffect = DASH) }
            if (!read.active) values.getOrNull(current)?.let { v -> label(k, fmt(v), current * slot + slot / 2 - 6.dp.toPx(), y(v) - 8.dp.toPx(), k.strong, bold = true) }
            axis(k, listOfNotNull(Triple(y(top), fmt(top) + unit, k.text), Triple(y(lo), fmt(lo), k.text), target?.let { Triple(y(it), fmt(it), k.text) }))
        }
        read.slot(values.size, 0f, w)?.let { i ->
            chartTip(k.tm, Offset(i * slot + slot / 2, y(values[i])), tip?.invoke(i) ?: (labels.getOrNull(i)?.takeIf { it.isNotEmpty() }?.let { "$it  " }.orEmpty() + fmt(values[i]) + unit), if (i == current) lit else st.line, st.now, bg, minOf(y(values[i]), SPARK_BAND.toPx()), h)
        }
    }
}

private const val AVG_LABEL = "均值"

/** 状态格的一格: 正常 / 降级 (慢, 部分失败) / 宕机 / 没有数据。 */
enum class CellStatus(val label: String) { Up("正常"), Degraded("降级"), Down("宕机"), NoData("无数据") }

/** 状态格的颜色 (静): 正常是中性灰, 只有降级 (警告) 与宕机 (严重) 着色, 没有数据是空轨。 */
@Composable
private fun statusColors(): Map<CellStatus, Color> {
    val st = stillInk()
    return mapOf(CellStatus.Up to st.barHist, CellStatus.Degraded to st.warn, CellStatus.Down to st.crit, CellStatus.NoData to st.track)
}

/**
 * 状态格 / 在线条 (可用率, 心跳): 一格一个时段, 细格 + 2dp 缝 + 2dp 圆角, 正常是历史灰, 只有出事的格着色, 一眼看出哪段出过事;
 * ticks 标在格下 (起点时间, "现在")。放在 [DataCard] 里时配 chartBelow 铺满。
 */
@Composable
fun StatusCells(cells: List<CellStatus>, modifier: Modifier = Modifier, ticks: List<ChartTick> = emptyList(), height: Dp = STATUS_H) {
    if (cells.isEmpty()) return
    val k = ink()
    val colors = statusColors()
    Canvas(modifier.fillMaxWidth().height(height + if (ticks.isEmpty()) 0.dp else TICK_ROW)) {
        val gap = STATUS_GAP.toPx()
        val n = cells.size
        val cw = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
        val h = height.toPx()
        val r = CornerRadius(CELL_R.toPx())
        cells.forEachIndexed { i, s -> drawRoundRect(colors.getValue(s), Offset(i * (cw + gap), 0f), Size(cw, h), r) }
        if (ticks.isNotEmpty()) drawTicks(k, ticks, size.width, h + TICK_MID.toPx())
    }
}

/** 状态格的图例: 出现过的状态各一项, 色点 + 名称 + 占比。 */
@Composable
fun StatusLegend(cells: List<CellStatus>, modifier: Modifier = Modifier) {
    if (cells.isEmpty()) return
    val colors = statusColors()
    val parts = CellStatus.entries.mapNotNull { s ->
        val n = cells.count { it == s }
        if (n == 0) null else TickPart(n.toFloat() / cells.size, colors.getValue(s), s.label)
    }
    TickLegend(parts, modifier)
}
