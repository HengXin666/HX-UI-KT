package com.hengxin.hxui

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// 荧光外观下数据记号要着色 (主人 2027-01-02: 手机上只有折线发光, 条 / 柱 / 泳道 / 热力格 / 环都是灰的)。
// 荧光: 用量条, 单段占比, 环, 热力格走线色; 堆叠段, 多系列, 泳道走分类色; 过线仍是警告 / 严重色。平: 同原来的灰阶, 一个颜色都不变。
class GlowMarksTest {
    private val cases = listOf("HxUiSkin" to HxUiSkin, "HxStillSkin" to HxStillSkin).flatMap { (name, skin) ->
        listOf(false, true).map { dark -> "$name dark=$dark" to tokensOf(Appearance(dark = dark), skin) }
    }

    private fun ink(t: AioaTokens, chart: ChartStyle): StillInk {
        val c = t.colors
        val ci = ChartInk(c.text.copy(alpha = 0.08f), c.text.copy(alpha = 0.1f), 0.4f, emptyList())
        return stillInkOf(c, ci, chartPaletteOf(c, t.dark), t.dark, false, HxLook(chart = chart))
    }

    private fun chroma(c: Color): Float {
        val hi = max(c.red, max(c.green, c.blue))
        val lo = min(c.red, min(c.green, c.blue))
        return if (hi <= 0f) 0f else (hi - lo) / hi
    }

    @Test
    fun glowMarksCarryColour() {
        for ((name, t) in cases) {
            val st = ink(t, ChartStyle.Glow)
            val pal = chartPaletteOf(t.colors, t.dark)
            assertEquals(st.trend, st.level(0.3f), "$name 正常用量条是线色")
            assertEquals(st.trend, st.mark(), "$name 记号是线色")
            assertEquals(st.trend, st.series(0, 1), "$name 单段占比是线色")
            assertEquals(pal.hues.take(3), (0..2).map { st.series(it, 3) }, "$name 多段按分类色")
            assertEquals(pal.hues.take(3), (0..2).map { st.laneOf(it) }, "$name 泳道按分类色")
            for (c in listOf(st.level(0.3f), st.laneOf(0), st.part(1), st.heat(4, pal), st.barHist.copy(alpha = 1f)))
                assertTrue(chroma(c) > 0.2f, "$name 荧光记号有色相: $c")
            assertEquals(st.crit, st.level(0.95f), "$name 过线仍是严重色")
            assertEquals(st.warn, st.level(0.85f), "$name 过线仍是警告色")
            assertEquals(st.crit, st.series(0, 3, t.colors.danger), "$name 语义段原样")
            assertEquals(pal.heatOf(0), st.heat(0, pal), "$name 空格不着色")
        }
    }

    @Test
    fun plainStaysGrey() {
        for ((name, t) in cases) {
            val st = ink(t, ChartStyle.Plain)
            val pal = chartPaletteOf(t.colors, t.dark)
            assertEquals(st.line, st.level(0.3f), name)
            assertEquals(st.lane, st.laneOf(2), name)
            assertEquals(st.hist, st.barHist, name)
            assertEquals(st.line, st.barFocus, name)
            assertEquals(st.part(0), st.series(0, 1), name)
            assertEquals((0..4).map(pal::heatOf), (0..4).map { st.heat(it, pal) }, name)
            assertNotEquals(pal.hues[0], st.part(0), name)
        }
    }
}
