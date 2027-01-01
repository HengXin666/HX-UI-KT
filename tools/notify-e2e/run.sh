#!/usr/bin/env bash
# 系统通知实测 (#9): 在模拟器上装预览包, 走一遍 权限引导 → 发全部样张 → 通知栏 → 点通知跳转, 截图 + dumpsys 存档。
# 用法: tools/notify-e2e/run.sh <apk> <输出目录>; CI 的 notify-e2e 任务里跑。
set -u
APK=$1; OUT=$2; PKG=com.hengxin.hxui.preview; ACT=$PKG/com.hengxin.hxui.preview.app.MainActivity
mkdir -p "$OUT"; R="$OUT/report.md"; ok=0; bad=0
pass() { echo "- ✅ $1" >> "$R"; ok=$((ok+1)); }
fail() { echo "- ❌ $1" >> "$R"; bad=$((bad+1)); }
shot() { sleep "${2:-3}"; adb exec-out screencap -p > "$OUT/$1.png"; }
# 文件 $1 (uiautomator dump) 里含文字 $2 的第一个节点的 bounds 中心, 没有就不输出
center() { python3 - "$1" "$2" <<'PY'
import re,sys
s=open(sys.argv[1],encoding='utf-8',errors='ignore').read()
for m in re.finditer(r'<node [^>]*>', s):
    n=m.group(0)
    if sys.argv[2] in n:
        b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        if b:
            x1,y1,x2,y2=map(int,b.groups()); print((x1+x2)//2,(y1+y2)//2); break
PY
}
# 界面树. 模拟器忙时系统会给别的应用 (多是桌面) 弹 "xx isn't responding", 盖住预览端, dump 只剩那个窗;
# 开头已关掉错误弹窗 (hide_error_dialogs), 还是弹了就点 "Wait" 让它等, 再重新 dump
ui() { local f="$OUT/.ui-raw.xml" i=0 xy
  while :; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb shell cat /sdcard/ui.xml > "$f"
    grep -q "isn't responding" "$f" && [ $i -lt 3 ] || break
    xy=$(center "$f" 'text="Wait"'); [ -n "$xy" ] && adb shell input tap $xy; echo "  (点掉了系统的 ANR 弹窗)" >> "$R"; sleep 1; i=$((i+1))
  done; cat "$f"; }
# 点屏幕上含某段文字的节点 (取 bounds 中心)
tap_text() { ui > "$OUT/ui.xml"; center "$OUT/ui.xml" "$1"; }
# 冷启动预览端: force-stop 会让系统发 PACKAGE_RESTARTED 广播, 通知服务收到后才撤掉本应用的全部通知, 这一步是异步的;
# 不等它送达就启动, 刚发出的通知会被这次迟到的清理一起撤掉 (CI 上偶发 "只看到 4 条" / "通知栏里没找到要点的通知")
cold_start() { adb shell am force-stop $PKG; timeout 60 adb shell am wait-for-broadcast-idle >/dev/null 2>&1 || sleep 3
  adb shell am start -W -n $ACT "$@" >/dev/null; }
# 等界面里出现某段文字 (grep -E), 最多 $2 秒, 每秒查一次; 出现后把那次的界面存到 $3 (模拟器慢时固定 sleep 会偶发漏看)
wait_ui() { local i=0; while [ $i -lt "$2" ]; do ui > "$3"; grep -qE "$1" "$3" && return 0; sleep 1; i=$((i+1)); done; return 1; }
# 等 tap_text 找到节点, 最多 $2 秒
wait_tap() { local i=0 xy=""; while [ $i -lt "$2" ]; do xy=$(tap_text "$1"); [ -n "$xy" ] && { echo "$xy"; return 0; }; sleep 1; i=$((i+1)); done; return 1; }
echo "# 系统通知实测 ($(adb shell getprop ro.build.version.release | tr -d '\r'), API $(adb shell getprop ro.build.version.sdk | tr -d '\r'))" > "$R"
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
adb shell settings put global hide_error_dialogs 1
adb install -r "$APK" >/dev/null || { fail "安装失败"; exit 1; }
pass "安装预览包"

# 1. 没权限: 通知页顶上是引导卡
adb shell pm revoke $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
adb shell am start -W -n $ACT --es hxui.demo page >/dev/null
wait_ui "通知权限未开" 20 "$OUT/ui-guide.xml"; shot 1-guide 1
grep -q "通知权限未开" "$OUT/ui-guide.xml" && pass "无权限时显示引导卡 \"通知权限未开\" + \"允许通知\"" || fail "无权限时没看到引导卡"
# 点 "允许通知" 应弹出系统授权窗
xy=$(tap_text "允许通知"); [ -n "$xy" ] && adb shell input tap $xy
wait_ui "permissioncontroller|Allow|允许" 15 "$OUT/ui-dialog.xml"; shot 1b-permission-dialog 1
grep -qiE "permissioncontroller|Allow|允许" "$OUT/ui-dialog.xml" && pass "点 \"允许通知\" 弹出系统授权窗" || fail "没弹出系统授权窗"
xy=$(tap_text 'text="Allow"'); [ -z "$xy" ] && xy=$(tap_text 'text="允许"'); [ -n "$xy" ] && adb shell input tap $xy
sleep 2
adb shell dumpsys package $PKG | grep -q "POST_NOTIFICATIONS: granted=true" && pass "在授权窗点允许后权限已授予" || { adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS; fail "授权窗没点上, 改用 pm grant"; }
shot 1c-after-grant 2
ui > "$OUT/ui-after.xml"
grep -q "通知权限未开" "$OUT/ui-after.xml" && fail "授权后引导卡还在" || pass "授权后引导卡自动消失"

# 2. 发全部样张
cold_start --es hxui.demo all
shot 2-page 4
# 组摘要由系统稍后补上: 最多等 10 秒, 直到 demo.room 组里出现带 FLAG_GROUP_SUMMARY 的那条
for _ in 1 2 3 4 5 6 7 8 9 10; do
  adb shell dumpsys notification --noredact > "$OUT/dumpsys-notification.txt"
  python3 - "$OUT/dumpsys-notification.txt" <<'PY' && break
import re,sys
s=open(sys.argv[1],encoding='utf-8',errors='ignore').read()
for b in re.split(r'NotificationRecord\(', s)[1:]:
    f=re.search(r'\n\s*flags=0x([0-9a-fA-F]+)', b); g=re.search(r'groupKey=\S*demo\.room', b)
    if f and g and int(f.group(1),16) & 0x200: sys.exit(0)
sys.exit(1)
PY
  sleep 1
done
D="$OUT/dumpsys-notification.txt"
n=$(grep -c "NotificationRecord(.*pkg=$PKG" "$D"); echo "  (通知栏里本应用记录 $n 条)" >> "$R"
[ "$n" -ge 8 ] && pass "发出 $n 条 (普通, 大文本, 大图, 进度, 带按钮, 分组 3 条 + 组摘要)" || fail "只看到 $n 条通知"
for ch in "demo.chat:4" "demo.remind:3" "demo.download:2"; do
  id=${ch%%:*}; imp=${ch##*:}
  grep -E "mId='$id'.*mImportance=$imp|id=$id.*importance=$imp" "$D" >/dev/null && pass "渠道 $id 重要程度 $imp" || fail "渠道 $id 重要程度不是 $imp"
done
grep -q "android.bigText" "$D" && pass "大文本样式 (BigTextStyle)" || fail "没找到大文本"
grep -qE "android.picture|BigPictureStyle" "$D" && pass "大图样式 (BigPictureStyle)" || fail "没找到大图"
grep -qE "android.progress=(Integer \()?60" "$D" && pass "进度 60%" || fail "没找到进度 60"
grep -qE "actions=2|去审阅" "$D" && pass "带 2 个操作按钮" || fail "没找到操作按钮"
grep -q "groupKey=.*demo.room" "$D" && pass "分组 demo.room" || fail "没找到分组"
# dumpsys 里 flags 是十六进制 (如 0x210), FLAG_GROUP_SUMMARY = 0x200; 找 demo.room 组里带这一位的那条
python3 - "$D" <<'PY' && pass "自动补了组摘要" || fail "没找到组摘要"
import re,sys
s=open(sys.argv[1],encoding='utf-8',errors='ignore').read()
for b in re.split(r'NotificationRecord\(', s)[1:]:
    f=re.search(r'\n\s*flags=0x([0-9a-fA-F]+)', b); g=re.search(r'groupKey=\S*demo\.room', b)
    if f and g and int(f.group(1),16) & 0x200: sys.exit(0)
sys.exit(1)
PY

# 3. 通知栏
adb shell cmd statusbar expand-notifications; shot 3-shade 3
# 再往下拉一次, 展开第一条
adb shell input swipe 540 600 540 1500 300; shot 3b-shade-expanded 2

# 4. 点通知: 回到通知页, 显示路由
# 同一应用有 4 条以上不带分组的通知时, 系统会把它们自动收进 ranker_group, 那一叠的点击跳的是启动页 (不带路由);
# 所以先 force-stop 清掉全部通知 (cold_start 等清理送达), 只发一条普通通知再点
cold_start --es hxui.demo plain; sleep 1; adb shell input keyevent KEYCODE_HOME; sleep 1
adb shell cmd statusbar expand-notifications; sleep 2
xy=$(wait_tap "今晚八点开会" 10)
if [ -n "$xy" ]; then adb shell input tap $xy; shot 4-tapped 3; ui > "$OUT/ui-tapped.xml"
  grep -q "notify/plain" "$OUT/ui-tapped.xml" && pass "点通知回到预览端, 收到路由 notify/plain" || fail "点通知后没看到路由"
else fail "通知栏里没找到要点的通知"; fi

# 5. 渠道被关: 引导卡变成 "这类通知被关掉了"
adb shell cmd notification set_channel_importance $PKG demo.chat 0 2>/dev/null || adb shell cmd notification disallow_channel $PKG demo.chat 2>/dev/null
echo "- 关掉 demo.chat 渠道后: $(adb shell dumpsys notification | grep -oE "mId='demo.chat'[^}]*mImportance=[0-9]" | head -1)" >> "$R"

echo "" >> "$R"; echo "**通过 $ok, 失败 $bad**" >> "$R"
cat "$R"
[ "$bad" -eq 0 ]
