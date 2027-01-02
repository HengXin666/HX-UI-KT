// HX-UI 令牌副本 (tokens/) -> HxUiTokens.kt, HxVariants.kt, HxSeedTokens.kt, 测试样例 SeedCases.kt; 由 tools/gen-tokens.mjs 调用
const HEADER = "由 tools/gen-theme.mjs 从 HX-UI (design/hx-ui.lock.json 锁定的版本) 生成, 请勿手改";

const camel = (s) => s.replace(/-([a-z0-9])/g, (_, c) => c.toUpperCase());
const pascal = (s) => camel(s).replace(/^./, (c) => c.toUpperCase());
// Kotlin 标识符不能以数字开头: 2xl -> X2l
const ident = (s) => (/^\d/.test(s) ? `X${s}` : camel(s));
const ktColor = (hex) => {
  const h = hex.replace("#", "").toUpperCase();
  const a = h.length === 8 ? h.slice(6) : "FF";
  return `Color(0x${a}${h.slice(0, 6)})`;
};

function palette(name, colors) {
  const rows = Object.entries(colors).map(([k, v]) => `        ${camel(k)} = ${ktColor(v)},`);
  return `    val ${name} = HxPalette(\n${rows.join("\n")}\n    )`;
}

export function tokensKt(t, skin) {
  const s = t.skins[skin];
  if (!s) throw new Error(`HX-UI ${t.version} 没有皮肤 ${skin}`);
  const fields = Object.keys(s.light).map((k) => `    val ${camel(k)}: Color,`);
  const radius = Object.entries(t.radius).map(([k, v]) => `        val ${ident(k)} = ${v}.dp`);
  const dur = Object.entries(t.motion.duration).map(([k, v]) => `        const val ${ident(k)} = ${v}`);
  const ease = Object.entries(t.motion.easing).map(([k, v]) => `        val ${ident(k)} = CubicBezierEasing(${v.map((x) => `${x}f`).join(", ")})`);
  if (!t.motion.spring) throw new Error(`HX-UI ${t.version} 没有 motion.spring, 要 2.34.0 起`);
  const springs = Object.entries(t.motion.spring).map(([k, v]) => `        val ${ident(k)} = HxSpringToken(${num(v.response)}f, ${num(v.dampingRatio)}f)`);
  return [
    "package com.hengxin.hxui",
    "",
    "import androidx.compose.animation.core.CubicBezierEasing",
    "import androidx.compose.runtime.Immutable",
    "import androidx.compose.ui.graphics.Color",
    "import androidx.compose.ui.unit.dp",
    "import kotlin.math.PI",
    "",
    `// ${HEADER}`,
    "",
    "/** 弹簧令牌 (tokens.json motion.spring): response 是无阻尼周期 (秒), dampingRatio 是阻尼比; Compose 的 stiffness = (2π / response)²。 */",
    "@Immutable",
    "data class HxSpringToken(val response: Float, val dampingRatio: Float) {",
    "    val stiffness: Float get() = (2f * PI.toFloat() / response).let { it * it }",
    "}",
    "",
    "/** HX-UI 的一套语义色 (与 shadcn 变量同名, 驼峰)。 */",
    "@Immutable",
    "data class HxPalette(",
    ...fields,
    ")",
    "",
    `/** HX-UI ${t.version}, 皮肤 ${skin}。 */`,
    "object HxUi {",
    `    const val VERSION = "${t.version}"`,
    `    const val SKIN = "${skin}"`,
    palette("light", s.light),
    palette("dark", s.dark),
    ...(t.skins.seed ? ["    /** seed 皮肤按 HX-UI 默认 seed 推出的一套 (HxSeed.palette 在它上面换掉推导出的令牌)。 */", palette("seedLight", t.skins.seed.light), palette("seedDark", t.skins.seed.dark)] : []),
    "    object Radius {",
    ...radius,
    "    }",
    "    object Duration {",
    ...dur,
    "    }",
    "    object Easing {",
    ...ease,
    "    }",
    "    object Spring {",
    ...springs,
    "    }",
    ...typeRows(t),
    "}",
    "",
    "/** 按 HX-UI 变量名 (不带 --) 换掉对应字段, 没给的沿用。 */",
    "fun HxPalette.withVars(v: Map<String, Color>): HxPalette = copy(",
    ...Object.keys(s.light).map((k) => `    ${camel(k)} = v["${k}"] ?: ${camel(k)},`),
    ")",
    "",
  ].join("\n");
}

const rem = (v) => {
  const m = /^(-?[\d.]+)(rem|px)?$/.exec(String(v).trim());
  if (!m) throw new Error(`不是长度: ${v}`);
  return +m[1] * (m[2] === "rem" ? 16 : 1);
};
const num = (x) => (Number.isInteger(x) ? `${x}` : `${+x.toFixed(4)}`);

function typeRows(t) {
  if (!t.type) return [];
  return [
    "    /** 字号阶 (sp, 16px = 1rem) 与字距 (em); 基准字号另见 HxType。 */",
    "    object Type {",
    ...Object.entries(t.type.size).map(([k, v]) => `        const val ${ident(k).toUpperCase()} = ${num(rem(v))}f`),
    ...Object.entries(t.type.tracking).map(([k, v]) => `        const val TRACKING_${ident(k).toUpperCase()} = ${num(parseFloat(v))}f`),
    "    }",
  ];
}

const pct = (v) => (String(v).endsWith("%") ? parseFloat(v) / 100 : parseFloat(v));
// 材质令牌里能落到 Compose 的数值项 (阴影 / 描边是 CSS 字符串, 由 HxMaterial.kt 按档手写)
const MATERIAL_DP = { radius: "radius", "hx-sheet-gap": "sheetGap", "hx-sheet-radius": "sheetRadius", "hx-hairline": "hairline", "hx-blur-sidebar": "blurSidebar", "hx-blur-surface": "blurSurface", "hx-blur-overlay": "blurOverlay" };
const MATERIAL_F = { "hx-sheet-alpha": "sheetAlpha", "hx-sidebar-alpha": "sidebarAlpha", "hx-shell-alpha": "shellAlpha", "hx-noise": "noise" };

/** tokens.json 的 seed 段 (公式版本, 默认 seed, 图表色板) 与材质段 -> HxSeedTokens.kt; 推导本身在手写的 HxSeed.kt。 */
export function seedKt(t) {
  const s = t.seed, m = t.material;
  if (!s || !m) throw new Error(`HX-UI ${t.version} 没有 seed / material 段, 要 2.33.0 起`);
  const seeds = (o) => s.keys.map((k) => `        ${k} = "${o[k]}",`).join("\n");
  const level = (name, v) => {
    const dp = Object.entries(MATERIAL_DP).map(([k, f]) => `${f} = ${num(rem(v[k]))}.dp`);
    const fl = Object.entries(MATERIAL_F).map(([k, f]) => `${f} = ${num(pct(v[k]))}f`);
    return `        HxMaterial.${pascal(name)} to HxMaterialLevel(${[...dp, ...fl].join(", ")}),`;
  };
  return [
    "package com.hengxin.hxui",
    "",
    "import androidx.compose.ui.unit.dp",
    "",
    `// ${HEADER}`,
    "",
    `/** HX-UI ${t.version} 的 seed 皮肤数据 (tokens.json seed 段) 与窗口材质 (material 段)。 */`,
    "object HxSeedTokens {",
    `    const val FORMULA = "${s.formula}"`,
    `    const val CONTRAST_VAR = "${s.contrastVar}"`,
    `    const val DEFAULT_CONTRAST = ${num(s.contrast)}`,
    `    const val FONT_SIZE_VAR = "${m.fontSizeVar}"`,
    `    const val MATERIAL_ATTR = "${m.attribute}"`,
    "    /** 14 个 seed 的名字 (同 HX-AIOA 主题文件 hxTheme 1) 与宿主写的 CSS 变量。 */",
    `    val KEYS: List<String> = listOf(${s.keys.map((k) => `"${k}"`).join(", ")})`,
    `    val VARS: Map<String, String> = mapOf(${s.keys.map((k) => `"${k}" to "${s.vars[k]}"`).join(", ")})`,
    "    /** 默认三色 (底, 前景, 强调色)。 */",
    ...["dark", "light"].map((md) => `    val INPUT_${md.toUpperCase()} = HxSeedInput(bg = "${s.input[md].bg}", fg = "${s.input[md].fg}", accent = "${s.input[md].accent}")`),
    "    /** 默认 14 seed, 由默认三色推出。 */",
    ...["dark", "light"].flatMap((md) => [`    val DEFAULT_${md.toUpperCase()} = HxSeeds(`, seeds(s.defaults[md]), "    )"]),
    "    /** 图表分类色板 (OKLCH 色相, 色度, 深 / 浅两档亮度) 与选色门槛。 */",
    "    val CHART_PALETTE: List<HxChartHue> = listOf(",
    ...s.chart.palette.map((p) => `        HxChartHue(h = ${num(p.h)}.0, c = ${num(p.c)}, dark = ${num(p.dark)}, light = ${num(p.light)}),`),
    "    )",
    `    const val CHART_CHROMA_MIN = ${num(s.chart.chromaMin)}`,
    `    const val CHART_HUE_GAP = ${num(s.chart.hueGap)}.0`,
    `    const val CHART_LIFT = ${num(s.chart.lift)}`,
    `    const val CHART_MIN_CONTRAST = ${num(s.chart.minContrast)}.0`,
    `    /** 五档材质的数值令牌 (缺省档 ${m.default}); dp 按 1rem = 16。 */`,
    "    val MATERIALS: Map<HxMaterial, HxMaterialLevel> = mapOf(",
    ...Object.entries(m.levels).map(([n, v]) => level(n, v)),
    "    )",
    "}",
    "",
  ].join("\n").replace(/(\d)\.0\.0/g, "$1.0");
}

/** seed-cases.json -> commonTest 的 SeedCases.kt (HxSeed 对 HX-UI 的逐例核对)。 */
export function casesKt(c) {
  const str = (o) => Object.entries(o).map(([k, v]) => `"${k}" to "${v}"`).join(", ");
  const rows = c.cases.map((x) => {
    const input = x.input ? `HxSeedInput(bg = "${x.input.bg}", fg = "${x.input.fg}", accent = "${x.input.accent}")` : "null";
    return `        SeedCase("${x.name}", ${input}, ${x.contrast.toFixed(1)}, "${x.mode}", mapOf(${str(x.seeds)}), mapOf(${str(x.tokens)}), ${x.failed}),`;
  });
  return [
    "package com.hengxin.hxui",
    "",
    `// 由 tools/gen-tokens.mjs 从 tokens/hx-ui-${c.version}/seed-cases.json (${c.$source} 算出) 生成, 请勿手改`,
    "",
    "class SeedCase(val name: String, val input: HxSeedInput?, val contrast: Double, val mode: String, val seeds: Map<String, String>, val tokens: Map<String, String>, val failed: Int)",
    "",
    "val SEED_CASES: List<SeedCase> = listOf(",
    ...rows,
    ")",
    "",
  ].join("\n");
}

export function variantsKt(c) {
  const out = ["package com.hengxin.hxui", "", `// ${HEADER}`, "// HX-UI 新增变体时这里多出枚举值, 用到它的 when 不再穷尽, 编译就会提醒补实现。", ""];
  for (const [comp, def] of Object.entries(c.components)) {
    for (const [axis, values] of Object.entries(def)) {
      if (axis === "default") continue;
      out.push(`/** HX-UI ${comp} 的 ${axis}。 */`);
      out.push(`enum class Hx${pascal(comp)}${pascal(axis)}(val key: String) {`);
      out.push(...values.map((v) => `    ${pascal(v.replace(/^(\d)/, "X$1"))}("${v}"),`));
      out.push("}", "");
    }
  }
  return out.join("\n");
}

// HX-UI-KT 的令牌只认这一版 HX-UI (#1107): 升 HX-UI 先在这里改, 重新生成并对过截图, 抽成独立仓后随它发版
export const KT_HX_UI = "2.34.0";

/** 锁文件, Web 依赖与装上的 HX-UI 是同一个版本, 也是 HX-UI-KT 认的版本。 */
export function lockErrors(lock, webPkg, tokens) {
  const errs = [];
  if (lock.version !== KT_HX_UI) errs.push(`HX-UI-KT 只认 HX-UI ${KT_HX_UI}, design/hx-ui.lock.json 锁的是 ${lock.version}`);
  const dep = webPkg.dependencies?.["@hx/ui"] ?? "";
  if (!dep.includes(`/v${lock.version}/`)) errs.push(`design/hx-ui.lock.json 锁定 HX-UI ${lock.version}, client/web/package.json 的 @hx/ui 是 ${dep}`);
  if (tokens.version !== lock.version) errs.push(`装上的 HX-UI 是 ${tokens.version}, 锁定的是 ${lock.version}, 运行 pnpm install`);
  if (!tokens.skins[lock.skin]) errs.push(`HX-UI ${tokens.version} 没有皮肤 ${lock.skin}`);
  return errs;
}
