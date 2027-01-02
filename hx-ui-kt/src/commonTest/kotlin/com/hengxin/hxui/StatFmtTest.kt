package com.hengxin.hxui

import androidx.compose.ui.graphics.compositeOver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// 走势卡的数与单位 (0.7.4): 纵轴刻度字曾是三级字 (B 再 x0.7), 卡面上只有约 1.8 到 3:1; 浮标与峰值把单位直接粘在数后 ("3.2k请求")。

class StatFmtTest {
    @Test
    fun axisInkReadableOnCard() {
        for ((name, skin) in listOf("HxUiSkin" to HxUiSkin, "HxStillSkin" to HxStillSkin)) for (dark in listOf(false, true)) {
            val c = tokensOf(Appearance(dark = dark), skin).colors
            val r = contrastOf(statAxisInk(c).compositeOver(c.surface), c.surface)
            assertTrue(r >= STAT_AXIS_CONTRAST, "$name dark=$dark 刻度字对比 $r")
        }
    }

    @Test
    fun compactThousands() {
        assertEquals("950", statCompact(950f))
        assertEquals("1k", statCompact(1_000f))
        assertEquals("16.8k", statCompact(16_765f))
        assertEquals("2.5M", statCompact(2_500_000f))
        assertEquals("-1.2k", statCompact(-1_200f))
    }

    @Test
    fun axisUnitOnlyForSymbols() {
        assertEquals("25%", statAxisFmt(25f, "%"))
        assertEquals("40°C", statAxisFmt(40f, "°C"))
        assertEquals("10k", statAxisFmt(10_000f, "次"))
        assertEquals("3.2k", statAxisFmt(3_200f, "请求"))
        assertEquals("120ms", statAxisFmt(120f, "ms"))
    }

    @Test
    fun narrowAxisKeepsTicksApart() {
        // 存量 1.5204% 到 1.5257%: 刻度 1.522 / 1.524 / 1.526, 一位小数会三条都写成 1.5%
        val ticks = statTicks(1.5195f, 1.5266f)
        val step = ticks[1] - ticks[0]
        val labels = ticks.map { statAxisFmt(it, "%", step) }
        assertEquals(labels.size, labels.toSet().size, "$labels")
        assertEquals("25%", statAxisFmt(25f, "%", 25f))
        assertEquals("2.5", statAxisFmt(2.5f, "", 2.5f))
        assertEquals("0.25", statAxisFmt(0.25f, "", 0.25f))
        assertEquals("12k", statAxisFmt(12_000f, "", 0.5f))
    }

    @Test
    fun unitTextSpacing() {
        assertEquals("12.5%", statUnitText("12.5", "%"))
        assertEquals("36°C", statUnitText("36", "°C"))
        assertEquals("3.2k 请求", statUnitText("3.2k", "请求"))
        assertEquals("774 GB-s", statUnitText("774", " GB-s"))
        assertEquals("8", statUnitText("8", ""))
    }
}
