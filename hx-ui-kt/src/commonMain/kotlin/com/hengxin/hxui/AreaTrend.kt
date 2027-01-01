// HX-UI: AreaTrend (@hx/ui/data)。多系列共用一条时间轴的走势, 值为空的格断开不补, 参考线叠层; 画法按静 (历史灰, 末端 "现在" 点, 按住读数)
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val Y_TICKS = 4
private const val X_TICKS = 5
private const val LABEL_SP = 11
private val AXIS_GAP = 4.dp

/** 一个系列: values 与 labels 一一对应, null 是这一格没有数据; color 只认警告 / 严重色, 其余按灰阶 (同图第 i 个系列由亮到暗)。 */
data class AreaSeries(val label: String, val values: List<Float?>, val color: Color = Color.Unspecified)

/**
 * 面积走势: 固定 0 到 top 的纵轴 (五档发丝刻度), 横轴均匀取 5 个时刻; 每个系列连续有值的一段是一条线 + 极淡渐隐面, 单独一点画小圆;
 * 第一个系列是历史线灰, 之后的按灰阶变暗; 每个系列最后一个有值的点是 "现在" 点。refs 是虚线参考线 (80% / 90%, 核数), 标签写在线右端, 两条挨近时一上一下。
 * 按住横拖读数: 竖线与气泡里写这一刻每个系列的值。
 */
@Composable
fun AreaTrend(
    labels: List<String>,
    series: List<AreaSeries>,
    top: Float,
    modifier: Modifier = Modifier,
    refs: List<ChartRef> = emptyList(),
    fmt: (Float) -> String = { it.toString() },
    height: Dp = 150.dp,
) {
    val n = labels.size
    if (n < 2 || top <= 0f) return
    val c = Aioa.colors
    val st = stillInk()
    val tm = rememberTextMeasurer()
    val (read, touch) = rememberChartRead(labels)
    val small = TextStyle(color = c.textTertiary, fontSize = LABEL_SP.sp, fontFeatureSettings = "tnum")
    val tones = series.mapIndexed { i, s -> if (i == 0) st.trendOf(s.color) else st.part(i - 1, s.color) }
    Canvas(modifier.fillMaxWidth().height(height).then(touch)) {
        val widest = (0..Y_TICKS).maxOf { tm.measure(fmt(top * it / Y_TICKS), small).size.width }
        val left = widest + AXIS_GAP.toPx()
        val xh = tm.measure("00:00", small).size.height
        val t0 = SPARK_BAND.toPx()
        val bottom = size.height - xh - AXIS_GAP.toPx()
        val w = size.width - left
        fun x(i: Int) = left + i * w / (n - 1)
        fun y(v: Float) = bottom - (v.coerceIn(0f, top) / top) * (bottom - t0)
        for (k in 0..Y_TICKS) {
            val v = top * k / Y_TICKS
            drawLine(st.hair, Offset(left, y(v)), Offset(size.width, y(v)), 1f)
            val t = tm.measure(fmt(v), small)
            drawText(t, topLeft = Offset(left - AXIS_GAP.toPx() - t.size.width, y(v) - t.size.height / 2))
        }
        for (k in 0 until X_TICKS) {
            val i = k * (n - 1) / (X_TICKS - 1)
            val t = tm.measure(labels[i], small)
            drawText(t, topLeft = Offset((x(i) - t.size.width / 2).coerceIn(left, size.width - t.size.width), bottom + AXIS_GAP.toPx()))
        }
        series.forEachIndexed { si, s ->
            val tone = tones[si]
            var run = mutableListOf<Offset>()
            fun flush() {
                if (run.size == 1) drawCircle(tone, 1.5.dp.toPx(), run[0])
                if (run.size > 1) {
                    val line = Path().apply { run.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
                    val area = Path().apply { addPath(line); lineTo(run.last().x, bottom); lineTo(run.first().x, bottom); close() }
                    drawPath(area, st.fade(tone, t0, bottom))
                    if (si == 0) trendLine(st, line, tone) else drawPath(line, tone, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                run = mutableListOf()
            }
            s.values.forEachIndexed { i, v -> if (v == null || !v.isFinite()) flush() else run += Offset(x(i), y(v)) }
            flush()
            s.values.indexOfLast { it != null && it.isFinite() }.takeIf { it >= 0 }?.let { i -> Offset(x(i), y(s.values[i]!!)).let { at -> if (si == 0) trendDot(st, at, st.nowOf(s.color)) else nowDot(at, tone) } }
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        refs.filter { it.value <= top }.forEachIndexed { i, r ->
            val col = st.of(r.color, c.textTertiary)
            val ry = y(r.value)
            drawLine(col, Offset(left, ry), Offset(size.width, ry), 1.dp.toPx(), pathEffect = dash)
            val t = tm.measure(r.label, small.copy(color = col))
            val below = i % 2 == 1 && refs.size > 1
            val ty = if (below) ry + 1.dp.toPx() else ry - t.size.height - 1.dp.toPx()
            drawText(t, topLeft = Offset(size.width - t.size.width - 2.dp.toPx(), ty.coerceIn(0f, bottom - t.size.height)))
        }
        read.point(n, left, w)?.let { i ->
            val vals = series.mapNotNull { s -> s.values.getOrNull(i)?.let { v -> "${if (series.size > 1) s.label + " " else ""}${fmt(v)}" } }
            val at = series.firstNotNullOfOrNull { s -> s.values.getOrNull(i)?.let { Offset(x(i), y(it)) } } ?: Offset(x(i), bottom)
            chartTip(tm, at, (listOf(labels[i]) + vals).joinToString("  "), st.now, st.now, c.background, t0, bottom)
        }
    }
}
