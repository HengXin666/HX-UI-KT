// HX-UI: 无对应件。走势数字卡 (展板 v6 的 A / B): 替掉 "大数字 + 右边一根细灰线" 的数字块; 布局按 HxLook.stat, 线按 HxLook.chart / tint 画, 按住拖动读数, 数字变化逐位滚动
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** 走势数字卡的尺寸 (展板 v6 CSS px = dp)。 */
object StatTrend {
    val RADIUS = 20.dp
    val PAD_X = 20.dp
    val PAD_TOP = 18.dp
    val PAD_BOTTOM = 14.dp
    const val LABEL_SP = 13f
    const val NUMBER_SP = 52f
    const val UNIT_SP = 20f
    const val SIDE_SP = 14f
    const val AXIS_SP = 11f
    /** 大数字字距 -1.5px / 52px。 */
    const val TRACKING = -0.029f

    /** A: 走势条高 118, 线在其中 12..104, 面铺到底。 */
    val A_CHART = 118.dp
    val A_LINE_TOP = 12.dp
    val A_LINE_H = 92.dp

    /** B: 整卡高 220, 线在 92..204, 面铺到卡底。 */
    val B_HEIGHT = 220.dp
    val B_LINE_TOP = 92.dp
    val B_LINE_H = 112.dp

    /** 线右端 (现在点) 离卡边 8dp, 光晕大半留在卡里。 */
    val END_INSET = 8.dp

    /** 纵轴上下各留值域的 18% (展板 v6: 值域 ±4), 线不贴顶贴底。 */
    const val PAD_FRAC = 0.18f
}

/**
 * 走势数字卡: 标签, 大数字 (+ 单位), 一句人话, 和一条铺满卡宽的走势。
 * - [StatLayout.Stacked] (A): 数字在左上, [side] (默认峰值 / 均值) 在右上, 走势铺满下半张卡, 底下 [axis] 时间轴 (如 "1 小时前", "30 分", "现在 36.4%")。
 * - [StatLayout.Backdrop] (B): 走势当整张卡的底, 数字压在左上, [range] (如 "近 1 小时") 是右上的胶囊。
 * 不给 layout 就按用户设置 ([LocalHxLook] 的 stat)。线按线条风格与颜色画; [color] 只认警告 / 严重色, [tone] 过线时给数字和线上语义色。
 * 按住或横拖读数: 竖线与点跟手, 大数字换成那一刻的值 (逐位滚动), 说明换成 [at] 给的时刻; 松手回到现在。[pinned] 固定读第几个点 (截图用)。
 */
@Composable
fun StatTrendCard(
    values: List<Float>,
    value: String,
    modifier: Modifier = Modifier,
    label: String = "",
    unit: String = "",
    caption: String = "",
    layout: StatLayout = LocalHxLook.current.stat,
    axis: List<String> = emptyList(),
    range: String = "",
    side: List<Pair<String, String>>? = null,
    fmt: (Float) -> String = ::trendFmt,
    at: ((Int) -> String)? = null,
    color: Color = Color.Unspecified,
    tone: DataTone = DataTone.Neutral,
    pinned: Int? = null,
    onTap: (() -> Unit)? = null,
) {
    if (values.size < 2) return
    val c = Aioa.colors
    val st = stillInk()
    val semantic = when (tone) {
        DataTone.Critical -> st.crit
        DataTone.Warn -> st.warn
        else -> color
    }
    val line = st.trendOf(semantic)
    val dot = st.nowOf(semantic)
    val (read, touch) = rememberChartRead(values, onTap = onTap)
    var widthPx by remember { mutableStateOf(0f) }
    val inset = with(androidx.compose.ui.platform.LocalDensity.current) { StatTrend.END_INSET.toPx() }
    val active = if (widthPx > 0f) read.point(values.size, 0f, widthPx - inset, pinned) else null
    val shown = active?.let { fmt(values[it]) } ?: value
    val note = active?.let { at?.invoke(it) } ?: caption
    val sideRows = side ?: listOf("峰值" to fmt(values.max()) + unit.trim(), "均值" to fmt(values.average().toFloat()) + unit.trim())
    val num = tone.color()

    @Composable
    fun header(mod: Modifier) = Column(mod) {
        if (label.isNotEmpty()) StillText(label, c.textSecondary, StatTrend.LABEL_SP, lead = 1.3f)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            RollingNumber(shown, num, StatTrend.NUMBER_SP, weight = FontWeight.Medium, tracking = StatTrend.TRACKING)
            if (unit.isNotEmpty()) StillText(unit, c.textSecondary, StatTrend.UNIT_SP, Modifier.padding(start = 2.dp, bottom = 7.dp))
        }
        // 数字行实际排出来比字号高 (展板 line-height 1.05 + 字面下沉), 说明离数字 8.5dp 才与展板对齐
        if (note.isNotEmpty()) StillText(note, c.textTertiary, StatTrend.LABEL_SP, Modifier.padding(top = 8.5.dp), lead = 1.3f)
    }

    @Composable
    fun chart(mod: Modifier, lineTop: Dp, lineH: Dp) = Canvas(mod.onSizeChanged { widthPx = it.width.toFloat() }.then(touch)) {
        val lo0 = values.min()
        val hi0 = values.max()
        val pad = ((hi0 - lo0).takeIf { it > 0f } ?: 1f) * StatTrend.PAD_FRAC
        val lo = lo0 - pad
        val span = hi0 + pad - lo
        val w = size.width - StatTrend.END_INSET.toPx()
        val t = lineTop.toPx()
        val h = lineH.toPx()
        val pts = values.mapIndexed { i, v -> Offset(i * w / values.lastIndex, t + (1f - (v - lo) / span) * h) }
        val path = Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        val area = Path().apply { addPath(path); lineTo(pts.last().x, size.height); lineTo(0f, size.height); close() }
        drawPath(area, st.fade(line, pts.minOf { it.y }, size.height))
        trendLine(st, path, line)
        trendDot(st, pts.last(), dot)
        active?.takeIf { it != values.lastIndex }?.let { i ->
            drawLine(st.now.copy(alpha = 0.5f), Offset(pts[i].x, t - 4.dp.toPx()), Offset(pts[i].x, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
            trendDot(st, pts[i], dot)
        }
    }

    val card = modifier.fillMaxWidth().clip(RoundedCornerShape(StatTrend.RADIUS)).background(c.surface)
    when (layout) {
        StatLayout.Stacked -> Column(card.padding(top = StatTrend.PAD_TOP, bottom = StatTrend.PAD_BOTTOM)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = StatTrend.PAD_X), verticalAlignment = Alignment.Top) {
                header(Modifier.weight(1f))
                if (sideRows.isNotEmpty()) Column(horizontalAlignment = Alignment.End) {
                    sideRows.forEach { (k, v) ->
                        Row(Modifier.height((StatTrend.SIDE_SP * 1.8f).dp), verticalAlignment = Alignment.CenterVertically) {
                            StillText(k, c.textTertiary, StatTrend.LABEL_SP, Modifier.padding(end = 6.dp))
                            StillText(v, c.text, StatTrend.SIDE_SP)
                        }
                    }
                }
            }
            chart(Modifier.padding(top = 4.dp).fillMaxWidth().height(StatTrend.A_CHART), StatTrend.A_LINE_TOP, StatTrend.A_LINE_H)
            if (axis.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = StatTrend.PAD_X, end = StatTrend.PAD_X, top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                axis.forEach { StillText(it, c.textTertiary, StatTrend.AXIS_SP, lead = 1.3f) }
            }
        }
        StatLayout.Backdrop -> Box(card.height(StatTrend.B_HEIGHT)) {
            chart(Modifier.fillMaxSize(), StatTrend.B_LINE_TOP, StatTrend.B_LINE_H)
            header(Modifier.padding(start = StatTrend.PAD_X, top = StatTrend.PAD_TOP))
            if (range.isNotEmpty()) Box(
                Modifier.align(Alignment.TopEnd).padding(top = 16.5.dp, end = 16.dp).clip(RoundedCornerShape(99.dp))
                    .background(c.text.copy(alpha = 0.05f)).padding(horizontal = 10.dp, vertical = 4.5.dp),
            ) { StillText(range, c.textSecondary, 12f) }
        }
    }
}

/** 默认读数格式: 一位小数, 整数不带 ".0"。 */
fun trendFmt(v: Float): String {
    val r = kotlin.math.abs((v * 10f).roundToInt())
    val sign = if (v < 0f && r > 0) "-" else ""
    return if (r % 10 == 0) "$sign${r / 10}" else "$sign${r / 10}.${r % 10}"
}
