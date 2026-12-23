# HX-UI-KT

[HX-UI](https://github.com/HengXin666/HX-UI) 的安卓版: Kotlin + Compose Multiplatform (安卓与桌面) 组件库。和 HX-UI (React)、[HX-UI-Qt](https://github.com/HengXin666/HX-UI-Qt) (Qt Quick) 是同一套设计语言: 现代, 简洁, 每个组件都带动效。HX-AIOA 安卓端的界面都从这里取件。

![主要界面](docs/screenshots/main.png)

## 设计

完整规范见 [docs/hx-ui-kt.md](docs/hx-ui-kt.md)。

- **颜色**: 近黑实色底 `#0B0B0D`, 三档表面 (卡 `#141417`, 浮层 `#1B1B1F`, 次要底 `#232328`), 白 7% 发丝边; 字 `#F4F4F5 / #A1A1AA / #6E6E76`。品牌色靛蓝 `#8B8DF9` (另有 Ink 黑白一档), 只给主操作、选中、未读和发送。不发光, 壁纸是可选项。
- **字体**: Inter + Noto Sans SC, 数字等宽; 28 / 22 / 17 / 15 / 13 / 12 sp, 字重 400 / 500 / 600。
- **间距**: 4dp 网格, 页边 16, 触控区 ≥ 48, 列表行 ≥ 56。
- **圆角**: 标签 6, 控件 10, 选中行 12, 卡片 16, 弹层 24, 胶囊全圆; 连续曲率 (squircle)。
- **动效**: 统一走 `HxMotion` 弹簧令牌: 按下缩放回弹, 选中块滑动, 列表淡入上移, 弹层从入口升起, 页面推入与预测性返回; 系统关动画时落到终态。

![弹层升起, 每 60ms 一帧](docs/screenshots/motion-sheet.png)

## 用法

```kotlin
AioaTheme(Appearance(dark = true, kt = HxKtSkin.Indigo)) {
    KitRowGroup {
        KitRow("通知", value = "已开", onClick = { })
    }
    HxButton("批准一次", onClick = { })
}
```

令牌: `HxKt` (中性阶与品牌色), `HxUiTokens` (由 HX-UI tokens 生成), `Spec` / `Squircle` (尺寸与形状), `HxMotion` (动效)。件: `HxButton`, `KitRow`, `Tabs`, `Sheet`, `KitMenu`, `KitConfirm`, `Field`, `KitInlineEdit`, `KitImageViewer`, 图表等。

## 构建

需要 JDK 17。

```bash
./gradlew :hxui:compileKotlinDesktop -PdesktopOnly=true   # 只编桌面目标, 不需要安卓 SDK
./gradlew :hxui:assemble                                  # 安卓 + 桌面 (需要安卓 SDK)
```

## 和 HX-AIOA 的关系

现阶段 HX-AIOA 仍是开发地 (App、业务件 `:ui` 与整页截图测试在那边): 通用层先在 HX-AIOA 的 `client/android/hxui` 改, 再用 `tools/sync-from-aioa.sh` 同步过来, `AIOA_REV` 记着同步到的提交。包名暂时沿用 `com.hengxin.aioa.kit`。

## License

Apache-2.0。字体 Inter 为 SIL OFL 1.1 (`hxui/src/commonMain/composeResources/files/INTER-OFL.txt`)。
