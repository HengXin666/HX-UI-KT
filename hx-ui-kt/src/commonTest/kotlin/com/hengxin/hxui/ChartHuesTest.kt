package com.hengxin.hxui

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// 分类色 hues (0.7.3): 静的 series 全是灰, 一张图里七八条系列 (GitHub 走势详细图) 只能靠图例认颜色时分不开;
// hues 取 HX-UI 分类色板降彩度, 两皮深浅都要: 对底 >= 3:1, 仍看得出是彩色, 两两色相拉开, 彩度比原色板低
private const val MIN_CHROMA = 0.04
private const val MIN_HUE_GAP = 30.0

class ChartHuesTest {
    private val cases = listOf("HxUiSkin" to HxUiSkin, "HxStillSkin" to HxStillSkin).flatMap { (name, skin) ->
        listOf(false, true).map { dark -> "$name dark=$dark" to tokensOf(Appearance(dark = dark), skin) }
    }

    private fun Color.hex(): String = "#" + listOf(red, green, blue).joinToString("") { (it * 255 + 0.5f).toInt().toString(16).padStart(2, '0') }
    private fun lch(c: Color) = HxSeed.hexOklch(c.hex())
    private fun gap(a: Double, b: Double) = min(abs(a - b), 360 - abs(a - b))

    @Test
    fun huesReadOnBothBackgrounds() {
        for ((name, t) in cases) {
            val h = chartPaletteOf(t.colors, t.dark).hues
            assertEquals(HxSeedTokens.CHART_PALETTE.size, h.size, name)
            for (c in h) for (bg in listOf(t.colors.background, t.colors.surface))
                assertTrue(contrastOf(c, bg) >= CHART_MIN_CONTRAST - 0.01f, "$name ${c.hex()} on ${bg.hex()} = ${contrastOf(c, bg)}")
        }
    }

    @Test
    fun huesStayColoredAndApart() {
        for ((name, t) in cases) {
            val h = chartPaletteOf(t.colors, t.dark).hues.map(::lch)
            println("$name hues: " + h.joinToString(" / ") { "L${(it[0] * 100).toInt()} C${(it[1] * 1000).toInt()} H${it[2].toInt()}" })
            h.forEachIndexed { i, x -> assertTrue(x[1] >= MIN_CHROMA, "$name hue $i chroma ${x[1]} reads as grey") }
            for (i in h.indices) for (j in i + 1..h.lastIndex)
                assertTrue(gap(h[i][2], h[j][2]) >= MIN_HUE_GAP, "$name hue $i / $j: ${h[i][2]} / ${h[j][2]}")
        }
    }

    @Test
    fun huesAreMutedAgainstTheHxUiPalette() {
        for ((name, t) in cases) {
            val h = chartPaletteOf(t.colors, t.dark).hues.map(::lch)
            HxSeedTokens.CHART_PALETTE.forEachIndexed { i, src -> assertTrue(h[i][1] <= src.c * CHART_HUE_MUTE + 0.01, "$name hue $i chroma ${h[i][1]} > ${src.c * CHART_HUE_MUTE}") }
        }
    }

    @Test
    fun hueCycles() {
        val p = chartPaletteOf(tokensOf(Appearance(dark = true), HxStillSkin).colors, true)
        assertEquals(p.hues[0], p.hue(p.hues.size))
        assertEquals(p.hues.last(), p.hue(-1))
    }
}
