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
    /** 线下渐隐面最浓处的透明度。 */
    const val FADE = 0.10f
    // 灰阶在面与主字色之间的位置: 历史柱, 历史线, 空轨, 小标签; 堆叠段由亮到暗
    internal const val HIST = 0.15f
    internal const val LINE = 0.61f
    internal const val TRACK = 0.07f
    internal const val LABEL = 0.35f
    internal val RAMP = floatArrayOf(LINE, 0.40f, 0.26f, HIST)
}

/** 读数在阈值上的位置: 正常不着色, 过 [Still.WARN] 警告, 过 [Still.CRIT] 严重; lowerIsWorse 为真时反过来 (电量, 可用率)。 */
fun stillToneOf(fraction: Float, lowerIsWorse: Boolean = false): DataTone =
    dataToneOf(fraction, if (lowerIsWorse) 1f - Still.WARN else Still.WARN, if (lowerIsWorse) 1f - Still.CRIT else Still.CRIT, lowerIsWorse).let { if (it == DataTone.Ok) DataTone.Neutral else it }

/**
 * 静的墨色: hist 历史柱, line 历史线与正常的条, now "现在" 那一点 / 一根, track 空轨, label 小灰标签, hair 发丝线;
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
    val warn: Color,
    val crit: Color,
    private val ramp: List<Color>,
    private val warns: Set<Color>,
    private val crits: Set<Color>,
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

    /** "现在" 的颜色: 给了语义色用它, 否则主字色。 */
    fun nowOf(c: Color): Color = of(c, now)

    /** 堆叠段与多系列的第 i 个: 语义色原样, 其余按灰阶由亮到暗。 */
    fun part(i: Int, c: Color = Color.Unspecified): Color = of(c, ramp[((i % ramp.size) + ramp.size) % ramp.size])

    /** 用量条的颜色: 正常是历史线灰, 过线换语义色。 */
    fun level(fraction: Float, lowerIsWorse: Boolean = false): Color = when (stillToneOf(fraction, lowerIsWorse)) {
        DataTone.Critical -> crit
        DataTone.Warn -> warn
        else -> line
    }

    /** 线下的渐隐面。 */
    fun fade(c: Color, top: Float, bottom: Float): Brush =
        Brush.verticalGradient(listOf(c.copy(alpha = Still.FADE), Color.Transparent), startY = top, endY = bottom)
}

private fun Color.isUnspecified(): Boolean = this == Color.Unspecified

/** 当前主题与底 (琉璃时是玻璃) 上的静墨色。 */
@Composable
fun stillInk(): StillInk {
    val c = Aioa.colors
    val ink = chartInk()
    val pal = chartPalette()
    val dark = Aioa.tokens.dark
    return remember(c, ink, pal, dark) {
        val base = c.surface
        fun gray(k: Float) = ink.fix(lerp(base, c.text, k))
        val warn = ink.fix(c.warning)
        val crit = ink.fix(c.danger)
        StillInk(
            hist = gray(Still.HIST), line = gray(Still.LINE), now = ink.text(c.text), track = ink.track,
            label = ink.text(lerp(base, c.text, Still.LABEL)), hair = ink.grid,
            warn = warn, crit = crit, ramp = Still.RAMP.map(::gray),
            warns = setOf(c.warning, warn, pal.warning, ink.text(c.warning)),
            crits = setOf(c.danger, crit, pal.danger, ink.text(c.danger)),
        )
    }
}
