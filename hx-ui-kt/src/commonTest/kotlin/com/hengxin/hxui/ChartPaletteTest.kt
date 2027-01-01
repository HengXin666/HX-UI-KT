package com.hengxin.hxui

import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

// 图表调色板的灰阶系列 (0.7.1): 补对比度后两档暗灰曾挤到同一条线上 (静深色 0.138 / 0.136, 默认皮约 0.26 / 0.25), 相邻系列分不开。
// 步长 0.04 与 ChartPalette.kt 的 CHART_MIN_STEP 同值; HX-AIOA ChartPaletteTest 要求 > 0.02
private const val STEP = 0.04f

class ChartPaletteTest {
    private val cases = listOf("HxUiSkin" to HxUiSkin, "HxStillSkin" to HxStillSkin).flatMap { (name, skin) ->
        listOf(false, true).map { dark -> "$name dark=$dark" to tokensOf(Appearance(dark = dark), skin) }
    }

    @Test
    fun seriesAreClearlyApartInLuminance() {
        for ((name, t) in cases) {
            val s = chartPaletteOf(t.colors, t.dark).series
            println("$name series luminance: ${s.joinToString(" / ") { ((it.luminance() * 1000).toInt() / 1000f).toString() }}")
            // 相邻的要分得开, 隔一个的也不能撞色 (四条线同图时按亮度认)
            for (i in s.indices) for (j in i + 1..s.lastIndex) {
                val d = abs(s[i].luminance() - s[j].luminance())
                assertTrue(d >= STEP - 0.001f, "$name series $i / $j: ${s[i].luminance()} / ${s[j].luminance()} (差 $d)")
            }
        }
    }

    @Test
    fun greyRampStepsAwayFromBackgroundMonotonically() {
        // 两档暗灰 (series 2, 3): 越靠前离底越远, 深色越亮, 浅色越暗
        for ((name, t) in cases) {
            val s = chartPaletteOf(t.colors, t.dark).series
            val far = s[2].luminance()
            val near = s[3].luminance()
            assertTrue(if (t.dark) far - near >= STEP - 0.001f else near - far >= STEP - 0.001f, "$name ramp $far / $near")
        }
    }

    @Test
    fun seriesKeepContrastAfterSpreading() {
        for ((name, t) in cases) {
            val p = chartPaletteOf(t.colors, t.dark)
            for (c in p.series) for (bg in listOf(t.colors.background, t.colors.surface))
                assertTrue(contrastOf(c, bg) >= CHART_MIN_CONTRAST - 0.01f, "$name $c on $bg = ${contrastOf(c, bg)}")
        }
    }
}
