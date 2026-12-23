// 库的边界: 只有 com.hengxin.hxui (含子包), 不引用任何使用方的代码 (如 com.hengxin.aioa), 文件名不带业务前缀。
import { readdirSync, readFileSync, statSync } from "node:fs";
import { basename, join } from "node:path";

const SRC = "hx-ui-kt/src";
const BIZ_FILE = /^(Chat|Workspace|PluginView|Agent|Home|Bus|Space|Feed|Todo|Aioa)/;
const walk = (d, o = []) => { for (const f of readdirSync(d)) { const p = join(d, f); statSync(p).isDirectory() ? walk(p, o) : f.endsWith(".kt") && o.push(p); } return o; };
const code = (t) => t.replace(/\/\*[\s\S]*?\*\//g, " ").replace(/\/\/.*$/gm, " ").replace(/"(?:\\.|[^"\\\n])*"/g, '""');

const errs = [];
for (const f of walk(SRC)) {
  const t = code(readFileSync(f, "utf8"));
  const pkg = t.match(/^\s*package\s+([\w.]+)/m)?.[1];
  if (!pkg?.startsWith("com.hengxin.hxui")) errs.push(`${f}: 包 ${pkg} 不在 com.hengxin.hxui 下`);
  if (/\bcom\.hengxin\.(?!hxui\b)\w+/.test(t)) errs.push(`${f}: 引用了库外的 com.hengxin.*`);
  if (BIZ_FILE.test(basename(f))) errs.push(`${f}: 文件名带业务前缀`);
}
if (errs.length) { console.error(errs.join("\n")); process.exit(1); }
console.log("边界检查通过");
