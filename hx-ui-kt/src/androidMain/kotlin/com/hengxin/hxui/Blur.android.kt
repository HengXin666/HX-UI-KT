package com.hengxin.hxui

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint

// 安卓的 BlurMaskFilter 收半径, Skia 按 sigma = 0.57735 * r + 0.5 换算; 硬件加速下 API 28 起生效, 更早的系统只剩宽的淡描边
internal actual fun Paint.blur(sigmaPx: Float) {
    asFrameworkPaint().maskFilter = if (sigmaPx > 0f) BlurMaskFilter(((sigmaPx - 0.5f) / 0.57735f).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL) else null
}
