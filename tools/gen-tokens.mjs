// 由 tokens/ 下锁定版本的 HX-UI 令牌副本生成 HxUiTokens.kt, HxVariants.kt, HxSeedTokens.kt 与测试样例 SeedCases.kt (seed-cases.json 由 tools/seed-cases.mjs 从 HX-UI 算出)。
// node tools/gen-tokens.mjs        重新生成
// node tools/gen-tokens.mjs --check  只核对生成物与仓里一致 (CI 用)
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { existsSync } from "node:fs";
import { casesKt, seedKt, tokensKt, variantsKt } from "./theme/hx-ui-kt.mjs";

const ROOT = join(dirname(fileURLToPath(import.meta.url)), "..");
const KIT = "hx-ui-kt/src/commonMain/kotlin/com/hengxin/hxui";
const read = (p) => readFileSync(join(ROOT, p), "utf8");

const lock = JSON.parse(read("tokens/hx-ui.lock.json"));
const dir = `tokens/hx-ui-${lock.version}`;
const tokens = JSON.parse(read(`${dir}/tokens.json`));
const components = JSON.parse(read(`${dir}/components.json`));
if (tokens.version !== lock.version) throw new Error(`${dir}/tokens.json 是 ${tokens.version}, 锁的是 ${lock.version}`);

const out = {
  [`${KIT}/HxUiTokens.kt`]: tokensKt(tokens, lock.skin),
  [`${KIT}/HxVariants.kt`]: variantsKt(components),
  [`${KIT}/HxSeedTokens.kt`]: seedKt(tokens),
};
const casesPath = `${dir}/seed-cases.json`;
if (!existsSync(join(ROOT, casesPath))) throw new Error(`缺 ${casesPath}, 跑 node tools/seed-cases.mjs <HX-UI ${lock.version} 检出>`);
const cases = JSON.parse(read(casesPath));
if (cases.version !== lock.version) throw new Error(`${casesPath} 是 ${cases.version}, 锁的是 ${lock.version}`);
out["hx-ui-kt/src/commonTest/kotlin/com/hengxin/hxui/SeedCases.kt"] = casesKt(cases);
const check = process.argv.includes("--check");
let bad = 0;
for (const [p, text] of Object.entries(out)) {
  if (check) {
    if (read(p) !== text) { console.error(`${p} 与令牌副本不一致, 跑 node tools/gen-tokens.mjs`); bad++; }
  } else writeFileSync(join(ROOT, p), text);
}
if (bad) process.exit(1);
console.log(check ? "令牌生成物一致" : "已生成");
