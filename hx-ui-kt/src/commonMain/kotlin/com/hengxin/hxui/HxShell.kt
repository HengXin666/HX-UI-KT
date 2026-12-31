// HX-UI 2.33 的窗口材质 (data-material) 与基准字号 (--hx-font-size): 和颜色 (皮肤 / seed) 正交的两条轴。
// 数值令牌由 tokens.json 的 material 段生成 (HxSeedTokens.MATERIALS); 外观页三档 (SHELL_LOOKS) 与字号档照 HX-UI src/hooks/material.ts,
// 有壁纸时才透的分支照 src/styles/material.css 的 :has([data-slot="shell-backdrop"]) (运行时条件, tokens.json 不导出)。
package com.hengxin.hxui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 五档材质, 名字同 HX-UI THEME_MATERIALS 与 HX-AIOA 主题文件的 material。 */
enum class HxMaterial(val key: String) {
    Flat("flat"), Paper("paper"), Glass("glass"), Relief("relief"), Solid("solid");

    companion object {
        fun of(key: String?): HxMaterial = entries.firstOrNull { it.key == key } ?: Flat
    }
}

/** 一档材质的数值令牌: 圆角, 内容面 (sheet) 与外壳的缝和圆角, 发丝边粗细, 三处模糊, 三层不透明度 (0..1), 噪点。 */
@Immutable
data class HxMaterialLevel(
    val radius: Dp,
    val sheetGap: Dp,
    val sheetRadius: Dp,
    val hairline: Dp,
    val blurSidebar: Dp,
    val blurSurface: Dp,
    val blurOverlay: Dp,
    val sheetAlpha: Float,
    val sidebarAlpha: Float,
    val shellAlpha: Float,
    val noise: Float,
)

/** 外观页三档 (HX-UI ShellLook): 平面 = flat 且缝为 0, 内容面取外壳底; 嵌板 = flat; 壁纸 = glass + 壁纸层。 */
enum class HxShellLook(val key: String, val label: String, val material: HxMaterial, val wallpaper: Boolean) {
    Flat("flat", "平面", HxMaterial.Flat, false),
    Inset("inset", "嵌板", HxMaterial.Flat, false),
    Wallpaper("wallpaper", "壁纸", HxMaterial.Glass, true);

    companion object {
        fun of(key: String?): HxShellLook = entries.firstOrNull { it.key == key } ?: Inset
    }
}

/**
 * 外壳最终的样子: 材质数值 (三档覆盖与壁纸分支已合进去) + 内容面是否取外壳底 (平面) + 是否画内容面描边 + 是否铺壁纸。
 * 组件按 Aioa.tokens.shell 取; 不读它的旧组件画面不变。
 */
@Immutable
data class HxShell(
    val look: HxShellLook,
    val material: HxMaterial,
    val level: HxMaterialLevel,
    val sheetOnCanvas: Boolean,
    val sheetEdge: Boolean,
    val wallpaper: Boolean,
) {
    companion object {
        /** 材质单独给时 (主题文件的 material) 用它, 不给就是三档自己的。 */
        fun of(look: HxShellLook, material: HxMaterial? = null, hasWallpaper: Boolean = look.wallpaper): HxShell {
            val m = material ?: look.material
            var lv = HxSeedTokens.MATERIALS.getValue(m)
            // material.css: glass / relief 只有铺了壁纸层才透 (没有壁纸时半透明只会发灰)
            if (hasWallpaper && m == HxMaterial.Glass) lv = lv.copy(sheetAlpha = 0.62f, sidebarAlpha = 0f, shellAlpha = 0f)
            if (hasWallpaper && m == HxMaterial.Relief) lv = lv.copy(sidebarAlpha = 0f, shellAlpha = 0f)
            // SHELL_LOOKS.flat: --hx-sheet-gap 0, --hx-sheet-radius 0, --hx-sheet-edge 透明, --hx-sheet-bg 外壳底
            val flat = look == HxShellLook.Flat
            if (flat) lv = lv.copy(sheetGap = 0.dp, sheetRadius = 0.dp)
            return HxShell(look, m, lv, sheetOnCanvas = flat, sheetEdge = !flat, wallpaper = hasWallpaper)
        }

        val Default = of(HxShellLook.Inset)
    }
}

/** 基准字号 (HX-UI --hx-font-size, px = sp): text-sm 就是它, xs / base / lg / xl 差 -2 / +2 / +4 / +6; 不给时 14, 画面不变。 */
@Immutable
data class HxType(val base: Int = DEFAULT) {
    val xs: TextUnit get() = (base - 2).sp
    val sm: TextUnit get() = base.sp
    val md: TextUnit get() = (base + 2).sp
    val lg: TextUnit get() = (base + 4).sp
    val xl: TextUnit get() = (base + 6).sp

    companion object {
        const val DEFAULT = 14
        /** 外观页的档位 (HX-UI FONT_SIZES)。 */
        val SIZES: List<Int> = listOf(12, 13, 14, 15)
        /** 越界钳到 11..18 (同 HX-UI shellLookAttrs)。 */
        fun of(px: Int?): HxType = HxType((px ?: DEFAULT).coerceIn(11, 18))
    }
}
