// HX-UI: 无对应件。走势数字卡 (展板 v6 的 A / B): 替掉 "大数字 + 右边一根细灰线" 的数字块; 布局按 HxLook.stat, 线按 HxLook.chart / tint 画, 细纵轴按 HxLook.axis, 按住拖动或鼠标悬停读数 (跟点浮标), 数字变化逐位滚动
package com.hengxin.hxui

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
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

    /** 细纵轴: 刻度字 10sp 次字色 (三级字在卡面上对比不到 3:1, 看不清), 贴卡右边 12dp, 字底离发丝线 2dp; 最多 3 条刻度。 */
    const val Y_SP = 10f
    val Y_INSET = 12.dp
    val Y_GAP = 2.dp
    const val Y_MAX_TICKS = 3


    /** 读数浮标: 11sp, 左右 8 / 上下 3dp 的胶囊, 离点 10dp, 离卡边至少 6dp。 */
    const val TAG_SP = 11f
    val TAG_LIFT = 10.dp
    val TAG_EDGE = 6.dp
}

/**
 * 走势数字卡: 标签, 大数字 (+ 单位), 一句人话, 和一条铺满卡宽的走势。
 * - [StatLayout.Stacked] (A): 数字在左上, [side] (默认峰值 / 均值) 在右上, 走势铺满下半张卡, 底下 [axis] 时间轴 (如 "1 小时前", "30 分", "现在 36.4%")。
 * - [StatLayout.Backdrop] (B): 走势当整张卡的底, 数字压在左上, [range] (如 "近 1 小时") 是右上的胶囊。
 * 不给 layout 就按用户设置 ([LocalHxLook] 的 stat)。线按线条风格与颜色画; [color] 只认警告 / 严重色, [tone] 过线时给数字和线上语义色。
 * 按住或横拖读数 (桌面鼠标悬停即读): 竖线与点跟手, 点旁一个浮标写 "值 · 时刻" (夹在卡内), 大数字换成那一刻的值 (逐位滚动), 说明换成 [at] 给的时刻; 松手或移开回到现在。[pinned] 固定读第几个点 (截图用)。
 * [yAxis] (默认跟 [LocalHxLook] 的 axis) 画细纵轴: 2 到 3 条整刻度发丝线, 刻度字贴在卡内右边 (如 25% / 50%, 10k), [yFmt] 可自定刻度字。
 * [values], [value], [fmt] 必须同一个口径与单位 ([unit]): 大数字是百分比时走势也要先折成百分比, 否则按住读数会写出 "5000%" 一类的数。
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
    yAxis: Boolean = LocalHxLook.current.axis,
    yFmt: ((Float) -> String)? = null,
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
    val tm = rememberTextMeasurer()
    // 浮标淡入淡出按 HxMotion; 松手后用最后读过的点画完淡出
    var lastRead by remember { mutableStateOf(values.lastIndex) }
    if (active != null) lastRead = active.coerceIn(0, values.lastIndex)
    val tagAlpha by animateFloatAsState(if (active != null) 1f else 0f, hxSpec(if (active != null) HxMotion.fadeInFast() else HxMotion.fadeOutFast()), label = "statTag")
    val sideRows = side ?: listOf("峰值" to statUnitText(fmt(values.max()), unit), "均值" to statUnitText(fmt(values.average().toFloat()), unit))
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
    fun chart(mod: Modifier, lineTop: Dp, lineH: Dp, backdrop: Boolean) = Canvas(mod.onSizeChanged { widthPx = it.width.toFloat() }.then(touch)) {
        val lo0 = values.min()
        val hi0 = values.max()
        val pad = ((hi0 - lo0).takeIf { it > 0f } ?: 1f) * StatTrend.PAD_FRAC
        val lo = lo0 - pad
        val span = hi0 + pad - lo
        val w = size.width - StatTrend.END_INSET.toPx()
        val t = lineTop.toPx()
        val h = lineH.toPx()
        val pts = values.mapIndexed { i, v -> Offset(i * w / values.lastIndex, t + (1f - (v - lo) / span) * h) }
        val ticks = if (yAxis) statTicks(lo, lo + span) else emptyList()
        val tickY = { v: Float -> t + (1f - (v - lo) / span) * h }
        statGrid(ticks.map(tickY), st.hair, backdrop)
        val path = Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        val area = Path().apply { addPath(path); lineTo(pts.last().x, size.height); lineTo(0f, size.height); close() }
        drawPath(area, st.fade(line, pts.minOf { it.y }, size.height))
        trendLine(st, path, line)
        trendDot(st, pts.last(), dot)
        val step = if (ticks.size >= 2) ticks[1] - ticks[0] else 0f
        statYLabels(tm, ticks, tickY, yFmt ?: { statAxisFmt(it, unit, step) }, statAxisInk(c), c.surface, pts.last())
        active?.takeIf { it != values.lastIndex }?.let { i ->
            drawLine(st.now.copy(alpha = 0.5f), Offset(pts[i].x, t - 4.dp.toPx()), Offset(pts[i].x, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
            trendDot(st, pts[i], dot)
        }
        if (tagAlpha > 0f) {
            val i = lastRead.coerceIn(0, values.lastIndex)
            val text = listOfNotNull(statUnitText(fmt(values[i]), unit), at?.invoke(i)?.takeIf { it.isNotEmpty() }).joinToString(" · ")
            statTag(tm, pts[i], text, c.text, c.background, tagAlpha, if (backdrop) t else 0f)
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
            chart(Modifier.padding(top = 4.dp).fillMaxWidth().height(StatTrend.A_CHART), StatTrend.A_LINE_TOP, StatTrend.A_LINE_H, false)
            if (axis.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = StatTrend.PAD_X, end = StatTrend.PAD_X, top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                axis.forEach { StillText(it, c.textTertiary, StatTrend.AXIS_SP, lead = 1.3f) }
            }
        }
        StatLayout.Backdrop -> Box(card.height(StatTrend.B_HEIGHT)) {
            chart(Modifier.fillMaxSize(), StatTrend.B_LINE_TOP, StatTrend.B_LINE_H, true)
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

private val STAT_NICE = floatArrayOf(1f, 2f, 2.5f, 5f, 10f)

/**
 * 细纵轴的整刻度: 落在 (lo, hi) 里的 2 到 [StatTrend.Y_MAX_TICKS] 个, 步长取 1 / 2 / 2.5 / 5 x 10^n;
 * 值域太窄凑不出两个时只给一个 (居中那个整数)。
 */
fun statTicks(lo: Float, hi: Float, max: Int = StatTrend.Y_MAX_TICKS): List<Float> {
    if (!(hi > lo) || !lo.isFinite() || !hi.isFinite()) return emptyList()
    val raw = (hi - lo) / (max + 1)
    val mag = 10f.pow(floor(log10(raw)))
    for (m in listOf(mag, mag * 10f)) for (k in STAT_NICE) {
        val step = k * m
        if (step < raw) continue
        val first = ceil(lo / step + 1e-4f) * step
        val ticks = generateSequence(first) { it + step }.takeWhile { it < hi - step * 1e-4f }.map { snap(it, step) }.toList()
        if (ticks.size in 2..max) return ticks
        if (ticks.size < 2) return ticks
    }
    return emptyList()
}

// 0.1 + 0.2 这类浮点误差收回到步长的整数倍
private fun snap(v: Float, step: Float): Float = ((v / step).roundToInt() * step).let { if (abs(it) < step * 1e-3f) 0f else it }

/** 缩写数: 千以上写 k / M (10k, 1.5M), 其余一位小数 (整数不带 ".0")。 */
fun statCompact(v: Float): String {
    val a = abs(v)
    return when {
        a >= 1_000_000f -> trendFmt(v / 1_000_000f) + "M"
        a >= 1_000f -> trendFmt(v / 1_000f) + "k"
        else -> trendFmt(v)
    }
}

/**
 * 刻度字: [statCompact]; 给了刻度步长 [step] 且小于 1 时按步长取小数位 (步长 0.002 写 1.522, 不会三条都写成 1.5);
 * 符号单位与短西文单位 (%, °C, ms) 紧跟在数后, 中文和长单位不写 (数字旁与说明里有)。
 */
fun statAxisFmt(v: Float, unit: String = "", step: Float = 0f): String {
    val u = unit.trim()
    val d = stepDecimals(step)
    val num = if (d > 1 && abs(v) < 1_000f) fixed(v, d) else statCompact(v)
    return if (u.isNotEmpty() && u.length <= 2 && u.none { it.code > 0x2FF && it != '°' && it != '‰' }) num + u else num
}

private const val MAX_DECIMALS = 4

/** 步长要几位小数才写得出 (0.5 -> 1, 0.25 -> 2, 0.002 -> 3); 步长不小于 1 或没给时 0。 */
internal fun stepDecimals(step: Float): Int {
    if (!(step > 0f) || step >= 1f) return 0
    var d = 0
    var x = step
    while (d < MAX_DECIMALS && abs(x - x.roundToInt()) > 1e-3f * maxOf(1f, x)) { x *= 10f; d++ }
    return d
}

// 定点 d 位小数 (common 里没有 String.format)
private fun fixed(v: Float, d: Int): String {
    val p = 10f.pow(d)
    val n = abs((v * p).roundToInt())
    val sign = if (v < 0f && n > 0) "-" else ""
    val int = n / p.toInt()
    val frac = (n % p.toInt()).toString().padStart(d, '0')
    return "$sign$int.$frac"
}

/** 数 + 单位写成一串 (浮标, 峰值 / 均值): % ° ‰ 紧跟, 其余单位隔一个空格 ("3.2k 请求", "12.5 GB-s")。 */
fun statUnitText(num: String, unit: String): String {
    val u = unit.trim()
    return when {
        u.isEmpty() -> num
        u[0] == '%' || u[0] == '°' || u[0] == '‰' -> num + u
        else -> "$num $u"
    }
}

/** 刻度字对卡面的最低对比 (10sp 小字, 按 WCAG 正文 4.5:1)。 */
const val STAT_AXIS_CONTRAST = 4.5f

/** 纵轴刻度字色: 次字色 (三级字只有约 2.4 到 3:1); 皮肤的次字色对卡面不到 [STAT_AXIS_CONTRAST] 时往主字色靠, 到够为止。 */
fun statAxisInk(c: AioaColors): Color {
    val bg = c.surface
    for (k in 0..10) {
        val ink = lerp(c.textSecondary, c.text, k / 10f).compositeOver(bg)
        if (contrastOf(ink, bg) >= STAT_AXIS_CONTRAST) return ink
    }
    return c.text
}

/** 纵轴的发丝横线, 铺满卡宽, 画在走势下面; backdrop (B) 从左往右渐显, 左上压着数字与说明的那段不画线。 */
private fun DrawScope.statGrid(ys: List<Float>, hair: Color, backdrop: Boolean) = ys.forEach { ly ->
    if (backdrop) drawLine(Brush.horizontalGradient(0.35f to Color.Transparent, 0.6f to hair), Offset(0f, ly), Offset(size.width, ly), 1f)
    else drawLine(hair, Offset(0f, ly), Offset(size.width, ly), 1f)
}

/**
 * 刻度字: 贴卡右边, 坐在各自发丝线上方, 画在走势之上, 字形描一圈卡面色 (走势穿过时字仍清楚);
 * 线右端的 "现在" 点挡住字时字往左让开点。
 * 只量一次, 描边与填字都显式给 drawStyle: 安卓上同一串字的排版结果共用一支画笔 (TextMeasurer 缓存不分颜色与画法),
 * 填字不给画法时 `setDrawStyle(null)` 什么都不做, 沿用上一次的描边, 字就画成一团粗描边 (HX-AIOA#2642); 桌面把 null 当填充, 截图看不出。
 */
private fun DrawScope.statYLabels(tm: TextMeasurer, ticks: List<Float>, y: (Float) -> Float, label: (Float) -> String, ink: Color, surface: Color, end: Offset) {
    val style = TextStyle(color = ink, fontSize = StatTrend.Y_SP.sp, fontFeatureSettings = "tnum")
    val gap = StatTrend.Y_GAP.toPx()
    val right = size.width - StatTrend.Y_INSET.toPx()
    val clear = 8.dp.toPx()
    val halo = 3.dp.toPx()
    ticks.forEach { v ->
        val ly = y(v)
        val t = tm.measure(label(v), style)
        var x = right - t.size.width
        val top = ly - gap - t.size.height
        if (end.x > x - clear && end.y > top - clear && end.y < ly + clear) x = end.x - clear * 2 - t.size.width
        // 字形描一圈卡面色 (不是方块), 走势穿过时字仍清楚, 又看不出底板
        drawText(t, color = surface, topLeft = Offset(x, top), drawStyle = Stroke(halo, join = StrokeJoin.Round))
        drawText(t, topLeft = Offset(x, top), drawStyle = Fill)
    }
}

/** 读数浮标: 主字色胶囊底色字, 在点上方 [StatTrend.TAG_LIFT], 顶不下 (或会压到 minTop 以上的数字区, B) 就放到点下方; 左右夹在卡内。 */
private fun DrawScope.statTag(tm: TextMeasurer, at: Offset, text: String, ink: Color, onInk: Color, alpha: Float, minTop: Float) {
    val t = tm.measure(text, TextStyle(color = onInk, fontSize = StatTrend.TAG_SP.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"))
    val padX = 8.dp.toPx()
    val padY = 3.dp.toPx()
    val bw = t.size.width + padX * 2
    val bh = t.size.height + padY * 2
    val edge = StatTrend.TAG_EDGE.toPx()
    val lift = StatTrend.TAG_LIFT.toPx()
    val bx = (at.x - bw / 2).coerceIn(edge, (size.width - bw - edge).coerceAtLeast(edge))
    val above = at.y - lift - bh
    val by = (if (above >= maxOf(edge, minTop)) above else at.y + lift).coerceIn(0f, (size.height - bh).coerceAtLeast(0f))
    drawRoundRect(ink.copy(alpha = ink.alpha * alpha), Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2))
    drawText(t, topLeft = Offset(bx + padX, by + padY), alpha = alpha, drawStyle = Fill)
}
