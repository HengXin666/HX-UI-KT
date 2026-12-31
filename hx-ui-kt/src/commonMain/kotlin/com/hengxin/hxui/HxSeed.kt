// HX-UI seed 皮肤 (data-skin="seed") 的 Kotlin 移植: 14 个 seed + 对比度 -> HX-UI 全部颜色令牌。
// 逐行照 HX-UI src/hooks/seed-theme.ts (公式版本 HxSeedTokens.FORMULA): 同样在 OKLab 里混色, 每一步同样量化成 8 位 hex,
// 所以和 Web 的 color-mix 结果逐位一致; 由 commonTest 的 SeedCases (HX-UI 自己算的样例) 核对, 升 HX-UI 时重跑 tools/seed-cases.mjs。
package com.hengxin.hxui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** 用户只给三色时的输入: 底 (窗口底), 前景, 强调色; 都是 #RRGGBB(AA)。 */
@Immutable
data class HxSeedInput(val bg: String, val fg: String, val accent: String)

/** 一个模式的 14 个 seed (#RRGGBB 或 #RRGGBBAA), 名字同 HX-AIOA 主题文件 (hxTheme 1)。 */
@Immutable
data class HxSeeds(
    val canvas: String,
    val sidebar: String,
    val sheet: String,
    val card: String,
    val border: String,
    val text: String,
    val textMuted: String,
    val accent: String,
    val accentText: String,
    val link: String,
    val success: String,
    val warning: String,
    val danger: String,
    val codeBg: String,
) {
    fun toMap(): Map<String, String> = mapOf(
        "canvas" to canvas, "sidebar" to sidebar, "sheet" to sheet, "card" to card, "border" to border,
        "text" to text, "textMuted" to textMuted, "accent" to accent, "accentText" to accentText, "link" to link,
        "success" to success, "warning" to warning, "danger" to danger, "codeBg" to codeBg,
    )

    companion object {
        /** 从 seed 名 -> 颜色的表建 (主题文件的 seeds); 缺项抛错。 */
        fun of(m: Map<String, String>): HxSeeds {
            fun g(k: String) = m[k] ?: throw IllegalArgumentException("缺 seed $k")
            return HxSeeds(
                g("canvas"), g("sidebar"), g("sheet"), g("card"), g("border"), g("text"), g("textMuted"),
                g("accent"), g("accentText"), g("link"), g("success"), g("warning"), g("danger"), g("codeBg"),
            )
        }
    }
}

/** 图表色板的一色: OKLCH 色相 h, 色度 c, 深色 / 浅色模式的亮度。 */
@Immutable
data class HxChartHue(val h: Double, val c: Double, val dark: Double, val light: Double)

/** seed 主题 = 深色一套 (必有), 浅色一套 (没有就用 HX-UI 默认浅色), 对比度 0 柔和 .. 1 清晰。 */
@Immutable
data class HxSeedTheme(val dark: HxSeeds, val light: HxSeeds? = null, val contrast: Double = HxSeedTokens.DEFAULT_CONTRAST) {
    fun seeds(dark: Boolean): HxSeeds = if (dark) this.dark else light ?: HxSeedTokens.DEFAULT_LIGHT

    companion object {
        /** HX-UI seed 皮肤自己的默认 (深色优先)。 */
        val Default = HxSeedTheme(HxSeedTokens.DEFAULT_DARK, HxSeedTokens.DEFAULT_LIGHT)

        /** 三色 (底, 前景, 强调色) 扩成 seed 主题; light 不给时浅色用 HX-UI 默认。 */
        fun from3(dark: HxSeedInput, light: HxSeedInput? = null, contrast: Double = HxSeedTokens.DEFAULT_CONTRAST) = HxSeedTheme(
            HxSeed.seedsFrom3(dark, contrast, dark = true),
            light?.let { HxSeed.seedsFrom3(it, contrast, dark = false) },
            contrast,
        )
    }
}

/** 一项可读性检查, 如 text/sheet。 */
@Immutable
data class HxSeedCheck(val name: String, val fg: String, val bg: String, val ratio: Double, val min: Double) {
    val ok: Boolean get() = ratio >= min
}

object HxSeed {
    /* ---------- 颜色: sRGB <-> OKLab, 与 CSS Color 4 / 5 同一套矩阵 ---------- */

    private class Rgba(val r: Double, val g: Double, val b: Double, val a: Double)
    private class Lab(val l: Double, val a: Double, val b: Double, val alpha: Double)

    private fun clamp01(x: Double) = min(1.0, max(0.0, x))
    private fun clampK(k: Double) = if (k.isFinite()) clamp01(k) else HxSeedTokens.DEFAULT_CONTRAST
    // JS Math.round: 四舍五入向 +∞ (.5 进位), 与 floor(x + 0.5) 相同
    private fun jsRound(x: Double): Long = kotlin.math.floor(x + 0.5).toLong()

    private val HEX = Regex("^(?:[0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")
    private val SEED_HEX = Regex("^#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

    private fun parse(hex: String): Rgba {
        val s = hex.trim().removePrefix("#")
        require(HEX.matches(s)) { "不是 #RRGGBB(AA) 颜色: $hex" }
        val full = if (s.length <= 4) s.map { "$it$it" }.joinToString("") else s
        fun n(i: Int) = full.substring(i, i + 2).toInt(16) / 255.0
        return Rgba(n(0), n(2), n(4), if (full.length == 8) n(6) else 1.0)
    }

    /** 主题文件的 seed 值是否合法 (#RRGGBB 或 #RRGGBBAA)。 */
    fun isSeedColor(v: String): Boolean = SEED_HEX.matches(v.trim())

    private fun h2(x: Double) = jsRound(clamp01(x) * 255).toString(16).padStart(2, '0')

    private fun hex(c: Rgba): String {
        val a = jsRound(clamp01(c.a) * 255)
        return "#" + h2(c.r) + h2(c.g) + h2(c.b) + (if (a < 255) a.toString(16).padStart(2, '0') else "")
    }

    /** 统一成小写 #rrggbb (半透明 #rrggbbaa)。 */
    fun normalize(c: String): String = hex(parse(c))

    private fun toLin(x: Double) = if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
    private fun fromLin(x: Double) = if (x <= 0.0031308) 12.92 * x else 1.055 * sign(x) * abs(x).pow(1 / 2.4) - 0.055

    private fun toLab(c: Rgba): Lab {
        val r = toLin(c.r); val g = toLin(c.g); val b = toLin(c.b)
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        return Lab(
            0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
            c.a,
        )
    }

    private fun cube(x: Double) = x * x * x

    private fun fromLab(c: Lab): Rgba {
        val l = cube(c.l + 0.3963377774 * c.a + 0.2158037573 * c.b)
        val m = cube(c.l - 0.1055613458 * c.a - 0.0638541728 * c.b)
        val s = cube(c.l - 0.0894841775 * c.a - 1.291485548 * c.b)
        return Rgba(
            fromLin(4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s),
            fromLin(-1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s),
            fromLin(-0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s),
            c.alpha,
        )
    }

    /** OKLCH (L 0..1, C, H 度) -> hex。 */
    fun oklchHex(l: Double, c: Double, h: Double, alpha: Double = 1.0): String {
        val r = h * PI / 180
        return hex(fromLab(Lab(l, c * cos(r), c * sin(r), alpha)))
    }

    /** hex -> OKLCH: [l, c, h, alpha]。 */
    fun hexOklch(hex: String): DoubleArray {
        val lab = toLab(parse(hex))
        val c = hypot(lab.a, lab.b)
        val h = if (c < 1e-6) 0.0 else (atan2(lab.b, lab.a) * 180 / PI + 360) % 360
        return doubleArrayOf(lab.l, c, h, lab.alpha)
    }

    /** CSS 的 transparent。 */
    val TRANSPARENT: String = hex(Rgba(0.0, 0.0, 0.0, 0.0))
    private val WHITE = hex(Rgba(1.0, 1.0, 1.0, 1.0))

    /** color-mix(in oklab, a p, b): p 是 a 的占比; 预乘 alpha 插值, 和 transparent 混等于只降 alpha。 */
    fun mixOklab(a: String, p: Double, b: String): String {
        val x = toLab(parse(a)); val y = toLab(parse(b))
        val q = clamp01(p); val r = 1 - q
        val alpha = x.alpha * q + y.alpha * r
        if (alpha <= 0) return TRANSPARENT
        fun pre(u: Double, v: Double) = (u * x.alpha * q + v * y.alpha * r) / alpha
        return hex(fromLab(Lab(pre(x.l, y.l), pre(x.a, y.a), pre(x.b, y.b), alpha)))
    }

    /** 半透明色叠在不透明底上 (sRGB 普通混合)。 */
    fun over(fg: String, bg: String): String {
        val f = parse(fg); val b = parse(bg)
        fun k(x: Double, y: Double) = x * f.a + y * (1 - f.a)
        return hex(Rgba(k(f.r, b.r), k(f.g, b.g), k(f.b, b.b), 1.0))
    }

    private fun luminance(hex: String): Double {
        val c = parse(hex)
        return 0.2126 * toLin(c.r) + 0.7152 * toLin(c.g) + 0.0722 * toLin(c.b)
    }

    /** WCAG 2 对比度 (1..21); fg 半透明时先叠在 bg 上。 */
    fun contrastRatio(fg: String, bg: String): Double {
        val solid = if (parse(fg).a < 1) over(fg, bg) else fg
        val x = luminance(solid); val y = luminance(bg)
        return (max(x, y) + 0.05) / (min(x, y) + 0.05)
    }

    /* ---------- 三色 -> 14 seed ---------- */

    /** 强调色上的文字: 按强调色 OKLCH 亮度翻黑白。 */
    fun onAccent(accent: String): String {
        val (l, c, h) = hexOklch(accent)
        return oklchHex(if (l < 0.68) 0.985 else 0.17, c * 0.12, h)
    }

    // 语义色: 固定色相, 亮度按模式调 [L, C, H]
    private val STATE_DARK = mapOf("success" to doubleArrayOf(0.76, 0.14, 152.0), "warning" to doubleArrayOf(0.8, 0.13, 78.0), "danger" to doubleArrayOf(0.69, 0.17, 24.0))
    private val STATE_LIGHT = mapOf("success" to doubleArrayOf(0.55, 0.15, 152.0), "warning" to doubleArrayOf(0.62, 0.14, 70.0), "danger" to doubleArrayOf(0.56, 0.2, 25.0))

    /** 底色亮度判模式: OKLab L < 0.5 算深色。 */
    fun isDarkBg(bg: String): Boolean = toLab(parse(bg)).l < 0.5

    /** 三色 + 对比度 -> 14 个 seed (dark 不给时按底色亮度判)。 */
    fun seedsFrom3(input: HxSeedInput, contrast: Double = HxSeedTokens.DEFAULT_CONTRAST, dark: Boolean? = null): HxSeeds {
        val k = clampK(contrast)
        val bg = normalize(input.bg); val fg = normalize(input.fg); val accent = normalize(input.accent)
        val dk = dark ?: isDarkBg(bg)
        fun fgIn(p: Double, base: String) = mixOklab(fg, p, base)
        val a = hexOklch(accent)
        val linkL = if (dk) max(a[0], 0.72) else min(a[0], 0.5)
        fun state(key: String) = (if (dk) STATE_DARK else STATE_LIGHT).getValue(key).let { oklchHex(it[0], it[1], it[2]) }
        val canvas = if (dk) bg else fgIn(0.03 + k * 0.02, bg)
        val sheet = if (dk) fgIn(0.025 + k * 0.025, bg) else bg
        val card = if (dk) fgIn(0.05 + k * 0.035, bg) else mixOklab(WHITE, 0.6, bg)
        return HxSeeds(
            canvas = canvas,
            sidebar = canvas,
            sheet = sheet,
            card = card,
            border = fgIn(if (dk) 0.06 + k * 0.06 else 0.08 + k * 0.06, TRANSPARENT),
            text = fg,
            textMuted = readableMuted(fg, sheet, card, if (dk) 0.62 + k * 0.14 else 0.66 + k * 0.14),
            accent = accent,
            accentText = onAccent(accent),
            link = oklchHex(linkL, max(a[1], 0.08), (a[2] + 30) % 360),
            success = state("success"),
            warning = state("warning"),
            danger = state("danger"),
            codeBg = if (dk) fgIn(0.015 + k * 0.01, bg) else fgIn(0.04 + k * 0.02, bg),
        )
    }

    private const val MUTED_MIN = 4.6

    private fun readableMuted(fg: String, sheet: String, card: String, p: Double): String {
        var q = p
        var c = mixOklab(fg, q, sheet)
        while (q < 1 && min(contrastRatio(c, sheet), contrastRatio(c, card)) < MUTED_MIN) {
            q = min(1.0, q + 0.01)
            c = mixOklab(fg, q, sheet)
        }
        return c
    }

    /* ---------- 图表 5 色 (HX-UI 2.33 固定分类色板) ---------- */

    private const val STEP = 100000.0
    private fun step(x: Double) = clamp01(x * STEP)
    private fun hueDist(a: Double, b: Double) = min(abs(a - b), 360 - abs(a - b))

    private fun chartL(sL: Double, dark: Double, light: Double): Double {
        val dk = step(0.5 - sL)
        return dk * max(dark, sL + HxSeedTokens.CHART_LIFT) + (1 - dk) * min(light, sL - HxSeedTokens.CHART_LIFT)
    }

    /** 图表 5 色: chart-1 = 强调色 (色度够时) 或色板第一色, 其余为色板后四色, 撞强调色色相的那一色让位; 对 sheet 都 >= 3:1。 */
    fun chartColors(sheet: String, accent: String): List<String> {
        val sL = hexOklch(sheet)[0]
        val (al, ac, ah) = hexOklch(accent)
        val s = step(ac - HxSeedTokens.CHART_CHROMA_MIN)
        val pal = HxSeedTokens.CHART_PALETTE
        val p1 = pal[0]
        val rest = pal.drop(1)
        val chart1 = oklchHex(
            chartL(sL, s * al + (1 - s) * p1.dark, s * al + (1 - s) * p1.light),
            s * ac + (1 - s) * p1.c,
            s * ah + (1 - s) * p1.h,
        )
        fun near(p: HxChartHue) = step(HxSeedTokens.CHART_HUE_GAP - hueDist(ah, p.h))
        val dTeal = hueDist(ah, rest[0].h); val dGreen = hueDist(ah, rest[3].h)
        val tie = doubleArrayOf(step(dGreen - dTeal), 1.0, 1.0, step(dTeal - dGreen + 1 / STEP))
        return listOf(chart1) + rest.mapIndexed { i, p ->
            val w = s * near(p) * tie[i]
            oklchHex(chartL(sL, p.dark, p.light), p.c + w * (p1.c - p.c), p.h + w * (p1.h - p.h))
        }
    }

    /* ---------- 14 seed -> 全部令牌 ---------- */

    /** 推导 HX-UI 的全部颜色令牌: 键是不带 -- 的 HX-UI 变量名, 值是小写 hex (半透明带 alpha)。 */
    fun derive(seeds: HxSeeds, contrast: Double = HxSeedTokens.DEFAULT_CONTRAST): Map<String, String> {
        val k = clampK(contrast)
        val s = HxSeeds.of(seeds.toMap().mapValues { normalize(it.value) })
        fun text(p: Double, base: String) = mixOklab(s.text, p, base)
        val muted = mixOklab(s.text, min(0.3, max(0.0, (k - 0.5) * 0.6)), s.textMuted)
        val hover = text(0.04 + k * 0.03, TRANSPARENT)
        val selected = text(0.07 + k * 0.05, TRANSPARENT)
        val chart = chartColors(s.sheet, s.accent)
        return linkedMapOf(
            "background" to s.sheet,
            "foreground" to s.text,
            "card" to s.card,
            "card-foreground" to s.text,
            "popover" to text(0.02 + k * 0.02, s.card),
            "popover-foreground" to s.text,
            "primary" to s.accent,
            "primary-foreground" to s.accentText,
            "secondary" to text(0.05 + k * 0.035, s.sheet),
            "secondary-foreground" to s.text,
            "muted" to text(0.04 + k * 0.03, s.sheet),
            "muted-foreground" to muted,
            "accent" to hover,
            "accent-foreground" to s.text,
            "destructive" to s.danger,
            "success" to s.success,
            "warning" to s.warning,
            "info" to s.link,
            "border" to s.border,
            "input" to text(0.09 + k * 0.06, TRANSPARENT),
            "ring" to s.accent,
            "brand" to s.accent,
            "brand-foreground" to s.accentText,
            "brand-soft" to mixOklab(s.accent, 0.13 + k * 0.06, TRANSPARENT),
            "chart-1" to chart[0],
            "chart-2" to chart[1],
            "chart-3" to chart[2],
            "chart-4" to chart[3],
            "chart-5" to chart[4],
            "sidebar" to s.sidebar,
            "sidebar-foreground" to text(0.82 + k * 0.12, s.sidebar),
            "sidebar-primary" to s.accent,
            "sidebar-primary-foreground" to s.accentText,
            "sidebar-accent" to selected,
            "sidebar-accent-foreground" to s.text,
            "sidebar-border" to s.border,
            "sidebar-ring" to s.accent,
            "canvas" to s.canvas,
            "code-bg" to s.codeBg,
            "hx-hover" to hover,
            "hx-selected" to selected,
            "hx-border-subtle" to text(0.05 + k * 0.04, TRANSPARENT),
            "hx-border-strong" to text(0.15 + k * 0.1, TRANSPARENT),
            "hx-text-faint" to text(0.32 + k * 0.12, s.sheet),
        )
    }

    /** 主题可读性检查 (同 HX-UI themeContrast): 正文 / 次文字 >= 4.5, 强调色对内容面 >= 3, 强调色上的字 >= 4.5。 */
    fun contrastChecks(seeds: HxSeeds, contrast: Double = HxSeedTokens.DEFAULT_CONTRAST): List<HxSeedCheck> {
        val t = derive(seeds, contrast)
        val canvas = normalize(seeds.canvas)
        fun solid(c: String) = if (parse(c).a < 1) over(c, canvas) else normalize(c)
        val sheet = solid(seeds.sheet)
        val surfaces = listOf(
            "canvas" to solid(seeds.canvas), "sidebar" to solid(seeds.sidebar), "sheet" to sheet,
            "card" to solid(seeds.card), "selected" to over(t.getValue("hx-selected"), sheet),
        )
        val pairs = surfaces.map { (n, bg) -> listOf("text/$n", seeds.text, bg, 4.5) } + listOf(
            listOf("textMuted/sheet", t.getValue("muted-foreground"), sheet, 4.5),
            listOf("textMuted/card", t.getValue("muted-foreground"), solid(seeds.card), 4.5),
            listOf("accent/sheet", seeds.accent, sheet, 3.0),
            listOf("accentText/accent", seeds.accentText, solid(seeds.accent), 4.5),
        )
        return pairs.map { (name, fg, bg, mn) ->
            val ratio = jsRound(contrastRatio(fg as String, bg as String) * 100) / 100.0
            HxSeedCheck(name as String, normalize(fg), bg, ratio, mn as Double)
        }
    }

    /* ---------- 落到 Compose ---------- */

    /** hex -> Compose 颜色。 */
    fun color(hex: String): Color {
        val c = parse(hex)
        fun b(x: Double) = jsRound(clamp01(x) * 255)
        return Color(((b(c.a) shl 24) or (b(c.r) shl 16) or (b(c.g) shl 8) or b(c.b)).toInt())
    }

    /** 一个模式的 HX-UI 全套语义色: 推导出的令牌盖在 HX-UI 默认 seed 皮肤上 (光谱色, 遮罩等不随 seed 变的沿用)。 */
    fun palette(seeds: HxSeeds, contrast: Double = HxSeedTokens.DEFAULT_CONTRAST, dark: Boolean = true): HxPalette =
        (if (dark) HxUi.seedDark else HxUi.seedLight).withVars(derive(seeds, contrast).mapValues { color(it.value) })

    /** seed 主题 -> 库的皮肤 (亮暗两套 AioaColors), 可直接交给 HxTheme 的 overrides。 */
    fun skin(theme: HxSeedTheme): HxSkin = HxSkin(
        light = palette(theme.seeds(false), theme.contrast, dark = false).toColors(),
        dark = palette(theme.seeds(true), theme.contrast, dark = true).toColors(),
    )
}

/** HX-UI 语义色 -> 库的颜色令牌 (与 HxUiSkin 同一张对应表), 另带 seed 皮肤才有的外壳底, 代码底, 发丝边, 琉璃底。 */
fun HxPalette.toColors(): AioaColors = AioaColors(
    background = background,
    surface = card,
    popover = popover,
    sidebar = sidebar,
    surfaceAlt = muted,
    border = border,
    text = foreground,
    textSecondary = mutedForeground,
    accent = primary,
    onAccent = primaryForeground,
    success = success,
    warning = warning,
    danger = destructive,
    info = info,
    chart1 = chart1,
    chart2 = chart2,
    chart3 = chart3,
    chart4 = chart4,
    chart5 = chart5,
    canvas = canvas,
    codeBg = codeBg,
    textTertiary = hxTextFaint,
    surfaceHigh = secondary,
    // 琉璃件 (输入框, 分段) 没有壁纸时的底: 取 seed 推出的次要面, 不再用琉璃默认的冷蓝灰 (浅色下会发灰)
    acrylic = secondary,
    hairline = hxBorderSubtle,
    glow = 0f,
)
