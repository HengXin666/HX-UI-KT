// HX-UI: 无对应件。"静" 皮肤 (HX-AIOA 新稿 v4 深色 / v3 浅色): 中性阶近黑与暖白, 发丝边, 主字色当主按钮, 朱色只给 "需要你" 与严重
package com.hengxin.hxui

import androidx.compose.ui.graphics.Color

/** 静的中性阶与语义色, 深浅各一套; 色值照新稿的 CSS 变量 (bg / surf / surf2 / fill / ink / ink2 / ink3 / line / warn / crit / ok)。 */
object StillTone {
    object Dark {
        val bg = Color(0xFF121315)
        val surf = Color(0xFF1B1C1F)
        val surf2 = Color(0xFF232427)
        val fill = Color(0xFF2A2B2F)
        val ink = Color(0xFFEDEDEB)
        val ink2 = Color(0xFF9B9CA0)
        val ink3 = Color(0xFF64656A)
        val line = Color(0x12EDEDEB)
        val warn = Color(0xFFE5A73B)
        val crit = Color(0xFFF2603F)
        val ok = Color(0xFF55B880)
    }

    object Light {
        val bg = Color(0xFFF6F6F4)
        val surf = Color(0xFFFFFFFF)
        val surf2 = Color(0xFFEDEDEA)
        val fill = Color(0xFFE4E4E0)
        val ink = Color(0xFF17181A)
        val ink2 = Color(0xFF6B6C70)
        val ink3 = Color(0xFFA3A4A8)
        val line = Color(0x1217181A)
        val warn = Color(0xFFC9861A)
        val crit = Color(0xFFE5482A)
        val ok = Color(0xFF2F9A5E)
    }
}

private fun still(dark: Boolean): AioaColors {
    val d = dark
    val bg = if (d) StillTone.Dark.bg else StillTone.Light.bg
    val surf = if (d) StillTone.Dark.surf else StillTone.Light.surf
    val surf2 = if (d) StillTone.Dark.surf2 else StillTone.Light.surf2
    val fill = if (d) StillTone.Dark.fill else StillTone.Light.fill
    val ink = if (d) StillTone.Dark.ink else StillTone.Light.ink
    val ink2 = if (d) StillTone.Dark.ink2 else StillTone.Light.ink2
    val ink3 = if (d) StillTone.Dark.ink3 else StillTone.Light.ink3
    val line = if (d) StillTone.Dark.line else StillTone.Light.line
    val warn = if (d) StillTone.Dark.warn else StillTone.Light.warn
    val crit = if (d) StillTone.Dark.crit else StillTone.Light.crit
    val ok = if (d) StillTone.Dark.ok else StillTone.Light.ok
    return AioaColors(
        background = bg, surface = surf, surfaceAlt = surf2, border = line,
        text = ink, textSecondary = ink2, accent = ink, onAccent = bg,
        success = ok, warning = warn, danger = crit, info = ink2,
        chart1 = ink2, chart2 = ink2, chart3 = ink2, chart4 = ink2, chart5 = ink2,
        sidebar = bg, popover = surf, scrim = if (d) Color.Black else StillTone.Dark.bg, tertiary = crit, acrylic = surf2,
        primaryContainer = fill, onPrimaryContainer = ink, textTertiary = ink3, surfaceHigh = fill,
        secondaryContainer = fill, onSecondaryContainer = ink, tertiaryContainer = crit.copy(alpha = if (d) 0.16f else 0.10f), onTertiaryContainer = ink,
        successText = ok, warningText = warn, hairline = line, glow = 0f,
    )
}

/**
 * 静皮肤: `HxTheme(Appearance(dark = true), overrides = HxStillSkin)`。灰阶为主, 主按钮是主字色实心胶囊, 次按钮是次面胶囊;
 * 数据件 (Still.kt) 在这套皮上的灰阶与新稿逐值一致: 历史柱 hist, 历史线 = 次字, 空轨 = fill, 小标签 = 三级字。
 */
val HxStillSkin = HxSkin(light = still(false), dark = still(true))
