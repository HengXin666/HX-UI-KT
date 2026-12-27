package com.hengxin.hxui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntRect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// 头像选 GIF 裁成动图 (#11): 旋转过不交矩形也不保留动画; 只有要了动画, 有原文件的 GIF 才走动图
class KitCutTest {
    private val rect = IntRect(10, 20, 110, 120)

    @Test
    fun 摆正时交出矩形() {
        val cut = kitCutOf(ImageBitmap(100, 100), rect, upright = true, animate = true)
        assertEquals(rect, cut.rect)
        assertTrue(cut.animate)
    }

    @Test
    fun 旋转过不交矩形不保留动画() {
        val cut = kitCutOf(ImageBitmap(100, 100), rect, upright = false, animate = true)
        assertNull(cut.rect)
        assertFalse(cut.animate)
    }

    @Test
    fun 开关的字() {
        assertEquals("保留动画", kitAnimLabel(keep = true, upright = true))
        assertEquals("存成静图", kitAnimLabel(keep = false, upright = true))
        assertEquals("旋转后存成静图", kitAnimLabel(keep = true, upright = false))
    }

    @Test
    fun 只有要动画的GIF走动图() {
        val raw = byteArrayOf(1)
        assertTrue(kitWantsAnimated(KitPickOptions(KitCrop.Avatar, animated = true), KIT_GIF, raw))
        assertFalse(kitWantsAnimated(KitPickOptions(KitCrop.Avatar), KIT_GIF, raw))
        assertFalse(kitWantsAnimated(KitPickOptions(KitCrop.Avatar, animated = true), "image/png", raw))
        assertFalse(kitWantsAnimated(KitPickOptions(KitCrop.Avatar, animated = true), KIT_GIF, null))
    }
}
