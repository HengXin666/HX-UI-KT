// HX-UI: 无对应件。数据件的统一画法 "静": 历史中性灰, 现在主字色, 语义色只在过线时出现; 图表与用量件都从这里取色
package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** 静的尺寸与阈值: 用量到 [WARN] 是警告, 到 [CRIT] 是严重; 细条 4dp, 重点 6dp, 时间轴段 12dp。 */
object Still {
    const val WARN = 0.8f
    const val CRIT = 0.9f
    val BAR = 4.dp
    val BAR_STRONG = 6.dp
    val LANE = 12.dp
    val DOT = 7.dp
    /** 线下渐隐面最浓处的透明度 (新稿 #gfade 0.14)。 */
    const val FADE = 0.14f
    /** "现在" 点外圈的透明度 (新稿 r6 描边 0.25)。 */
    const val RING = 0.25f
    // 灰阶在面与主字色之间的位置: 历史柱 (#3B3D41), 时间轴段 (#5A5B60); 堆叠段由亮到暗 (#6A6B70 / #4A4B50 / #37383C)
    internal const val HIST = 0.15f
    internal const val LANE_K = 0.30f
    internal val RAMP = floatArrayOf(0.37f, 0.23f, 0.13f)
}

/** 读数在阈值上的位置: 正常不着色, 过 [Still.WARN] 警告, 过 [Still.CRIT] 严重; lowerIsWorse 为真时反过来 (电量, 可用率)。 */
fun stillToneOf(fraction: Float, lowerIsWorse: Boolean = false): DataTone =
    dataToneOf(fraction, if (lowerIsWorse) 1f - Still.WARN else Still.WARN, if (lowerIsWorse) 1f - Still.CRIT else Still.CRIT, lowerIsWorse).let { if (it == DataTone.Ok) DataTone.Neutral else it }

/**
 * 静的墨色: hist 历史柱, line 历史线与正常的条 (= 次字), now "现在" 那一点 / 一根 (= 主字), track 空轨, label 小灰标签 (= 三级字), lane 时间轴段, hair 发丝线;
 * warn / crit 只在过线时用。调用方传进图表的颜色经 [of] 过滤: 警告色与严重色照画, 其余一律按灰阶画。
 */
@Immutable
class StillInk(
    val hist: Color,
    val line: Color,
    val now: Color,
    val track: Color,
    val label: Color,
    val hair: Color,
    val lane: Color,
    val warn: Color,
    val crit: Color,
    private val ramp: List<Color>,
    private val warns: Set<Color>,
    private val crits: Set<Color>,
    /** 走势线的颜色: 荧光时是 [HxLook.tint] (对底补够对比度), 平时同 [line]。 */
    val trend: Color = line,
    /** 线条风格是荧光 ([ChartStyle.Glow])。 */
    val glow: Boolean = false,
    /** 深色底; 浅色底上光晕减弱, 不加白芯。 */
    val dark: Boolean = true,
) {
    fun isWarn(c: Color): Boolean = c in warns
    fun isCrit(c: Color): Boolean = c in crits

    /** 语义色原样, 其余换成 fallback (默认历史线灰)。 */
    fun of(c: Color, fallback: Color = line): Color = when {
        c.isUnspecified() -> fallback
        isCrit(c) -> crit
        isWarn(c) -> warn
        else -> fallback
    }

    /** "现在" 的颜色: 给了语义色用它, 否则主字色 (荧光时是线色)。 */
    fun nowOf(c: Color): Color = of(c, if (glow) trend else now)

    /** 走势线的颜色: 给了语义色用它, 否则 [trend]。 */
    fun trendOf(c: Color): Color = of(c, trend)

    /** 堆叠段与多系列的第 i 个: 语义色原样, 其余按灰阶由亮到暗。 */
    fun part(i: Int, c: Color = Color.Unspecified): Color = of(c, ramp[((i % ramp.size) + ramp.size) % ramp.size])

    /** 用量条的颜色: 正常是历史线灰, 过线换语义色。 */
    fun level(fraction: Float, lowerIsWorse: Boolean = false): Color = when (stillToneOf(fraction, lowerIsWorse)) {
        DataTone.Critical -> crit
        DataTone.Warn -> warn
        else -> line
    }

    /**
     * 线下的渐隐面: 灰线下面用主字色 (新稿 #gfade 是主字色 14%), 语义色线下面用它自己;
     * 荧光时贴线 28%, 60% 处 6%, 到底 0 (展板 v6), 浅色底减弱。
     */
    fun fade(c: Color, top: Float, bottom: Float): Brush {
        val base = if (c == line || c in ramp) now else c
        if (!glow || base == now && trend != now) return Brush.verticalGradient(listOf(base.copy(alpha = Still.FADE), Color.Transparent), startY = top, endY = bottom)
        val k = if (dark) 1f else ChartGlow.LIGHT
        return Brush.verticalGradient(
            0f to base.copy(alpha = ChartGlow.FILL_TOP * k), ChartGlow.FILL_MID_AT to base.copy(alpha = ChartGlow.FILL_MID * k), 1f to Color.Transparent,
            startY = top, endY = bottom,
        )
    }
}

private fun Color.isUnspecified(): Boolean = this == Color.Unspecified

/** 当前主题与底 (琉璃时是玻璃) 上的静墨色。 */
@Composable
fun stillInk(): StillInk {
    val c = Aioa.colors
    val ink = chartInk()
    val pal = chartPalette()
    val dark = Aioa.tokens.dark
    val glass = LocalLiuli.current
    val look = LocalHxLook.current
    return remember(c, ink, pal, dark, glass, look.chart, look.tint) {
        val base = c.surface
        fun gray(k: Float) = ink.fix(lerp(base, c.text, k))
        val warn = ink.fix(c.warning)
        val crit = ink.fix(c.danger)
        StillInk(
            hist = gray(Still.HIST), line = ink.fix(c.textSecondary), now = ink.text(c.text), track = if (glass) ink.track else c.surfaceHigh,
            label = ink.text(c.textTertiary), hair = if (c.hairline.alpha > 0f) c.hairline else ink.grid, lane = gray(Still.LANE_K),
            warn = warn, crit = crit, ramp = Still.RAMP.map(::gray),
            warns = setOf(c.warning, warn, pal.warning, ink.text(c.warning)),
            crits = setOf(c.danger, crit, pal.danger, ink.text(c.danger)),
            trend = when {
                look.chart == ChartStyle.Plain -> ink.fix(c.textSecondary)
                look.tint == Color.Unspecified -> ink.text(c.text)
                else -> ensureContrast(ink.fix(look.tint), listOf(c.background, c.surface), dark)
            },
            glow = look.chart == ChartStyle.Glow,
            dark = dark,
        )
    }
}

/** "现在" 点: 实心 3.2dp + 外圈 6dp 的淡描边 (新稿的 spark 末点)。 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.nowDot(at: androidx.compose.ui.geometry.Offset, color: Color) {
    drawCircle(color.copy(alpha = Still.RING), 6.dp.toPx(), at, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
    drawCircle(color, 3.2f.dp.toPx(), at)
}
