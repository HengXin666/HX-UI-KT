#!/usr/bin/env bash
# 走势卡纵轴实测 (HX-AIOA#2642): 模拟器上装预览包, 打开 --es hxui.demo stat (静 深 / 浅各两张走势卡), 截图存档。
# 桌面截图画不出安卓画笔的状态 (描边样式会不会串到填字), 这里看的是安卓上真画出来的刻度字。
# 用法: tools/stat-e2e/run.sh <apk> <输出目录>; CI 的 stat-e2e 任务里跑。
set -u
APK=$1; OUT=$2; PKG=com.hengxin.hxui.preview; ACT=$PKG/com.hengxin.hxui.preview.app.MainActivity
mkdir -p "$OUT"; R="$OUT/report.md"
echo "# 走势卡纵轴实测 ($(adb shell getprop ro.build.version.release | tr -d '\r'), API $(adb shell getprop ro.build.version.sdk | tr -d '\r'), $(adb shell wm density | tr -d '\r'))" > "$R"
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
adb shell settings put global hide_error_dialogs 1
adb install -r "$APK" >/dev/null || { echo "- ❌ 安装失败" >> "$R"; exit 1; }
adb shell am start -W -n $ACT --es hxui.demo stat >/dev/null
sleep 8
adb exec-out screencap -p > "$OUT/stat-axis.png"
[ -s "$OUT/stat-axis.png" ] && echo "- ✅ 截图 stat-axis.png (上半静深, 下半静浅; 每半 A 一张 B 一张)" >> "$R" || { echo "- ❌ 没截到图" >> "$R"; exit 1; }
