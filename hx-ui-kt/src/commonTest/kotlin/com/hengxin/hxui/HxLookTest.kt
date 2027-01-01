package com.hengxin.hxui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HxLookTest {
    @Test
    fun encodeDecodeRoundTrip() {
        val looks = listOf(
            HxLook(),
            HxLook(HxFontFace.Geist, ChartStyle.Plain, HxTint.Violet, StatLayout.Backdrop),
            HxLook(tint = Color.Unspecified),
            HxLook(tint = Color(0xFF123456)),
            HxLook(axis = false),
        )
        for (l in looks) assertEquals(l, HxLook.decode(l.encode()))
    }

    @Test
    fun decodeFallsBackToDefaults() {
        assertEquals(HxLook(), HxLook.decode(null))
        assertEquals(HxLook(), HxLook.decode("font=Comic;chart=;tint=zz;junk"))
        assertEquals(HxLook(font = HxFontFace.Geist), HxLook.decode("font=Geist"))
        assertEquals(HxLook(), HxLook.decode("axis=maybe"))
        assertEquals(HxLook(axis = false), HxLook.decode("axis=off"))
    }

    @Test
    fun statTicksAreRoundAndFew() {
        assertEquals(listOf(20f, 40f), statTicks(17.6f, 50.6f))
        assertEquals(listOf(25f, 50f, 75f), statTicks(10f, 90f))
        assertEquals(listOf(10_000f, 15_000f, 20_000f), statTicks(6_000f, 24_000f))
        for ((lo, hi) in listOf(0f to 1f, 0.12f to 0.93f, 35.9f to 36.9f, -3f to 7f, 120f to 980f)) {
            val t = statTicks(lo, hi)
            assertTrue(t.size in 1..StatTrend.Y_MAX_TICKS, "$lo..$hi -> $t")
            assertTrue(t.all { it > lo && it < hi }, "$lo..$hi -> $t")
        }
    }

    @Test
    fun statAxisFormat() {
        assertEquals("25%", statAxisFmt(25f, "%"))
        assertEquals("10k", statAxisFmt(10_000f))
        assertEquals("1.5M", statAxisFmt(1_500_000f, " MB/s"))
        assertEquals("2.5GB", statAxisFmt(2.5f, " GB"))
        assertEquals("120ms", statAxisFmt(120f, "ms"))
    }

    @Test
    fun trendFormat() {
        assertEquals("36.4", trendFmt(36.4f))
        assertEquals("71", trendFmt(71f))
        assertEquals("-0.5", trendFmt(-0.5f))
        assertEquals("0", trendFmt(-0.01f))
    }
}
