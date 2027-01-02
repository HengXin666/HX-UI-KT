# HX-UI-KT

[HX-UI](https://github.com/HengXin666/HX-UI) 的 Compose Multiplatform 实现 (安卓 + 桌面): 令牌, 动效 (`HxMotion`), 与业务无关的基础件和图表。包名 `com.hengxin.hxui`, 主题入口 `HxTheme`。令牌只认锁定的 HX-UI 2.34.0 (`tokens/`), 含 seed 皮肤, 窗口材质与基准字号。

## 引用

不用令牌, 加一个 Maven 仓库即可:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://hengxin666.github.io/HX-UI-KT/maven")
    }
}

// build.gradle.kts (KMP 的 commonMain, 或安卓 / 桌面模块)
dependencies {
    implementation("io.github.hengxin666:hx-ui-kt:0.8.0")
}
```

```kotlin
HxTheme(Appearance(dark = true)) { HxButton("OK", onClick = {}) }
// 使用方自己的皮肤经 overrides 注入, 不进库
HxTheme(appearance, overrides = HxSkin(myLight, myDark)) { ... }
```

### seed 主题, 材质与字号 (0.5.0 起, HX-UI 2.33.0)

14 个 seed 加对比度推出整套颜色, 与 Web 的 `data-skin="seed"` 逐位一致 (规范 `docs/hx-ui-kt.md` 9.2)。

```kotlin
val nord = HxSeeds.of(themeFile.dark.seeds)                  // 主题文件 (hxTheme 1) 的 14 个 seed, #RRGGBB(AA)
HxTheme(Appearance(dark = true, seed = HxSeedTheme(nord, contrast = 0.5), look = HxShellLook.Inset, fontSize = 13)) { ... }
HxSeedTheme.from3(HxSeedInput(bg = "#2e3440", fg = "#eceff4", accent = "#88c0d0"))   // 只给三色
HxSeed.derive(nord, 0.5)                                       // HX-UI 变量名 -> hex, 给非 Compose 的地方
Aioa.tokens.shell.level.sheetGap; Aioa.tokens.type.sm          // 材质数值与字号阶
```

### 数据件: 静 (0.6.0 起)

图表与用量件按一套画法出图: 历史中性灰, 只有 "现在" 是主字色, 警告 / 严重色只在过线时出现; 条是连续细条, 线与柱都能按住读数, 不描线不荧光。颜色只经 `stillInk()` 取, 传进件的颜色只认警告与严重色, 其余按灰阶画。规则见 `docs/hx-ui-kt.md` 7.1。

外观里用户能换的几项收在 `HxLook`: 字体 (Inter / Geist), 线条风格 (荧光 / 平, 默认荧光), 线条颜色 (默认青 #4FE0C0), 走势数字卡布局 (A 数字在上 / B 走势作底), 数字卡是否显示坐标轴 (默认显示)。`Appearance(hxLook = ...)` 下发, App 的设置页直接放 `HxLookSettings(look, onChange)`, 存取用 `look.encode()` / `HxLook.decode()`。见 `docs/hx-ui-kt.md` 7.3。

```kotlin
Meter(0.86f)                                       // 过 80% 自动警告色, 过 90% 严重色
TickMeter(listOf(TickPart(.82f, c.text, "2xx"), TickPart(.02f, c.danger, "5xx")))   // 只有 5xx 着色
FocusBars(perHour, labels = hours)                // 历史深灰, 当前一根主字色, 按住逐根读数
```

静皮肤 (可选, 深浅两套) 与照新稿拼整屏的版式件 (`StillStat` 大数字块, `QuotaRow` 额度行, `MeterRows` 用量行, `AlertRow` 告警行, `LaneChart` 时间轴, `LineTabs` / `StillSegment` / `CapsuleButton`) 见 `docs/hx-ui-kt.md` 7.2:

```kotlin
HxTheme(Appearance(dark = true), HxStillSkin) {
    StillStat("36.4", label = "CPU", unit = "%", caption = "4 核 · 负载 1.42", trailing = { MiniSpark(cpu, height = 64.dp, tip = { "${cpu[it]}%" }) })
    QuotaRow("Workers 请求", 0.41f, caption = "41,022 / 100,000 次 · 按现在的速度，到重置约用到 78%")
}
```

0.6.0 删了的参数: `Meter` / `UsageBar` 的 `segments`, `TickMeter` 的 `ticks` / `gap`, `RankBars` 的 `ticks`, 各图表的 `delayMs`, `HeatCells` / `HeatScale` / `Heatmap` 的颜色, `RadialBars` 的 `from` / `to`, `StackBars` 的 `lineColor`; `Neon.kt` 删掉, 荧光改为 `Glow.kt` 的可选线条风格 (`ChartStyle.Glow`)。

### 动图头像 (0.4.0 起)

头像这类必裁的用途选到 GIF 时, 裁剪页多一个 "保留动画" 开关 (默认开, 旋转过只能存静图); 开着就把取景矩形交给平台那一半逐帧裁, 交出仍会动的 `image/gif`。GIF 编解码不进库, 由使用方实现 `cropAnimated`, 返回 null 时退回静图。

```kotlin
class MySource : KitImageSource {
    // rect 在 size 大小的摆正位图上 (就是 KitSourceImage.bitmap), 原文件更大时自己按比例换算
    override suspend fun cropAnimated(raw: ByteArray, rect: IntRect, size: IntSize, edge: Int): ByteArray? = myGifCrop(raw, rect, size, edge)
    ...
}
val picked = pick(KitPickOptions(KitCrop.Avatar, animated = true)).firstOrNull()   // picked.mime 是 image/gif 或 image/webp
```

### 系统通知 (安卓, 0.3.0 起)

渠道, 五种样式 (普通 / 大文本 / 大图 / 进度 / 带按钮), 重要程度与分组, 点击跳转, 权限前置检查与引导。使用方在清单里声明 `POST_NOTIFICATIONS` (库不声明权限), 运行时权限走库的权限管理 (`HxPermission.Notifications`); 自带单色小图标。

```kotlin
val n = rememberHxNotifier()                 // 服务 / Worker 里: HxNotify.of(context)
HxNotifyGate(n)                               // 没权限 / 被关时的提示卡, 开了就不画
n.channels(
    HxChannel("chat", "消息", HxImportance.High, group = "social", groupName = "社交"),
    HxChannel("download", "下载", HxImportance.Low),
)
n.postOrAsk(HxNotice("小漪", "今晚八点开会", channel = "chat", route = "chat/42"))   // 没权限就去开, 有就发
n.post(HxNotice("周报", "展开看全文", style = HxNoticeStyle.BigText(full)))
n.post(HxNotice("大图", style = HxNoticeStyle.BigPicture(imageBitmap)))
val id = n.post(HxNotice("下载中", channel = "download", style = HxNoticeStyle.Progress(0.3f)))
n.post(HxNotice("下载中", channel = "download", style = HxNoticeStyle.Progress(0.8f), id = id))  // 同 id 更新
n.post(HxNotice("PR #8", actions = listOf(HxNoticeAction("去审阅", "pr/8")), group = "pr"))  // 同组两条起自动补摘要

// 启动页 (launchMode singleTop) 里接点击: onCreate / onNewIntent
intent.hxNotifyRoute()?.let { route -> navigate(route) }
```

`n.status` 是 Compose 状态 (Ready / NeedsPermission / AppBlocked / ChannelBlocked / Unsupported), 从系统设置回来自动刷新; `n.request()` 能弹授权窗就弹, 拒过两次后进应用通知设置, 渠道被关进渠道设置。桌面端恒为 Unsupported, `post` 返回 -1。

### 聊天与 Agent 协作件: 静 (0.7.0 起)

回答无气泡纯排版, 过程收成一行步骤, Agent 之间的交接收成一行, 证据链与需要你的卡; 弹层与详情页从触发它的行或岛容器变换长出来。颜色只从令牌派生, 不加令牌; 西文与数字跟 `HxLook.font` (默认 Inter)。规则见 `docs/hx-ui-kt.md` 11。

```kotlin
HxAnswer("Codex", role = "负责人") {
    HxAnswerText("收到。先做协议和服务端。")
    HxHandoff("委派 Claude Code", summary = "安卓证据链", trailing = "第 2 轮", anchor = hand) { open = true }
    HxLiveStep(HxLive("在跑服务端测试", "第 3 步，共 5 步"))
}
HxTrace("3 步，用时 15 秒", steps)                       // 收起一行, 点开细线时间线
HxRiseSheet(open, { open = false }, anchor = hand) { HxSheetHeader("Codex → Claude Code"); HxDialogue(entries) }
```

同一个弹层要单独一个窗口层 (返回键关, 遮罩盖住状态栏; 使用方不许自己开 `Dialog` 时) 用 `KitOverlay` 的 `Rise` (0.7.2 起): 实底面色, 顶边默认在状态栏下 68 (`SheetMetrics.THREAD_TOP`), `top = null` 按内容高贴底, `skin` 换皮 (如 `HxStillSkin`), `handle = false` 不画抓手。外观的聊天样式多了 `ChatLook.Still` (静, key `still`)。

```kotlin
if (open) KitOverlay({ open = false }, KitOverlayKind.Rise, skin = HxStillSkin) { HxSheetHeader("Codex → Claude Code"); HxDialogue(entries) }
if (working) KitOverlay({ working = false }, KitOverlayKind.Rise, top = null) { HxSheetHeader("在干活"); HxWorkerList(rows) }
```

本地联调 (改库的同时看使用方): 在使用方的 `settings.gradle.kts` 里 `includeBuild("../HX-UI-KT")`, Gradle 用本地源码替换 `io.github.hengxin666:hx-ui-kt`, 不用子模块。

## 仓库

| 目录 | 内容 |
|---|---|
| `hx-ui-kt/` | 库 (KMP: `androidTarget` + `jvm("desktop")`) |
| `preview-ui/` `preview/` | 安卓预览端: 组件, 令牌, 动效, 系统通知都能点开体验。`./gradlew :preview:assembleRelease` 出可安装包; 各页截图 `:gallery:previewShots` (桌面按手机尺寸画同一份页面) |
| `gallery/` | 桌面画廊: `./gradlew :gallery:run -PdesktopOnly=true`; 截图 `:gallery:screenshots` |
| `tokens/` | 锁定版本的 HX-UI 令牌副本 (`hx-ui.lock.json` + `hx-ui-2.33.0/`, 含 seed 推导样例 `seed-cases.json`) |
| `tools/` | `notify-e2e/run.sh` (模拟器上的通知实测, CI 的 notify-e2e 任务), `gen-tokens.mjs` (由令牌副本生成 `HxUiTokens.kt` `HxVariants.kt` `HxSeedTokens.kt` 与测试样例, `--check` 核对), `seed-cases.mjs` (升 HX-UI 时用 HX-UI 自己的 seed 函数重算样例), `check-boundary.mjs` (库不引用使用方代码) |
| `docs/` | 视觉与动效规范 `hx-ui-kt.md`, 发布 `publishing.md` |

## 构建

```sh
./gradlew -PdesktopOnly=true :hx-ui-kt:compileKotlinDesktop :gallery:screenshots   # 不需要安卓 SDK
./gradlew :hx-ui-kt:assemble                                                       # 含安卓
```

## 许可

Apache-2.0。自带字体 Inter 子集按 SIL OFL 1.1 (`hx-ui-kt/src/commonMain/composeResources/files/INTER-OFL.txt`)。
