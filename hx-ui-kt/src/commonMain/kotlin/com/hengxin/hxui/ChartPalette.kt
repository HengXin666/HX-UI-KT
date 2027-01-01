package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// 图表调色板 (#142): 色值全部来自当前主题令牌, 按静的规则只用灰阶与两个语义色 (Still.kt), 按底色把对比度补到 3:1 (WCAG 非文字图形)。不写任何色值。

/** 图形与底色的最低对比度。 */
const val CHART_MIN_CONTRAST = 3f
private const val FIX_STEP = 0.05f
private const val FIX_MAX = 0.6f

/** 热力格 1..4 级在空格色与主色之间的位置 (0 级是空格)。 */
private val HEAT_STOPS = floatArrayOf(0.34f, 0.56f, 0.78f, 1f)

/**
 * 一套图表色, 浅色深色各算一份。
 * primary 主系列; accent 第二系列; success / warning / danger 语义; neutral 次要 / 其他;
 * series 多系列按序取, 相邻两色色相拉开; heat 热力格单色阶 (0 = 空格, 1..4 = 主色由浅到深)。
 */
@Immutable
data class ChartPalette(
    val primary: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val neutral: Color,
    val teal: Color,
    val amber: Color,
    val green: Color,
    val series: List<Color>,
    val heat: List<Color>,
    val grid: Color,
    val axis: Color,
    val track: Color,
    val dark: Boolean,
) {
    /** 第 i 个系列的颜色, 超出时循环。 */
    fun of(i: Int): Color = series[((i % series.size) + series.size) % series.size]

    /** 热力格第 level 级 (0..4)。 */
    fun heatOf(level: Int): Color = heat[level.coerceIn(0, heat.lastIndex)]

    /** 柱子, 面积这类大块填充: 同色降透明度, 不另起颜色。 */
    fun fill(c: Color, strong: Boolean = false): Color = c.copy(alpha = if (strong) 0.85f else if (dark) 0.5f else 0.4f)
}

/** 当前主题下的图表调色板; 在琉璃里系列色对玻璃补到 3:1, 网格与空轨取 [chartInk]。 */
@Composable
fun chartPalette(): ChartPalette {
    val t = Aioa.tokens
    val ink = chartInk()
    val liuli = LocalLiuli.current
    return remember(t, ink, liuli) { chartPaletteOf(t.colors, t.dark).let { if (liuli) it.onGlass(ink) else it } }
}

/** 琉璃上的一套: 图形色经 [ChartInk.fix], 网格 / 空轨 / 热力格底换成玻璃墨色。 */
fun ChartPalette.onGlass(ink: ChartInk): ChartPalette {
    val p = ink.fix(primary)
    return copy(
        primary = p, accent = ink.fix(accent), success = ink.fix(success), warning = ink.fix(warning), danger = ink.fix(danger),
        neutral = ink.fix(neutral), teal = ink.fix(teal), amber = ink.fix(amber), green = ink.fix(green), series = series.map(ink::fix),
        heat = listOf(ink.track) + (1..HEAT_STOPS.size).map { heatTint(ink.track, ink.fix(heat.last()), it) }, grid = ink.grid, track = ink.track,
    )
}

/**
 * 由主题令牌算调色板, 按静的规则 (见 Still.kt): 系列与分类色一律灰阶 (历史线灰, 主字色, 两档暗灰), 正常 (success) 也是灰;
 * 只有 warning / danger 保留色相, 给过线时用。热力格是空格到主字色的灰阶。
 */
fun chartPaletteOf(c: AioaColors, dark: Boolean): ChartPalette {
    // 最不利的底: 浅色取更暗的那层 (卡片底), 深色取更亮的那层
    val bgs = listOf(c.background, c.surface)
    fun fix(x: Color) = ensureContrast(x, bgs, dark)
    val ramp = Still.RAMP.map { fix(lerp(c.surface, c.text, it)) }
    val primary = fix(c.textSecondary)
    val strong = fix(c.text)
    val warning = fix(c.warning)
    val danger = fix(c.danger)
    val neutral = fix(c.textSecondary)
    val track = c.surfaceAlt
    // 顺序: 历史线灰, 主字色, 两档暗灰 (亮度拉开, 相邻可分)
    val series = listOf(primary, strong, ramp[0], ramp[1])
    val heat = listOf(track) + (1..HEAT_STOPS.size).map { heatTint(track, c.text, it) }
    return ChartPalette(
        primary = primary, accent = strong, success = primary, warning = warning, danger = danger, neutral = neutral,
        teal = ramp[0], amber = ramp[0], green = ramp[1], series = series, heat = heat,
        grid = c.border, axis = c.textSecondary, track = track, dark = dark,
    )
}

/** 热力格第 level 级 (1..4) 的实色: 从空格色 base 往 color 按级混合, 不用透明度 (渐变底上也不串色, 深色下 1 级也比空格亮)。 */
fun heatTint(base: Color, color: Color, level: Int): Color =
    lerp(base, color, HEAT_STOPS[(level - 1).coerceIn(0, HEAT_STOPS.lastIndex)])

/** 两色对比度 (WCAG 相对亮度)。 */
fun contrastOf(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** 对比度不够时往远离底色的方向 (浅色变暗, 深色变亮) 一点点混, 色相不变。 */
fun ensureContrast(x: Color, bgs: List<Color>, dark: Boolean, min: Float = CHART_MIN_CONTRAST, maxMix: Float = FIX_MAX): Color {
    val toward = if (dark) Color.White else Color.Black
    var k = 0f
    var out = x
    while (bgs.minOf { contrastOf(out, it) } < min && k < maxMix) {
        k += FIX_STEP
        out = lerp(x, toward, k)
    }
    return out
}
