package com.hengxin.hxui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class HxLookTest {
    @Test
    fun encodeDecodeRoundTrip() {
        val looks = listOf(
            HxLook(),
            HxLook(HxFontFace.Geist, ChartStyle.Plain, HxTint.Violet, StatLayout.Backdrop),
            HxLook(tint = Color.Unspecified),
            HxLook(tint = Color(0xFF123456)),
        )
        for (l in looks) assertEquals(l, HxLook.decode(l.encode()))
    }

    @Test
    fun decodeFallsBackToDefaults() {
        assertEquals(HxLook(), HxLook.decode(null))
        assertEquals(HxLook(), HxLook.decode("font=Comic;chart=;tint=zz;junk"))
        assertEquals(HxLook(font = HxFontFace.Geist), HxLook.decode("font=Geist"))
    }

    @Test
    fun trendFormat() {
        assertEquals("36.4", trendFmt(36.4f))
        assertEquals("71", trendFmt(71f))
        assertEquals("-0.5", trendFmt(-0.5f))
        assertEquals("0", trendFmt(-0.01f))
    }
}
