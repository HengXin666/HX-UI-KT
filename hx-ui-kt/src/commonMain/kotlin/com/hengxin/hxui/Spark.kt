// HX-UI: 无对应件。迷你火花线: 行尾或大读数旁看走向, 历史灰线 + 极淡渐隐面, 只有末端 "现在" 是主字色 (静)
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** 迷你走势的参考线: 值与名字 (如 "目标价 ¥900")。 */
data class SparkRef(val value: Float, val label: String? = null)

private const val SPARK_REF_ALPHA = 0.7f
private val SPARK_REF_SP = 10.sp

/**
 * 迷你火花线: 一条历史灰线 + 末端点 + 极淡渐隐面, 不画轴; accent 只认警告 / 严重色 (给末端点), 别的颜色按静的灰阶画; plain 只画线与末端点 (琉璃行里不加渐隐面)。
 * 给了 [tip] 可以读数 (#710, 同 Web KitSpark): 鼠标悬停, 手指按住或横向拖动出竖线, 放大的点与单行气泡, 松手消失; 气泡在图顶另留的一条 ([SPARK_BAND]) 里;
 * 竖着滑交给外层滚动; 没按住也没横拖就松手算点一下 ([onTap], 外层卡片的点击照常)。
 * [pinned] 固定读第几个点 (截图用)。[refs] 是参考线 (目标价等, 虚线), [lowAt] 标出最低点 (空心环), 给了 tip 时起点画空心。
 */
@Composable
fun MiniSpark(
    values: List<Float>,
    accent: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    height: Dp = 28.dp,
    plain: Boolean = false,
    tip: ((Int) -> String)? = null,
    pinned: Int? = null,
    onTap: (() -> Unit)? = null,
    refs: List<SparkRef> = emptyList(),
    lowAt: Int? = null,
) {
    if (values.size < 2) return
    val st = stillInk()
    val c = Aioa.colors
    val dot = st.nowOf(accent)
    val all = values + refs.map { it.value }
    val lo = all.min()
    val span = (all.max() - lo).takeIf { it > 0f } ?: 1f
    val tm = rememberTextMeasurer()
    val (read, touch) = rememberChartRead(values, on = tip != null, onTap = onTap)
    val band = if (tip != null) SPARK_BAND else 0.dp
    val refInk = c.textSecondary
    // 带名字的参考线在下半截就在图底多留一行写名字, 在上半截就在图顶留 (图加高, 曲线不压扁)
    val labelH = with(LocalDensity.current) { refs.mapNotNull { it.label }.maxOfOrNull { tm.measure(it, TextStyle(fontSize = SPARK_REF_SP)).size.height.toDp() + 1.dp } } ?: 0.dp
    val labelLo = if (refs.any { it.label != null && it.value <= lo + span / 2 }) labelH else 0.dp
    val labelHi = if (refs.any { it.label != null && it.value > lo + span / 2 }) labelH else 0.dp
    Canvas(modifier.height(height + band + labelLo + labelHi).then(touch)) {
        val top = band.toPx()
        // 上留 6dp 给 "现在" 点的外圈, 下留 4dp (新稿 spark: y = h - 4 - v * (h - 10))
        val padTop = 6.dp.toPx()
        val padBottom = 4.dp.toPx()
        val padHi = labelHi.toPx()
        val h = size.height - top - padTop - padBottom - labelLo.toPx() - padHi
        val dx = size.width / (values.size - 1)
        val yOf = { v: Float -> top + padTop + padHi + (1 - (v - lo) / span) * h }
        val pts = values.mapIndexed { i, v -> Offset(i * dx, yOf(v)) }
        refs.forEach { r ->
            val y = yOf(r.value)
            drawLine(refInk.copy(alpha = SPARK_REF_ALPHA), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
            r.label?.let { l ->
                // 名字放在曲线离得远的那一头, 曲线在线上方就写在线下, 反之写在线上 (同 Web)
                val t = tm.measure(l, TextStyle(fontSize = SPARK_REF_SP, color = refInk))
                val atEnd = abs(pts.first().y - y) <= abs(pts.last().y - y)
                val below = (if (atEnd) pts.last() else pts.first()).y < y && y + t.size.height + 1.dp.toPx() <= size.height
                drawText(t, topLeft = Offset(if (atEnd) size.width - t.size.width else 0f, if (below) y + 1.dp.toPx() else y - t.size.height - 1.dp.toPx()))
            }
        }
        val line = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
        if (!plain) drawPath(Path().apply { addPath(line); lineTo(pts.last().x, size.height); lineTo(0f, size.height); close() }, st.fade(st.now, top, size.height))
        drawPath(line, st.line, style = Stroke(1.5f.dp.toPx(), cap = StrokeCap.Round))
        if (tip != null) {
            drawCircle(c.background, 2.dp.toPx(), pts.first())
            drawCircle(st.line, 2.dp.toPx(), pts.first(), style = Stroke(1.25f.dp.toPx()))
        }
        lowAt?.takeIf { it in values.indices && it != values.lastIndex }?.let { drawCircle(st.line, 2.75f.dp.toPx(), pts[it], style = Stroke(1.25f.dp.toPx())) }
        nowDot(pts.last(), dot)
        val active = read.point(values.size, 0f, size.width, pinned)
        if (tip != null && active != null) chartTip(tm, pts[active], tip(active), if (active == values.lastIndex) dot else st.line, st.now, c.background, top)
    }
}
