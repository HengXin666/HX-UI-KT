#!/usr/bin/env bash
# 从 HX-AIOA 同步 :hxui 通用层。用法: tools/sync-from-aioa.sh <HX-AIOA 检出目录>
# 现阶段 HX-AIOA 仍是开发地 (App 与整页截图测试在那边): 改动先进 HX-AIOA 的 client/android/hxui, 再同步过来。
set -euo pipefail
src=${1:?HX-AIOA 检出目录}
here=$(cd "$(dirname "$0")/.." && pwd)
a=$src/client/android
rsync -a --delete "$a/hxui/src/" "$here/hxui/src/"
cp "$a/hxui/build.gradle.kts" "$here/hxui/build.gradle.kts"
cp "$a/gradle/libs.versions.toml" "$here/gradle/libs.versions.toml"
cp "$src/docs/design/ui-spec/hx-ui-kt.md" "$here/docs/hx-ui-kt.md"
git -C "$src" rev-parse --short HEAD > "$here/AIOA_REV"
echo "已同步 HX-AIOA $(cat "$here/AIOA_REV")"
