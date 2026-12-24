#!/usr/bin/env python3
"""权限页真机实测 (#7): 在模拟器上装预览包, 逐步点权限页, 每步截图并记下系统里的授予状态。

用法: python3 tools/perm-e2e.py <apk> <输出目录>
走一遍: 相机 拒绝 -> 被拒 -> 再拒 -> 永久被拒引导 -> 去设置; 麦克风 允许 -> 已授权; 通知 允许。
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.hengxin.hxui.preview"
APK, OUT = sys.argv[1], Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
log_lines: list[str] = []


def adb(*args: str, binary: bool = False):
    r = subprocess.run(["adb", *args], capture_output=True, check=False)
    return r.stdout if binary else r.stdout.decode(errors="replace")


def log(line: str) -> None:
    print(line, flush=True)
    log_lines.append(line)


def shot(name: str) -> None:
    time.sleep(1.5)
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    log(f"截图 {name}.png")


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = adb("shell", "cat", "/sdcard/ui.xml")
    return list(ET.fromstring(xml[xml.index("<"):]).iter("node"))


def find(pred, timeout: float = 15):
    end = time.time() + timeout
    while time.time() < end:
        for n in nodes():
            if pred(n):
                return n
        time.sleep(1)
    return None


def tap(n) -> None:
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def tap_text(text: str) -> None:
    n = find(lambda n: n.get("text") == text or n.get("content-desc") == text)
    if n is None:
        raise SystemExit(f"找不到 {text}")
    tap(n)


def tap_system(*ids: str) -> str:
    n = find(lambda n: n.get("resource-id", "").split("/")[-1] in ids)
    if n is None:
        raise SystemExit(f"系统申请窗没出现 ({ids})")
    tap(n)
    return n.get("resource-id")


def has_text(text: str) -> bool:
    return find(lambda n: text in (n.get("text") or ""), timeout=8) is not None


def granted(perm: str) -> bool:
    dump = adb("shell", "dumpsys", "package", PKG)
    m = re.search(re.escape(perm) + r": granted=(\w+)", dump)
    return bool(m and m.group(1) == "true")


def check(desc: str, ok: bool) -> None:
    log(f"{'通过' if ok else '失败'}: {desc}")
    if not ok:
        failures.append(desc)


failures: list[str] = []
adb("install", "-r", APK)
adb("shell", "pm", "clear", PKG)
adb("shell", "settings", "put", "global", "animator_duration_scale", "0")
adb("shell", "am", "start", "-n", f"{PKG}/.app.MainActivity", "--es", "open", "permissions")
time.sleep(4)
shot("01-权限页-未询问")
check("相机初始为未询问 (说明卡: 需要相机权限)", has_text("需要相机权限"))

tap_text("相机")
shot("02-系统申请窗")
tap_system("permission_deny_button", "permission_deny_and_dont_ask_again_button")
shot("03-相机被拒")
check("拒一次后为被拒 (引导卡: 相机权限被拒 + 再试一次)", has_text("相机权限被拒") and has_text("再试一次"))
check("系统里相机未授予", not granted("android.permission.CAMERA"))

tap_text("再试一次")
time.sleep(1)
tap_system("permission_deny_and_dont_ask_again_button", "permission_deny_button")
shot("04-相机永久被拒引导")
check("再拒后为永久被拒 (引导卡: 相机权限已关闭 + 去设置)", has_text("相机权限已关闭") and has_text("去设置"))

tap_text("去设置")
time.sleep(2)
focus = adb("shell", "dumpsys", "activity", "activities")
shot("05-系统设置页")
check("去设置打开了本应用的系统详情页", "com.android.settings" in focus or "permissioncontroller" in focus)
adb("shell", "pm", "grant", PKG, "android.permission.CAMERA")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
time.sleep(2)
shot("06-设置里打开后回来")
check("设置里授予后回到前台自动变为已授权 (门里出现扫码卡)", has_text("相机已可用"))

tap_text("麦克风")
tap_system("permission_allow_foreground_only_button", "permission_allow_button", "permission_allow_one_time_button")
shot("07-麦克风已授权")
check("允许后麦克风为已授权", granted("android.permission.RECORD_AUDIO"))

tap_text("通知")
tap_system("permission_allow_button")
shot("08-通知已授权")
check("允许后通知为已授权", granted("android.permission.POST_NOTIFICATIONS"))

(OUT / "result.txt").write_text("\n".join(log_lines) + "\n", encoding="utf-8")
if failures:
    raise SystemExit("实测失败: " + "; ".join(failures))
print("实测全部通过")
