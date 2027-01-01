package com.hengxin.hxui

import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.skiaPaint
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter

internal actual fun Paint.blur(sigmaPx: Float) {
    skiaPaint.maskFilter = if (sigmaPx > 0f) MaskFilter.makeBlur(FilterBlurMode.NORMAL, sigmaPx) else null
}
