package com.hengxin.hxui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** HxSeed 与 HX-UI seed-theme.ts 逐位一致 (样例由 HX-UI 自己算, 见 tools/seed-cases.mjs), 以及 seed / 材质 / 字号接进 tokensOf。 */
class SeedTest {
    private fun diff(what: String, want: Map<String, String>, got: Map<String, String>): List<String> =
        want.mapNotNull { (k, v) -> if (got[k] == v) null else "$what.$k: HX-UI $v, KT ${got[k]}" } +
            (got.keys - want.keys).map { "$what.$it: HX-UI 没有" }

    @Test
    fun seedsFrom3MatchesHxUi() {
        val bad = SEED_CASES.filter { it.input != null }.flatMap { c ->
            val got = HxSeed.seedsFrom3(c.input!!, c.contrast)
            val mode = if (HxSeed.isDarkBg(c.input.bg)) "dark" else "light"
            diff(c.name, c.seeds, got.toMap()) + if (mode != c.mode) listOf("${c.name}: 模式 $mode != ${c.mode}") else emptyList()
        }
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
    }

    @Test
    fun deriveMatchesHxUi() {
        val bad = SEED_CASES.flatMap { c -> diff(c.name, c.tokens, HxSeed.derive(HxSeeds.of(c.seeds), c.contrast)) }
        assertTrue(bad.isEmpty(), "${bad.size} 处不一致:\n" + bad.joinToString("\n"))
        assertEquals(27, SEED_CASES.size)
    }

    @Test
    fun contrastChecksMatchHxUi() {
        for (c in SEED_CASES) {
            val failed = HxSeed.contrastChecks(HxSeeds.of(c.seeds), c.contrast).count { !it.ok }
            assertEquals(c.failed, failed, c.name)
        }
    }

    @Test
    fun chartColorsReadableOnSheet() {
        for (c in SEED_CASES) {
            val sheet = HxSeed.normalize(c.seeds.getValue("sheet"))
            for (col in HxSeed.chartColors(sheet, c.seeds.getValue("accent"))) {
                assertTrue(HxSeed.contrastRatio(col, sheet) >= HxSeedTokens.CHART_MIN_CONTRAST, "${c.name} $col on $sheet")
            }
        }
    }

    @Test
    fun defaultPaletteIsExportedSeedSkin() {
        // tokens.json 的 skins.seed 由 HX-UI 用默认 seed 算出; KT 用同样的默认 seed 推, 整套 HxPalette 相同
        assertEquals(HxUi.seedDark, HxSeed.palette(HxSeedTokens.DEFAULT_DARK, dark = true))
        assertEquals(HxUi.seedLight, HxSeed.palette(HxSeedTokens.DEFAULT_LIGHT, dark = false))
        assertEquals(HxSeedTokens.DEFAULT_DARK, HxSeed.seedsFrom3(HxSeedTokens.INPUT_DARK, dark = true))
        assertEquals(HxSeedTokens.DEFAULT_LIGHT, HxSeed.seedsFrom3(HxSeedTokens.INPUT_LIGHT, dark = false))
    }

    @Test
    fun nearGrayAccentChartUsesPalette() {
        // HX-UI 2.33 修的问题: 近灰强调色时 chart-1 取色板第一色 (靛), 不再全灰
        val gray = SEED_CASES.first { it.name == "aioa-gray@0.5" }
        val chart = HxSeed.chartColors(gray.seeds.getValue("sheet"), gray.seeds.getValue("accent"))
        assertEquals(5, chart.toSet().size)
        assertTrue(HxSeed.hexOklch(chart[0])[1] > 0.1, chart[0])
    }

    @Test
    fun tokensOfUsesSeedMaterialAndFontSize() {
        val nord = HxSeeds.of(SEED_CASES.first { it.name == "nord14@0.5" }.seeds)
        val a = Appearance(dark = true, seed = HxSeedTheme(nord), look = HxShellLook.Wallpaper, fontSize = 13)
        val t = tokensOf(a)
        assertEquals(HxSeed.color("#2e3440"), t.colors.background)
        assertEquals(HxSeed.color("#242933"), t.colors.canvas)
        assertEquals(HxSeed.color("#88c0d0"), t.colors.accent)
        assertEquals(HxSeed.color("#2b303b"), t.colors.codeBg)
        assertEquals(HxMaterial.Glass, t.shell.material)
        assertEquals(0.62f, t.shell.level.sheetAlpha)
        assertEquals(14.dp, t.shell.level.sheetRadius)
        assertEquals(13, t.type.base)
        // 用户强调色仍叠在 seed 上
        val red = Color(0xFFD97757)
        assertEquals(red, tokensOf(a.copy(accent = red)).colors.accent)
        // 平面档: 缝与圆角为 0, 内容面取外壳底, 不画发丝边
        val flat = tokensOf(a.copy(look = HxShellLook.Flat))
        assertEquals(0.dp, flat.shell.level.sheetGap)
        assertTrue(flat.shell.sheetOnCanvas)
        assertEquals(Color.Transparent, flat.colors.hairline)
        // 浅色没给时用 HX-UI 默认浅色
        assertEquals(HxUi.seedLight.background, tokensOf(a.copy(dark = false)).colors.background)
    }

    @Test
    fun withoutSeedNothingChanges() {
        val t = tokensOf(Appearance(dark = true))
        assertEquals(HxUiSkin.dark.background, t.colors.background)
        assertEquals(HxShell.Default, t.shell)
        assertEquals(HxType.DEFAULT, t.type.base)
        assertEquals(HxMaterial.Flat, t.shell.material)
        assertEquals(8.dp, t.shell.level.sheetGap)
        assertEquals(18, HxType.of(40).base)
    }
}
