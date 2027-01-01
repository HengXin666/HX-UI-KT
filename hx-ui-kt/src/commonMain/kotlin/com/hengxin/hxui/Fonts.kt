// HX-UI: 字体。西文与数字用 Inter 或 Geist (都是 SIL OFL 1.1, 许可在 files/INTER-OFL.txt 与 files/GEIST-OFL.txt; 子集只留西文与常用符号, 每个字重 38-49K), 由 HxLook.font 选; 中文落到系统字体 (安卓 Noto Sans CJK 或厂商字体)。
package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hengxin.hxui.res.Res
import com.hengxin.hxui.res.geist_light
import com.hengxin.hxui.res.geist_medium
import com.hengxin.hxui.res.geist_regular
import com.hengxin.hxui.res.geist_semibold
import com.hengxin.hxui.res.inter_display_light
import com.hengxin.hxui.res.inter_display_medium
import com.hengxin.hxui.res.inter_medium
import com.hengxin.hxui.res.inter_regular
import com.hengxin.hxui.res.inter_semibold
import org.jetbrains.compose.resources.Font

/** 从这个字号起换 Inter Display: 字面更紧, 大标题与大数字不显得松散。 */
const val DISPLAY_SP = 22

/** 正文一套, 大字一套; 由字号自动选, 页面不直接挑字体。 */
@Immutable
data class AioaFonts(val text: FontFamily, val display: FontFamily) {
    fun of(sizeSp: Int): FontFamily = if (sizeSp >= DISPLAY_SP) display else text
}

val LocalFonts = staticCompositionLocalOf { AioaFonts(FontFamily.Default, FontFamily.Default) }

/** 按 [HxFontFace] 取一套字体; 默认 Inter。 */
@Composable
fun aioaFonts(face: HxFontFace = HxFontFace.Inter): AioaFonts = when (face) {
    HxFontFace.Inter -> interFonts()
    HxFontFace.Geist -> geistFonts()
}

/** Geist (Vercel, SIL OFL 1.1) 放了 Light / Regular / Medium / SemiBold 四档 (由可变字体按字重取出的静态字); 没有 Display 光学尺寸, 大字同样 Normal 取 Light。 */
@Composable
private fun geistFonts(): AioaFonts {
    val light = Font(Res.font.geist_light, FontWeight.Light)
    val regular = Font(Res.font.geist_regular, FontWeight.Normal)
    val medium = Font(Res.font.geist_medium, FontWeight.Medium)
    val semibold = Font(Res.font.geist_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.geist_semibold, FontWeight.Bold)
    val dNormal = Font(Res.font.geist_light, FontWeight.Normal)
    return AioaFonts(
        text = FontFamily(light, regular, medium, semibold, bold),
        display = FontFamily(light, dNormal, medium, semibold, bold),
    )
}

/** Inter 只放了 Regular / Medium / SemiBold 与 Display Light / Medium; 更粗的请求落到最近的一档。 */
@Composable
private fun interFonts(): AioaFonts {
    val regular = Font(Res.font.inter_regular, FontWeight.Normal)
    val medium = Font(Res.font.inter_medium, FontWeight.Medium)
    val semibold = Font(Res.font.inter_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.inter_semibold, FontWeight.Bold)
    val dLight = Font(Res.font.inter_display_light, FontWeight.Light)
    // 大字的常规字重也取 Light: 大数字细一点更清爽, 层级靠字号而不是笔画
    val dNormal = Font(Res.font.inter_display_light, FontWeight.Normal)
    val dMedium = Font(Res.font.inter_display_medium, FontWeight.Medium)
    val dSemi = Font(Res.font.inter_display_medium, FontWeight.SemiBold)
    val dBold = Font(Res.font.inter_display_medium, FontWeight.Bold)
    return AioaFonts(
        text = FontFamily(regular, medium, semibold, bold),
        display = FontFamily(dLight, dNormal, dMedium, dSemi, dBold),
    )
}
