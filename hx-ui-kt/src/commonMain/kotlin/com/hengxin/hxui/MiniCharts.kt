package com.hengxin.hxui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 总览用的图表与动效: 颜色只从 stillInk() / chartPalette() 取 (静, Still.kt), 不写死色值


/**
 * 当前明暗对应的 HX-UI 色板。chart1..5 换成图表调色板里补过对比度的色 (#142):
 * chart1 = 主色 (原 ink 皮肤是纯黑 / 纯白, 当系列色很怪), chart2 青, chart3 琥珀, chart4 品红, chart5 绿。
 * 新代码直接用 chartPalette() 按语义取。
 */
@Composable
fun hxPalette(): HxPalette {
    val base = if (Aioa.tokens.dark) HxUi.dark else HxUi.light
    val p = chartPalette()
    return remember(base, p) { base.copy(chart1 = p.primary, chart2 = p.teal, chart3 = p.amber, chart4 = p.accent, chart5 = p.green) }
}

/** 首次出现时 0 到 1 的进度 (减弱动效时直接是 1)。 */
@Composable
fun rememberReveal(delayMs: Int = 0, durationMs: Int = HxMotion.FADE_IN_MS): Float {
    val still = LocalReduceMotion.current
    val a = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(durationMs, delayMillis = delayMs, easing = HxMotion.easeOut)) }
    return a.value
}

/** 入场: 按 [HxMotion.staggerDelay] 错开 (只排前几项), 淡入并上移一小段。 */
fun Modifier.enter(index: Int): Modifier = composed {
    val p = rememberReveal(HxMotion.staggerDelay(index))
    graphicsLayer { alpha = p; translationY = (1f - p) * HxMotion.SMALL_DROP.toPx() }
}

/** 数字: 首帧直接是目标值, 之后变化时在 [HxMotion.FADE_IN_MS] 内滚过去 (减弱动效时直接跳)。 */
@Composable
fun CountUp(target: Int, sizeSp: Int, color: Color, modifier: Modifier = Modifier, suffix: String = "") {
    val v by animateIntAsState(target, hxSpec(tween(HxMotion.FADE_IN_MS, easing = HxMotion.easeOut)), label = "count")
    Text("$v$suffix", color, sizeSp, modifier, weight = FontWeight.Medium)
}

/** 在线小点: 一个实心圆点, 不呼吸 (静: 在线最多一个 6 到 8dp 的点)。 */
@Composable
fun LiveDot(color: Color, dot: Dp = Still.DOT) {
    Canvas(Modifier.size(dot)) { drawCircle(color, size.minDimension / 2) }
}

/** 面板: 不带内边距的卡 (内容自己排, 如横排的 Agent 块, 多台主机一张卡); 表面与圆角同 ListGroup, 一页只有一种卡。 */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.slab(RoundedCornerShape(AioaShape.container)), content = content)
}

private fun smooth(path: Path, pts: List<Offset>) {
    path.moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) {
        val a = pts[i - 1]
        val b = pts[i]
        val mid = (a.x + b.x) / 2
        path.cubicTo(mid, a.y, mid, b.y, b.x, b.y)
    }
}

/**
 * 面积图: 平滑的历史灰线 + 极淡渐隐面, 末端 "现在" 一个主字色点 (color 只认警告 / 严重色); grid 画三条发丝线;
 * 按住横拖读数 (tip 给第 i 个点的文字, 默认写数值)。
 */
@Composable
fun AreaChart(values: List<Float>, color: Color = Color.Unspecified, modifier: Modifier = Modifier, grid: Boolean = true, tip: ((Int) -> String)? = null) {
    if (values.size < 2) return
    val st = stillInk()
    val c = Aioa.colors
    val dot = st.nowOf(color)
    val tm = rememberTextMeasurer()
    val (read, touch) = rememberChartRead(values)
    Canvas(modifier.then(touch)) {
        val mx = values.max().takeIf { it > 0f } ?: 1f
        val top = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val h = size.height - top
        val pts = values.mapIndexed { i, v -> Offset(i * right / (values.size - 1), top + h - v / mx * h * 0.9f) }
        if (grid) for (k in 1..3) {
            val y = size.height * k / 4
            drawLine(st.hair, Offset(0f, y), Offset(size.width, y), 1f)
        }
        val stroke = Path().also { smooth(it, pts) }
        val fill = Path().also {
            smooth(it, pts)
            it.lineTo(pts.last().x, size.height)
            it.lineTo(0f, size.height)
            it.close()
        }
        drawPath(fill, st.fade(st.trend, top, size.height))
        trendLine(st, stroke, st.trend)
        trendDot(st, pts.last(), dot)
        read.point(values.size, 0f, right)?.let { i -> chartTip(tm, pts[i], tip?.invoke(i) ?: fmt(values[i]), if (i == values.lastIndex) dot else st.line, st.now, c.background, top) }
    }
}

/** 进度环 (图表, 不是按钮), 中间放内容; color 只认警告 / 严重色, 否则平时是历史线灰, 荧光时是线色带光晕。 */
@Composable
fun Ring(fraction: Float, color: Color = Color.Unspecified, modifier: Modifier = Modifier, stroke: Dp = 5.dp, content: @Composable () -> Unit = {}) {
    val st = stillInk()
    val tone = st.mark(color)
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), hxSpec(HxMotion.smooth()), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val o = Offset(s / 2, s / 2)
            val sz = Size(size.width - s, size.height - s)
            drawArc(st.track, 0f, 360f, false, o, sz, style = Stroke(s))
            glowArc(st, tone, -90f, 360f * f, o, sz, s)
            drawArc(tone, -90f, 360f * f, false, o, sz, style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

/** 热力格 (GitHub 贡献图那种): levels 每格 0..4, 按列填, 走空格到主字色的灰阶; highlight 那格 (今天) 描一圈主字色。 */
@Composable
fun Heatmap(levels: List<Int>, rows: Int, modifier: Modifier = Modifier, highlight: Int = -1) {
    val pal = chartPalette()
    val st = stillInk()
    val ring = st.now
    Canvas(modifier) {
        val cols = (levels.size + rows - 1) / rows
        val gap = 3.dp.toPx()
        val cell = minOf((size.width - gap * (cols - 1)) / cols, (size.height - gap * (rows - 1)) / rows)
        val r = CornerRadius(3.dp.toPx())
        levels.forEachIndexed { i, lv ->
            // 负数是对齐星期的补位格 (如按年看时上一年的几天), 留空不画
            if (lv < 0) return@forEachIndexed
            val at = Offset((i / rows) * (cell + gap), (i % rows) * (cell + gap))
            if (lv >= HEAT_GLOW_LEVEL) trendGlow(st, at, Size(cell, cell), st.heat(lv, pal), r)
            drawRoundRect(st.heat(lv, pal), at, Size(cell, cell), r)
            if (i == highlight) drawRoundRect(ring, at - Offset(1.5f, 1.5f), Size(cell + 3f, cell + 3f), r, style = Stroke(1.dp.toPx()))
        }
    }
}

/**
 * 用量条: 名称在左, 右边 "已用 / 总量 单位" (实际值; 百分比只说明程度, 说不清还剩多少), 下面是连续细条 ([Meter])。
 * 已用是主文字色, 总量是次要色, 两段按基线对齐; 条的颜色按占比过线才着色。
 */
@Composable
fun UsageBar(label: String, used: Float, total: Float, unit: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    val c = Aioa.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, c.textSecondary, 12, Modifier.alignByBaseline().weight(1f))
            Text(fmt(used), c.text, 13, Modifier.alignByBaseline(), weight = FontWeight.Medium)
            Text(" / ${fmt(total)} $unit", c.textSecondary, 12, Modifier.alignByBaseline())
        }
        Meter(if (total > 0f) (used / total).coerceIn(0f, 1f) else 0f, Modifier.fillMaxWidth(), strong = strong)
    }
}

/**
 * 占用条: 一根连续细条, 圆头, 空轨打底 (静); 正常平时是历史线灰, 荧光时是线色带光晕, 到 [Still.WARN] 警告, 到 [Still.CRIT] 严重, color 给了警告 / 严重色时用它;
 * strong 是重点条 (6dp, 否则 4dp); 数值变化时平滑过去。要给人看具体数时用 [UsageBar]。
 */
@Composable
fun Meter(fraction: Float, modifier: Modifier = Modifier, color: Color = Color.Unspecified, strong: Boolean = false, lowerIsWorse: Boolean = false) {
    val st = stillInk()
    val f = fraction.coerceIn(0f, 1f)
    val tone = if (color == Color.Unspecified) st.level(f, lowerIsWorse) else st.of(color, st.level(f, lowerIsWorse))
    val shown by animateFloatAsState(f, hxSpec(HxMotion.smooth()), label = "meter")
    Canvas(modifier.height(if (strong) Still.BAR_STRONG else Still.BAR)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(st.track, cornerRadius = r)
        if (shown > 0f) {
            val fill = Size((size.width * shown).coerceAtLeast(size.height), size.height)
            trendGlow(st, Offset.Zero, fill, tone, r)
            drawRoundRect(tone, size = fill, cornerRadius = r)
        }
    }
}
