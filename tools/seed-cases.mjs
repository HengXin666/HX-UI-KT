// 用 HX-UI 自己的 seed 纯函数 (src/hooks/seed-theme.ts) 算一批样例, 写成 tokens/hx-ui-<版本>/seed-cases.json;
// HxSeed.kt 是同一套公式的 Kotlin 移植, gen-tokens.mjs 把这份样例生成成 commonTest 的 SeedCases.kt, 测试逐个对色值。
// 升 HX-UI 时跑: node tools/seed-cases.mjs <HX-UI 检出 (锁定的 tag)>   (Node 22.6+, 直接跑 .ts)
import { readFileSync, writeFileSync } from "node:fs";
import { register } from "node:module";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const ROOT = join(dirname(fileURLToPath(import.meta.url)), "..");
const hx = resolve(process.argv[2] ?? "");
const pkg = JSON.parse(readFileSync(join(hx, "package.json"), "utf8"));
const lock = JSON.parse(readFileSync(join(ROOT, "tokens/hx-ui.lock.json"), "utf8"));
if (pkg.version !== lock.version) throw new Error(`${hx} 是 HX-UI ${pkg.version}, 锁的是 ${lock.version}`);

// src 里的模块省略 .ts 后缀 (同 HX-UI scripts/export-tokens.ts)
register(
  "data:text/javascript," +
    encodeURIComponent(`export async function resolve(s, c, n) { try { return await n(s, c); } catch (e) {
  if (s.startsWith(".") && !/\\.[cm]?[jt]sx?$/.test(s)) return n(s + ".ts", c); throw e; } }`),
);
const S = await import(pathToFileURL(join(hx, "src/hooks/seed-theme.ts")).href);

// 三色输入: 默认两档, 常见深色配色, 前景偏暗 (次文字要往前景收), 近灰强调色 (图表 chart-1 用色板), 强调色撞色板色相, 浅色
const THREE = [
  ["default-dark", S.SEED_DEFAULT_INPUT.dark],
  ["default-light", S.SEED_DEFAULT_INPUT.light],
  ["nord", { bg: "#2e3440", fg: "#eceff4", accent: "#88c0d0" }],
  ["one-dark", { bg: "#282c34", fg: "#abb2bf", accent: "#61afef" }],
  ["gruvbox", { bg: "#282828", fg: "#d4be98", accent: "#a9b665" }],
  ["aioa-gray", { bg: "#1d2127", fg: "#edeef2", accent: "#e4e4e7" }],
  ["teal-hit", { bg: "#101418", fg: "#e8eaed", accent: "#00b9b2" }],
  ["solarized-light", { bg: "#fdf6e3", fg: "#586e75", accent: "#268bd2" }],
];
const CONTRASTS = [0, 0.5, 1];
// 直接给满 14 个 seed 的主题文件 (HX-AIOA hxTheme 1 的 Nord 样例)
const NORD14 = {
  canvas: "#242933", sidebar: "#272C36", sheet: "#2E3440", card: "#3B4252", border: "#ECEFF41F",
  text: "#ECEFF4", textMuted: "#A3ABB9", accent: "#88C0D0", accentText: "#2E3440", link: "#81A1C1",
  success: "#A3BE8C", warning: "#EBCB8B", danger: "#BF616A", codeBg: "#2B303B",
};

const cases = [];
for (const [name, input] of THREE) {
  for (const k of CONTRASTS) {
    const seeds = S.seedsFrom3(input, k);
    const c = S.themeContrast(seeds, k);
    cases.push({ name: `${name}@${k}`, input, contrast: k, mode: S.seedModeOf(input.bg), seeds, tokens: S.deriveSeedTokens(seeds, k), failed: c.failed });
  }
}
for (const k of CONTRASTS) {
  const c = S.themeContrast(NORD14, k);
  cases.push({ name: `nord14@${k}`, input: null, contrast: k, mode: "dark", seeds: NORD14, tokens: S.deriveSeedTokens(NORD14, k), failed: c.failed });
}
const out = { $source: `HX-UI ${pkg.version} src/hooks/seed-theme.ts`, version: pkg.version, keys: S.SEED_KEYS, cases };
const path = join(ROOT, `tokens/hx-ui-${pkg.version}/seed-cases.json`);
writeFileSync(path, JSON.stringify(out, null, 2) + "\n");
console.log(`${cases.length} 例 -> ${path}`);
