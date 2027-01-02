package com.hengxin.hxui

import androidx.compose.ui.unit.dp

// 由 tools/gen-theme.mjs 从 HX-UI (design/hx-ui.lock.json 锁定的版本) 生成, 请勿手改

/** HX-UI 2.34.0 的 seed 皮肤数据 (tokens.json seed 段) 与窗口材质 (material 段)。 */
object HxSeedTokens {
    const val FORMULA = "hx-ui-seed/2"
    const val CONTRAST_VAR = "--hx-contrast"
    const val DEFAULT_CONTRAST = 0.5
    const val FONT_SIZE_VAR = "--hx-font-size"
    const val MATERIAL_ATTR = "data-material"
    /** 14 个 seed 的名字 (同 HX-AIOA 主题文件 hxTheme 1) 与宿主写的 CSS 变量。 */
    val KEYS: List<String> = listOf("canvas", "sidebar", "sheet", "card", "border", "text", "textMuted", "accent", "accentText", "link", "success", "warning", "danger", "codeBg")
    val VARS: Map<String, String> = mapOf("canvas" to "--hx-seed-canvas", "sidebar" to "--hx-seed-sidebar", "sheet" to "--hx-seed-sheet", "card" to "--hx-seed-card", "border" to "--hx-seed-border", "text" to "--hx-seed-text", "textMuted" to "--hx-seed-text-muted", "accent" to "--hx-seed-accent", "accentText" to "--hx-seed-accent-text", "link" to "--hx-seed-link", "success" to "--hx-seed-success", "warning" to "--hx-seed-warning", "danger" to "--hx-seed-danger", "codeBg" to "--hx-seed-code-bg")
    /** 默认三色 (底, 前景, 强调色)。 */
    val INPUT_DARK = HxSeedInput(bg = "#17181a", fg = "#e6e6e3", accent = "#5ed3c3")
    val INPUT_LIGHT = HxSeedInput(bg = "#fafaf9", fg = "#1c1d1f", accent = "#0b7d70")
    /** 默认 14 seed, 由默认三色推出。 */
    val DEFAULT_DARK = HxSeeds(
        canvas = "#17181a",
        sidebar = "#17181a",
        sheet = "#1d1e20",
        card = "#222325",
        border = "#e6e6e317",
        text = "#e6e6e3",
        textMuted = "#a1a2a1",
        accent = "#5ed3c3",
        accentText = "#091110",
        link = "#5bcee6",
        success = "#63ca84",
        warning = "#ebb353",
        danger = "#f26966",
        codeBg = "#1a1b1d",
    )
    val DEFAULT_LIGHT = HxSeeds(
        canvas = "#f0f0ef",
        sidebar = "#f0f0ef",
        sheet = "#fafaf9",
        card = "#fdfdfd",
        border = "#1c1d1f1c",
        text = "#1c1d1f",
        textMuted = "#505152",
        accent = "#0b7d70",
        accentText = "#f2fdfb",
        link = "#007182",
        success = "#008942",
        warning = "#bb7400",
        danger = "#d02b31",
        codeBg = "#ededed",
    )
    /** 图表分类色板 (OKLCH 色相, 色度, 深 / 浅两档亮度) 与选色门槛。 */
    val CHART_PALETTE: List<HxChartHue> = listOf(
        HxChartHue(h = 275.0, c = 0.19, dark = 0.68, light = 0.56),
        HxChartHue(h = 190.0, c = 0.14, dark = 0.7, light = 0.56),
        HxChartHue(h = 75.0, c = 0.15, dark = 0.75, light = 0.6),
        HxChartHue(h = 330.0, c = 0.2, dark = 0.65, light = 0.56),
        HxChartHue(h = 150.0, c = 0.12, dark = 0.6, light = 0.54),
    )
    const val CHART_CHROMA_MIN = 0.04
    const val CHART_HUE_GAP = 30.0
    const val CHART_LIFT = 0.34
    const val CHART_MIN_CONTRAST = 3.0
    /** 五档材质的数值令牌 (缺省档 flat); dp 按 1rem = 16。 */
    val MATERIALS: Map<HxMaterial, HxMaterialLevel> = mapOf(
        HxMaterial.Flat to HxMaterialLevel(radius = 8.dp, sheetGap = 8.dp, sheetRadius = 12.dp, hairline = 1.dp, blurSidebar = 0.dp, blurSurface = 0.dp, blurOverlay = 0.dp, sheetAlpha = 1f, sidebarAlpha = 1f, shellAlpha = 1f, noise = 0f),
        HxMaterial.Paper to HxMaterialLevel(radius = 6.dp, sheetGap = 8.dp, sheetRadius = 8.dp, hairline = 1.dp, blurSidebar = 0.dp, blurSurface = 0.dp, blurOverlay = 0.dp, sheetAlpha = 1f, sidebarAlpha = 1f, shellAlpha = 1f, noise = 0.045f),
        HxMaterial.Glass to HxMaterialLevel(radius = 10.dp, sheetGap = 8.dp, sheetRadius = 14.dp, hairline = 1.dp, blurSidebar = 18.dp, blurSurface = 14.dp, blurOverlay = 24.dp, sheetAlpha = 1f, sidebarAlpha = 1f, shellAlpha = 1f, noise = 0f),
        HxMaterial.Relief to HxMaterialLevel(radius = 10.dp, sheetGap = 8.dp, sheetRadius = 12.dp, hairline = 1.dp, blurSidebar = 0.dp, blurSurface = 0.dp, blurOverlay = 0.dp, sheetAlpha = 1f, sidebarAlpha = 1f, shellAlpha = 1f, noise = 0f),
        HxMaterial.Solid to HxMaterialLevel(radius = 4.dp, sheetGap = 6.dp, sheetRadius = 4.dp, hairline = 1.dp, blurSidebar = 0.dp, blurSurface = 0.dp, blurOverlay = 0.dp, sheetAlpha = 1f, sidebarAlpha = 1f, shellAlpha = 1f, noise = 0f),
    )
}
