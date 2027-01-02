// HX-UI: 无对应件。数据卡家族补的几种图: 热力格, 堆叠柱 (只亮当前柱), 分段环; 画法按静 (Still.kt)。
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

// 格间距占格宽的比例
private const val HEAT_GAP = 0.24f
private const val RING_GAP_DEG = 3f
private const val FULL_DEG = 360f
private const val TOP_DEG = -90f
private const val LABEL_SP = 10
private const val BAR_W = 0.62f
private val AXIS_W = 30.dp
private val TICK_ROW = 16.dp
const val EMPTY_TEXT = "暂无数据"

internal fun DrawScope.chartLabel(tm: TextMeasurer, s: String, x: Float, y: Float, color: Color, bold: Boolean = false, right: Boolean = false) {
    val r = tm.measure(s, TextStyle(fontSize = LABEL_SP.sp, color = color, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal, fontFeatureSettings = "tnum"))
    val left = (if (right) x - r.size.width else x).coerceIn(0f, (size.width - r.size.width).coerceAtLeast(0f))
    drawText(r, topLeft = Offset(left, y - r.size.height / 2f))
}

/**
 * 热力格: 一列一周 (rows 行), levels 是 0..4 的档位, 负数是补位格不画; 有数的格按档位走空格到主字色的灰阶 (静, 不用色相),
 * 0 档是空格; highlight 那格 (今天) 描一圈主字色。宽度铺满, 高度按格子比例算。
 */
@Composable
fun HeatCells(levels: List<Int>, rows: Int, modifier: Modifier = Modifier, highlight: Int = -1) {
    if (levels.isEmpty() || rows <= 0) return
    val cols = (levels.size + rows - 1) / rows
    val pal = chartPalette()
    val st = stillInk()
    val ring = st.now
    val ratio = (cols * (1 + HEAT_GAP) - HEAT_GAP) / (rows * (1 + HEAT_GAP) - HEAT_GAP)
    Canvas(modifier.fillMaxWidth().aspectRatio(ratio)) {
        val cell = size.width / (cols * (1 + HEAT_GAP) - HEAT_GAP)
        val step = cell * (1 + HEAT_GAP)
        val r = CornerRadius(cell * 0.22f)
        levels.forEachIndexed { i, lv ->
            if (lv < 0) return@forEachIndexed
            val o = Offset((i / rows) * step, (i % rows) * step)
            if (lv >= HEAT_GLOW_LEVEL) trendGlow(st, o, Size(cell, cell), st.heat(lv, pal), r)
            drawRoundRect(st.heat(lv, pal), o, Size(cell, cell), r)
            if (i == highlight) drawRoundRect(ring, o - Offset(1.5f, 1.5f), Size(cell + 3f, cell + 3f), r, style = Stroke(1.dp.toPx()))
        }
    }
}

/** 热力格的图例: "少" 五格由暗到亮 "多", 放在热力格下面靠右。 */
@Composable
fun HeatScale(modifier: Modifier = Modifier, low: String = "少", high: String = "多") {
    val c = Aioa.colors
    val pal = chartPalette()
    val st = stillInk()
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(low, c.textSecondary, 11)
        pal.heat.indices.map { st.heat(it, pal) }.forEach { col -> Canvas(Modifier.size(10.dp)) { drawRoundRect(col, cornerRadius = CornerRadius(2.dp.toPx())) } }
        Text(high, c.textSecondary, 11)
    }
}

/**
 * 堆叠柱: 每根柱是几段 (stacks[i][k]), 段色经 [StillInk.part]: 警告 / 严重色照画, 其余按灰阶由亮到暗; 历史柱压暗, 只有 current 那根是实的并在头上标合计
 * (current < 0 时全亮, 周报那种); 按住横拖读每根的合计 (tip 改写读数); 左边无轴, 右轴标 上沿 (带 unit) / 一半 / 0 三条发丝线;
 * labels 与柱一一对应, 空串不画; legend 与 colors 对应, 给了就在图下出灰阶图例 (名称 + 占比); line 是叠在上面的折线 (同一刻度)。全是 0 时画 [empty] 占位, 高度不变。
 */
@Composable
fun StackBars(
    stacks: List<List<Float>>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    current: Int = stacks.lastIndex,
    labels: List<String> = emptyList(),
    legend: List<String> = emptyList(),
    line: List<Float> = emptyList(),
    unit: String = "",
    empty: String = EMPTY_TEXT,
    fmt: (Float) -> String = { it.roundToInt().toString() },
    height: Dp = DATA_CHART_H,
    tip: ((Int) -> String)? = null,
) {
    if (colors.isEmpty()) return
    val c = Aioa.colors
    val ink = chartInk()
    val st = stillInk()
    val tm = rememberTextMeasurer()
    val cols = colors.mapIndexed { k, col -> st.series(k, colors.size, col) }
    val totals = stacks.map { it.sum() }
    val top = (totals + line).maxOrNull()?.takeIf { it > 0f }
    val (read, touch) = rememberChartRead(stacks)
    val box = modifier.fillMaxWidth().height(height + if (labels.isEmpty()) 0.dp else TICK_ROW)
    if (top == null) {
        Box(box, contentAlignment = Alignment.Center) { Text(empty, c.textSecondary, 12) }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(box.then(touch)) {
            val w = size.width - AXIS_W.toPx()
            val h = height.toPx()
            val t0 = 12.dp.toPx()
            val unitH = (h - t0) / top
            val mid = (t0 + h) / 2
            listOf(t0, mid, h).forEach { drawLine(st.hair, Offset(0f, it), Offset(w, it), 1f) }
            val slot = w / stacks.size
            val bw = slot * BAR_W
            val r = CornerRadius(2.dp.toPx())
            val focus = read.slot(stacks.size, 0f, w) ?: current
            stacks.forEachIndexed { i, parts ->
                var y = h
                val x = i * slot + (slot - bw) / 2
                val lit = current < 0 || i == focus
                parts.forEachIndexed { k, v ->
                    if (v <= 0f) return@forEachIndexed
                    val bh = (v * unitH).coerceAtLeast(1f)
                    y -= bh
                    val col = if (k == 0 && i == focus && current >= 0 && !st.glow) st.nowOf(colors[0]) else cols[k % cols.size]
                    val seg = Size(bw, bh - if (y > t0) 1f else 0f)
                    if (lit) trendGlow(st, Offset(x, y), seg, col, r)
                    drawRoundRect(if (lit) col else col.copy(alpha = ink.dim), Offset(x, y), seg, r)
                }
                labels.getOrNull(i)?.takeIf { it.isNotEmpty() }?.let { s ->
                    chartLabel(tm, s, x + bw / 2 - 5.dp.toPx(), h + 9.dp.toPx(), if (i == focus) st.now else c.textSecondary, bold = i == focus)
                }
            }
            if (line.isNotEmpty()) {
                val pts = line.mapIndexed { i, v -> Offset(i * slot + slot / 2, h - v * unitH) }
                pts.zipWithNext { a, b -> drawLine(st.now, a, b, 1.5f.dp.toPx(), StrokeCap.Round) }
                pts.forEach { drawCircle(st.now, 2.5f.dp.toPx(), it) }
            }
            if (focus >= 0 && !read.active) totals.getOrNull(focus)?.let { v ->
                chartLabel(tm, fmt(v), focus * slot + slot / 2 - 6.dp.toPx(), h - v * unitH - 8.dp.toPx(), st.now, bold = true)
            }
            read.slot(stacks.size, 0f, w)?.let { i ->
                chartTip(tm, Offset(i * slot + slot / 2, h - totals[i] * unitH), tip?.invoke(i) ?: (labels.getOrNull(i)?.takeIf { it.isNotEmpty() }?.let { "$it  " }.orEmpty() + fmt(totals[i]) + unit), st.now, st.now, c.background, t0, h)
            }
            chartLabel(tm, fmt(top) + unit, size.width, t0, c.textSecondary, right = true)
            chartLabel(tm, fmt(top / 2), size.width, mid, c.textSecondary, right = true)
            chartLabel(tm, "0", size.width, h, c.textSecondary, right = true)
        }
        if (legend.isNotEmpty()) {
            val sums = cols.indices.map { k -> stacks.sumOf { it.getOrElse(k) { 0f }.toDouble() }.toFloat() }
            val all = sums.sum().takeIf { it > 0f } ?: 1f
            TickLegend(legend.mapIndexed { k, name -> TickPart(sums.getOrElse(k) { 0f } / all, colors[k % colors.size], name) }, total = colors.size)
        }
    }
}

/**
 * 分段环: 一圈按 parts 依次画 (成功 / 失败 / 取消这种同一总量的几类), 段色经 [StillInk.part] (只有警告 / 严重色保留色相), 段间留小缝, 剩下的是空轨;
 * 中间放 content (多是 [BigNumber])。
 */
@Composable
fun RingMeter(parts: List<TickPart>, modifier: Modifier = Modifier, size: Dp = 72.dp, stroke: Dp = 6.dp, content: @Composable () -> Unit = {}) {
    val st = stillInk()
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(this.size.width - sw, this.size.height - sw)
            drawArc(st.track, 0f, FULL_DEG, false, tl, sz, style = Stroke(sw))
            val shown = parts.withIndex().filter { it.value.fraction > 0f }
            val gap = if (shown.size > 1) RING_GAP_DEG else 0f
            var at = TOP_DEG
            shown.forEach { (k, part) ->
                val sweep = (part.fraction.coerceIn(0f, 1f) * FULL_DEG - gap).coerceAtLeast(0.5f)
                val col = st.series(k, parts.size, part.color)
                glowArc(st, col, at, sweep, tl, sz, sw)
                drawArc(col, at, sweep, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Butt))
                at += sweep + gap
            }
        }
        content()
    }
}
