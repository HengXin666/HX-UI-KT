# HX-UI-KT: 安卓的 HX-UI 设计规范

> 状态: 定稿中 (#1107)。主人看定稿截图点头后才算定稿; 截图出自 `HxKtShotTest` (`ui/build/outputs/roborazzi/hxkt/`)。组件对照表与路线图仍看 `hx-ktui.md`, 本文只定视觉与动效。

## 1. 要解决什么

主人原话: 组件难看, 东西不统一, 没动效; 布局满意不动 (入口直接聊天, 下方工作区和项目, 左下添加, 右下信息)。现状的问题出在材质和颜色, 不在布局:

| 现状 | 问题 | HX-UI-KT |
| --- | --- | --- |
| 彩色渐变壁纸 + 半透明琉璃 | 每页底色不一样, 字压在花底上发灰, 层级靠模糊猜 | 近黑实色底 + 三档实色表面, 层级一眼可见 |
| 主色铺大块 (批准键, 分段, 选中行) | 颜色太多, 视线没有落点 | 一个品牌色, 只给主操作, 选中, 未读 |
| 品牌微光, 投影, 描边混用 | 同一种卡三种边 | 只有发丝边 (白 7%), 浮层才有投影, 不发光 |
| 聊天页与首页两套底 | 进出聊天像换了个 App | 全 App 同一套中性阶 |

## 2. 调研结论 (2026-12)

- Material 3 Expressive (2025-05): 动效改用弹簧 (spatial 管位置与大小, effects 管颜色与透明度), 圆角新增 20 / 32 / 48 档, 强调靠字重与尺寸对比而不是更多颜色。
- Linear 移动端 / ChatGPT / Telegram 的共同点: 近黑底 (不用纯黑, 不用花底), 层级靠亮度台阶与发丝边, 品牌色是 "特权" 只点在主操作上, 4dp 网格, 页边 16, 按下 100-150ms 内给反馈, 动效快而不弹。
- Apple HIG: 动效要有目的, 跟手; 系统 "减少动态效果" 时落到终态。
- HX-UI (ink 皮) 与 HX-UI-Qt: 同一份 `tokens.json` 出色, 圆角, 时长; Qt 版 "calm, dense, rounded", 近黑底 + 抬高一档的卡 + 发丝边, 主题时长处处可用, 空闲不动画。HX-UI-KT 跟它们一脉, 只把桌面的密度换成手机的触控尺寸。

## 3. 颜色

中性阶 (深色, 只做深色):

| 令牌 | 值 | 用途 |
| --- | --- | --- |
| `background` | `#0B0B0D` | 页底, 聊天底 |
| `surface` (card) | `#141417` | 列表组, 卡片, 停靠岛 |
| `popover` | `#1B1B1F` | 弹层, 菜单, 对话框 |
| `surfaceAlt` (muted) | `#232328` | 输入框底, 次要键, 时间分隔 |
| `border` | `#26262B` | 分隔线 |
| `hairline` | 白 7% | 表面的发丝边 |
| `text` / `textSecondary` / `textTertiary` | `#F4F4F5` / `#A1A1AA` / `#6E6E76` | 主字 / 次字 / 时间与占位 |

品牌色两档待主人选 (截图各出一套): **Ink** `#F4F4F5` (同 HX-UI 锁定的 ink 皮, 黑白, 主键白底黑字) 与 **Indigo** `#8B8DF9` (同 HX-UI-Qt 默认, 主键靛底黑字)。第三色 (名字, @我) 琥珀 `#F5AE39`。语义色照 HX-UI dark: 成功 `#42C070`, 警告 `#F5AE39`, 危险 `#FC5855`, 信息 `#4BA3F7`。

规则: 品牌色只用在主操作, 选中态 (14% 淡底), 未读计数, 发送键; 语义色只点在圆点, 图标, 标题上, 不铺大块; 壁纸改成设置里的可选项, 默认关。

## 4. 字体

Inter + Noto Sans SC (中文), 数字等宽 (`tnum`)。字号只走 `Text` 档位, 字重只用 400 / 500 / 600:

| 档 | sp | 字重 | 用途 |
| --- | --- | --- | --- |
| 大标题 | 28 | 600 | 首页标题 (私聊, 项目名) |
| 标题 | 22 | 600 | 弹层标题 |
| 小标题 | 17 | 600 | 页头, 卡片标题 |
| 正文 | 15 | 400 | 列表主字, 消息 (行高 1.45) |
| 次行 | 13 | 400 | 列表次行, 说明 |
| 注 | 12 / 11 | 500 | 时间, 标签, 分组名 |

层级靠字重与灰阶, 一屏不超过三种字号。

## 5. 间距与尺寸

4dp 网格: 4 / 8 / 12 / 16 / 20 / 24 / 32。页边 16, 组间 24, 组内行间 0 (行内上下 12), 卡片内边 16。触控区不小于 48, 列表行至少 56, 头像 40 (列表) / 32 (聊天)。

## 6. 圆角

同 HX-UI `Radius` (sm 8 / md 10 / lg 12 / xl 16 / 2xl 22) 换成手机档, 嵌套时外圆角 = 内圆角 + 间距:

| 档 | dp | 用途 |
| --- | --- | --- |
| tag | 6 | 标签, 角标 |
| control | 10 | 按钮, 输入框, 分段 |
| row | 12 | 选中行, 菜单项 |
| container | 16 | 列表组, 卡片 |
| overlay | 24 | 弹层顶角, 对话框 |
| pill | 全圆 | 停靠岛, 搜索, 胶囊 |

形状仍用连续曲率 `SquircleShape`。

## 7. 动效

所有可交互件都有动效, 统一走 `Springs` 六档 (不写时长常数), 系统关动画 (`LocalReduceMotion`) 时一律落到终态:

| 场景 | 动效 | 弹簧 |
| --- | --- | --- |
| 按下 (行, 按钮, 岛) | 缩到 0.97 + 淡底 8%, 松手回弹 | `press` |
| 开关, 分段, 勾选, 页签 | 滑块与选中底跟手移动, 颜色淡变 | `snappy` |
| 列表出现, 新消息 | 淡入 + 上移 8dp, 逐行错开 30ms (最多 8 行) | `smooth` |
| 弹层 (新建, 切换, 信息) | 从对应的岛处升起, 遮罩淡入; 下拉跟手, 松手按速度收起 | `page` |
| 页面推入 / 返回 | 新页从右滑入 30%, 旧页压暗; 预测性返回跟手 | `page` |
| 发送, 计数变化 | 轻回弹 (数字滚动) | `bouncy` |
| 换品牌色, 进出项目 | 颜色与底 500ms 淡变 | `gentle` |

`snappy` `smooth` `bouncy` `gentle` 与 `HxMotion.easeOut` 来自 HX-UI 令牌 (`tokens.json` 的 `motion.spring` 与 `motion.easing.out`, 生成到 `HxUi.Spring` / `HxUi.Easing`), 和 Web 的 `spring.*` 同一份手感: 响应 0.246 / 0.39 / 0.36 / 0.6 秒, 阻尼比 0.83 / 0.93 / 0.46 / 1, `stiffness = (2π / 响应)²`。`press` 与 `page` 只在本库。0.8.0 起 (HX-UI 2.34.0): snappy 比原来快 (0.30 → 0.25 秒), bouncy 更弹 (ζ 0.7 → 0.46), easeOut 由 (0.23, 1, 0.32, 1) 改为令牌的 (0.22, 1, 0.36, 1)。

不做: 光效, 呼吸, 空闲时循环动画 (加载转圈除外)。

## 7.1 数据件: 静 (#16)

主人要监控与可视化页 "以数据为准", 看得到, 读得懂, 摸得到; 原来同一屏混着分段格子条, 荧光线, 彩虹分类色和 1 秒的描线入场。数据件 (图表, 用量, 状态格) 的颜色只经 `Still.kt` 的 `stillInk()` 取, 调用方传的颜色只认警告与严重:

| 角色 | 取法 | 用途 |
| --- | --- | --- |
| `hist` | 面到主字色 15% | 历史柱 |
| `line` | 面到主字色 61% | 历史线, 正常的占用条 |
| `now` | 主字色 | "现在" 那一点 / 那一根, 读数气泡底 |
| `track` / `hair` | 图表墨色的空轨与网格 | 条的底, 发丝线 |
| `warn` / `crit` | 警告 / 危险令牌 | 只在过线时: 用量到 80% 警告, 到 90% 或失败 / 5xx 严重 |

- 条: 连续细条 4dp (重点 6dp), 圆头, 空轨打底; 不分段, 不彩虹 (`Meter` `UsageBar` `TickMeter`)。占比 (状态码) 是一根堆叠条 + 灰阶图例, 只有失败段着色。
- 线: 历史灰线 + 极淡渐隐面 (主字色 14%), 末端一个主字色点; 柱: 历史深灰, 只有当前那根是主字色; 状态格正常是灰, 只有降级 / 宕机着色; 热力格是空格到主字色的灰阶。
- 多系列要按图例认颜色 (一张图七八条系列, 如 HX-AIOA 的 GitHub 走势详细图): 灰阶分不开, 用 `chartPalette().hues` / `hue(i)` (0.7.3 起): HX-UI 2.33 分类色板 (靛 青 琥珀 品红 绿), 彩度乘 `CHART_HUE_MUTE` (0.7), 对底补到 3:1。只给图表系列, 界面件 (头像, 标签, 光环) 不用; 单系列, 数据卡与 `stillInk()` 画的件在 平 下照旧灰阶 (荧光下见 7.3)。
- 数字: `BigNumber` 中等字重, 字距收紧, 小灰单位; 层级靠 "大数字 → 一句人话 → 细节", 不靠颜色。
- 交互: 折线与柱图都能按住或横拖读数 (`ChartRead.kt`, 竖着滑让给外层滚动, 点一下照常进下一层)。
- 动效: 首帧直接画出, 不描线, 不呼吸; 荧光线回来了但做成可选的线条风格 (7.3); 数值变化走 `HxMotion` (占用条与环 `smooth`, 数字 180ms 滚过去)。

### 7.2 静皮肤与版式件

`HxTheme(Appearance(dark = true 或 false), HxStillSkin)` 换成静的中性阶 (深: 底 #121315 / 面 #1B1C1F / 次面 #232427 / 空轨 #2A2B2F / 主字 #EDEDEB; 浅: #F6F6F4 / #FFFFFF / #EDEDEA / #E4E4E0 / #17181A), 主按钮是主字色实心胶囊, 次按钮是次面胶囊, 朱色只给 "需要你" 与严重。默认皮不变, 静是可选的。

版式件 (`StillParts.kt` `StillControls.kt`), 都照新稿 v4 的 CSS 量出来, 整屏与展板逐 dp 对齐 (差 1-2dp, 来自 Inter 与 Geist 的字形度量):

| 件 | 新稿 | 用途 |
| --- | --- | --- |
| `StillText` | 各处 `line-height:1` | 单行字行高等于字号, 中英混排不被回退字体撑高 |
| `RollingNumber` / `StillStat` | `big` `pair` `hero2` | 大数字 (逐位滚动) + 小灰标签 + 一句人话, 右侧可放迷你走势, 下方可放占用条 |
| `StatRow` | `quad` | 一排小读数 |
| `StillSection` / `StillBlock` / `HairLine` / `SectionHead` | `sec2` `blk` 发丝线 `bh` | 区块靠留白与发丝线分, 弹层里用页底色圆角块, 不叠卡中卡 |
| `QuotaRow` / `MeterRows` | `q` `kv3` | 额度行 (6dp 条 + 人话), 设备用量行 |
| `AlertRow` / `HairList` | `al` | 告警行: 语义色小点 + 两行字 + › |
| `LaneChart` | `tl` | Agent 时间轴: 泳道发丝线, 12dp 灰段, 朱色现在线伸出泳道底 |
| `LineTabs` / `StillSegment` / `CapsuleButton` | `seg2` `sseg` `pri` `sec` | 下划线页签, 胶囊分段, 胶囊按钮 |
| `AreaTrend` | 走势 | 多系列, 空值断开, 参考线虚线, 按住读每个系列 |

预览端 "组件 → 数据 · 静" 里有每个件和照展板拼的三屏 (需要你 · 数据, 主机详情, CF 额度); `:gallery:previewShots` 按 390x844dp 出 `still-{bell,host,cf,page}-{dark,light}.png`, 可与展板裁图并排。

### 7.3 外观设置: 字体, 线条风格, 线条颜色, 数字卡布局, 坐标轴 (#16)

主人 2027-01-01: 讨厌 "大数字在左, 右边一根细灰线" 的数字卡; v6 展板的 A / B 都要; 要回原来的荧光线; 字体, 线条这些都要能在设置里换。所以这几项不写死在件里, 收成一个 `HxLook` (`HxLook.kt`):

| 项 | 取值 | 默认 | 作用 |
| --- | --- | --- | --- |
| `font` | `HxFontFace.Inter` / `Geist` | Inter | 西文与数字 (中文跟系统); Geist 为 SIL OFL 1.1, 许可在 `files/GEIST-OFL.txt` |
| `chart` | `ChartStyle.Glow` / `Plain` | Glow | 全部数据图: 折线, 面积, 火花线, 组合图, 柱, 占用条, 占比条, 环, 放射柱, 泳道, 热力格, 状态格 (`Glow.kt`, 0.7.6 起不只折线) |
| `tint` | `HxTint.Teal` (#4FE0C0) / Sky / Violet / Rose / Lime / Ink, 或任意色 | Teal | 荧光时的线色; 警告 / 严重色照旧只在过线时出现 |
| `stat` | `StatLayout.Stacked` (A) / `Backdrop` (B) | A | `StatTrendCard` 的布局 |
| `axis` | `true` / `false` | 开 | `StatTrendCard` 的细纵轴 (主人 2027-01-01 17:01: "会不会缺少了个Y轴") |

- 下发: `HxTheme(Appearance(..., hxLook = look))` 提供 `LocalHxLook` 与对应字体; 局部换用 `HxLookScope(look) { }`。`stillInk()` 按它给出 `trend` (线色) / `glow` / `dark`, 图表只经 `trendLine` / `trendDot` / `trendGlow` / `st.fade` 画, 所以换一项整屏跟着变。
- 存取: `look.encode()` 得一行字符串 (如 `font=Geist;chart=Glow;tint=FF4FE0C0;stat=Stacked;axis=on`), `HxLook.decode(s)` 读回, 认不得的项取默认。
- 设置页: App 的 "设置" 直接放 `HxLookSettings(look, onChange)`: 字体 / 线条风格 / 线条颜色 / 数字卡布局 / 显示坐标轴 五行, 底下一张按当前选择画的走势卡预览。预览端首页 "外观设置" 就是这一段, 改了整个预览端实时换。
- 荧光 (原 `Neon.kt` 改良, 照 v6 gen.py): 线宽 2dp; 外晕 5 倍宽 12% 高斯模糊 6dp, 内晕 2.2 倍宽 30% 模糊 2dp, 本色线, 0.45 倍宽白芯 50%; 现在点 12dp 14% + 6.5dp 35% + 3.2dp 白; 线下面 28% → 6% (60% 处) → 0; 现在那根柱身后一圈同色模糊光。模糊走 `Paint.blur` (安卓 `BlurMaskFilter`, API 28 起硬件加速生效; 桌面 Skia `MaskFilter`)。浅色底上光晕 ×0.7, 不加白芯, 线色自动补到 3:1 对比度。平 = 7.1 的灰阶画法。
- 荧光下的其余数据记号 (0.7.6, HX-AIOA 主人 2027-01-02: "很多图表都是纯灰色的, 没有荧光, 只有折线有"): `StillInk` 按 `glow` 取色, 平时原样。
  - 单色记号用线色 `trend`: 占用条 (`level()`), 环 / 放射柱 (`mark()`), 只有一段的占比条 (`series(k, 1)`), 热力格 (`heat(lv, pal)`, 空格到线色), 柱图现在那根; 历史柱 `barHist` 是线色 38%, 按住那根 `barFocus` 70%, 状态格正常格同历史柱。
  - 多段 / 多系列用分类色 `hues`: 堆叠柱与多段占比 (`series(k, n)`), 混合图与面积图第二条起 (`part()`), 泳道每条一色 (`laneOf(i)`)。
  - 光晕同色: 条 / 柱 / 泳道段 / 热力最高档 `trendGlow`, 环段 `glowArc`, 放射柱现在那根 `glowLine` (2.2 倍宽, 50%, 模糊 3dp, 浅色 ×0.7)。
  - 不变: 警告 / 严重色只在过线时出现; 页面骨架 (字, 底, 发丝线, 空轨) 灰阶。
- `StatTrendCard` (`StatTrend.kt`): A = 标签 13 / 大数字 52 (中等字重, 字距 -1.5) / 单位 20 / 一句话 13 在左上, 峰值 / 均值在右上, 走势 118dp 高贴卡边铺满 (线在 12..104), 底下时间轴 11; B = 卡高 220, 走势当整张卡的底 (线在 92..204), 数字压在左上, 右上范围胶囊。按住或横拖读数, 桌面鼠标悬停即读 (进入 / 移动 / 按住拖动都跟, 移出回到现在): 竖线与点跟手, 点旁一个 11sp 主字色胶囊浮标写 "值 · 时刻" (如 `24.2% · 21 分钟前`, 时刻取 `at`), 离点 10dp, 左右夹在卡内离边 6dp, 上方放不下 (B 会压到数字区) 就放到点下方, 淡入 / 淡出按 `HxMotion.fadeInFast` / `fadeOutFast`; 大数字换成那一刻的值 (逐位滚动), 说明换成那一刻。主机详情用它替掉原来的大数字 + 细灰线。
- 细纵轴 (`yAxis`, 默认跟 `HxLook.axis`): 在线所在的值域 (上下各留 18%) 里取 2 到 3 个整刻度 (`statTicks`, 步长 1 / 2 / 2.5 / 5 x 10^n), 发丝线铺满卡宽画在走势下, 刻度字 10sp 次字色 (`statAxisInk`, 卡面上至少 4.5:1) 贴卡内右边 12dp, 坐在线上方 2dp, 画在走势之上并描一圈卡面色 (线穿过时仍清楚, 不见底板); "现在" 点挡字时字往左让。刻度字 `statAxisFmt`: 千以上 `10k` / `1.5M` (`statCompact`), 符号与两字以内的西文单位 (`%`, `°C`, `ms`) 跟在数后, 中文单位不写; 要别的写法传 `yFmt`。浮标与默认峰值 / 均值的数和单位经 `statUnitText` 连写 (`%` `°` 紧跟, 其余隔一空格: `3.2k 请求`)。`values`, `value`, `fmt` 必须同一口径: 大数字是百分比时走势也先折成百分比。B 的发丝线从左往右渐显, 左上压着数字与说明的那段没有线。
- 出图: `:gallery:previewShots` 另出 `stat-{a,b}-{glow,plain}-{dark,light}.png`, `stat-a-{inter,geist}-dark.png`, `stat-a-read-dark.png`, `stat-b-read-light.png`, 纵轴 `stat-{a,b}-yaxis-{dark,light}.png` / 关掉 `stat-{a,b}-noaxis-dark.png`, 鼠标悬停 (真发鼠标事件) `stat-{a,b}-hover-{dark,light}.png` (390 宽 2x, 与 v6 展板手机框同尺寸), 以及 `still-settings-{dark,light}.png`, `still-page-geist-plain.png`。

## 8. 权限 (#7)

申请, 状态, 说明与引导, 跳设置都在库里, 界面只用库里的件 (`KitNotice` + `HxButton`)。库的清单不声明任何权限, 使用方在自己的清单里声明要用的那几项。

```kotlin
val camera = rememberHxPermission(HxPermission.Camera) { status -> /* 系统窗关掉后的结果 */ }
camera.status          // NotAsked / Granted / Denied / PermanentlyDenied, 回到前台自动重查
camera.request()       // 弹系统申请窗; 永久被拒时改为打开设置
camera.openSettings()  // 本应用详情页; 只有通知时打开通知设置

HxPermissionGate(camera) { Scanner() }               // 没权限时画说明 / 引导卡, 授权后画内容
HxPermissionPrompt(camera, rationale = "扫码要用相机。")  // 只要那张卡, 自己摆
val media = rememberHxPermissions(listOf(HxPermission.Camera, HxPermission.Microphone))  // 一组一次申请
```

| 状态 | 判定 (安卓) | 卡片 |
| --- | --- | --- |
| 未询问 | 没授予, 库没记过 "问过" | 说明 + 去授权 |
| 被拒 | 问过, `shouldShowRequestPermissionRationale` 为真 | 说明 + 再试一次 |
| 永久被拒 | 问过, 系统不再建议说明 | 去系统设置打开, 回来自动生效 |
| 已授权 | 授予 (定位粗略, 相册部分照片也算) | Gate 画内容 |

| 封装 | 清单权限 |
| --- | --- |
| 通知 | 13+ `POST_NOTIFICATIONS`; 以下按 `areNotificationsEnabled`, 关了只能去设置 |
| 相机 / 麦克风 | `CAMERA` / `RECORD_AUDIO` |
| 相册 | 14+ `READ_MEDIA_IMAGES` + `READ_MEDIA_VISUAL_USER_SELECTED`; 13 `READ_MEDIA_IMAGES`; 以下 `READ_EXTERNAL_STORAGE` |
| 定位 | `ACCESS_FINE_LOCATION` + `ACCESS_COARSE_LOCATION` |
| 通讯录 / 日历 | `READ_CONTACTS` / `READ_CALENDAR` + `WRITE_CALENDAR` |

桌面没有运行时权限, 恒为已授权, 同一份代码两端能编。不做: 后台定位, 悬浮窗, 精确闹钟这类要特殊入口的权限, iOS。

## 9. 系统通知 (#9)

渠道, 样式, 重要程度与分组, 点击跳转, 权限前置都在库里, 一处声明渠道, 一行发通知。运行时权限复用上节的 `HxPermission.Notifications`, 库的清单仍不声明权限。

```kotlin
val n = rememberHxNotifier()                      // 服务 / Worker 里 HxNotify.of(context)
HxNotifyGate(n)                                   // 不能发时画原因 + 去开启, 能发时不占位
n.channels(HxChannel("chat", "消息", HxImportance.High, group = "social", groupName = "社交"))
n.postOrAsk(HxNotice("小漪", "开会了", channel = "chat", route = "chat/42"))
intent.hxNotifyRoute()                            // 启动页 (singleTop) 取点击带回的路由
```

| 能力 | 做法 |
| --- | --- |
| 渠道 | `HxChannel` 幂等声明, 渠道组分节; 建好后重要程度归用户, 再声明只改名字和说明; 没声明的渠道按默认自动建 |
| 样式 | `Plain` / `BigText` / `BigPicture(ImageBitmap)` / `Progress(0..1 或 null)` / `actions` (≤3); 进度未完成时常驻且只响一次, 同 id 更新 |
| 重要程度 | Min / Low / Default / High, 跟渠道走; High 横幅弹出, `silent` 单次静音 |
| 分组 | 同 `group` 两条起自动补组摘要 (列出前 5 条), 撤到一条时摘要也撤 |
| 跳转 | 普通字符串交给启动页 (`hxNotifyRoute`), 带 `://` 的按应用内链接打开; 按钮同样带 route |
| 前置检查 | `status` 分 Ready / NeedsPermission / AppBlocked / ChannelBlocked / Unsupported, 回前台自动重查; `request()` 对应弹窗, 应用通知设置, 渠道设置 |

小图标默认是库画的单色铃铛, 使用方可设 `HxNotify.smallIcon`。桌面恒为 Unsupported, `post` 返回 -1。实测: CI 的 `notify-e2e` 在 API 34 模拟器上跑 `tools/notify-e2e/run.sh`, 截通知栏并核对 `dumpsys notification`。不做: 推送通道, 定时通知, 桌面托盘。

## 9.1 动图头像 (#11)

`KitPickOptions(animated = true)` 只对必裁的用途 (头像) 起作用: 源图是 GIF 且平台交来了原文件 (`KitSourceImage.raw`) 时, 裁剪页多一个 "保留动画" 开关 (默认开)。完成时裁剪页交出 `KitCut` (位图 + 在摆正位图上的取景矩形 + 要不要动画), 旋转过的矩形对不上原文件的帧, 只给静图。状态机把原文件, 矩形, 位图尺寸与规格边长交给 `KitImageSource.cropAnimated` 逐帧裁 (编解码在使用方, 如 HX-AIOA 的 `GifCrop`), 拿到字节就交出 `image/gif`, 拿到 null 退回原来的 WebP 静图。单测 `KitCutTest`。

## 9.2 seed 皮肤, 材质与字号 (0.5.0, HX-UI 2.33.0)

- **seed**: `Appearance(seed = HxSeedTheme(dark, light?, contrast))`, 14 个 seed (`canvas sidebar sheet card border text textMuted accent accentText link success warning danger codeBg`) 加对比度 0..1 推出 HX-UI 全部颜色令牌, 同 Web `data-skin="seed"`。公式是 HX-UI `src/hooks/seed-theme.ts` 的逐行移植 (`HxSeed.kt`, 版本 `HxSeedTokens.FORMULA` = `hx-ui-seed/2`): OKLab 混色, 每步量化成 8 位 hex, 与 Web 逐位一致。只给三色用 `HxSeedTheme.from3`。有 seed 时它就是皮肤 (盖过 `kt` / 壁纸取色 / 系统取色), 主题插件与用户强调色仍叠在上面。浅色没给时用 HX-UI 默认浅色。
- **图表**: chart-1..5 取 HX-UI 2.33 的固定分类色板 (靛 青 琥珀 品红 绿), 强调色够鲜艳 (OKLCH 色度 >= 0.04) 时 chart-1 跟它, 撞色相的那一色让位; 每色对内容面 >= 3:1。
- **材质**: `look = HxShellLook.Flat | Inset | Wallpaper` (平面 / 嵌板 / 壁纸, 同 HX-UI `SHELL_LOOKS`), `material` 可单独指定五档之一; 结果在 `Aioa.tokens.shell` (缝, 圆角, 模糊, 不透明度, 是否画内容面描边)。只有读它的件会变, 旧件画面不变。
- **字号**: `fontSize` (默认 14, 档位 12 / 13 / 14 / 15, 钳到 11..18) -> `Aioa.tokens.type` 的 xs / sm / md / lg / xl (差 -2 / 0 / +2 / +4 / +6), 同 HX-UI `--hx-font-size`。
- **核对**: `tools/seed-cases.mjs <HX-UI 检出>` 用 HX-UI 自己的函数算 27 例 (8 组三色 x 3 档对比度 + 满 14 seed 的 Nord) 写进 `tokens/hx-ui-<版本>/seed-cases.json`, `gen-tokens.mjs` 生成 commonTest 的 `SeedCases.kt`, `SeedTest` 逐个对色值; 默认 seed 推出的整套 `HxPalette` 还要等于 tokens.json 导出的 `skins.seed`。

## 10. 落地顺序

1. 令牌: `HxKt.kt` (中性阶与品牌两档) 接进 `tokensOf`, `Appearance.kt` 选皮; 琉璃件没有壁纸时按档铺实色并描发丝边 (`liuliSolid`), 品牌微光改由 `AioaColors.glow` 控制 (HX-UI-KT 为 0)。
2. 定稿截图: `HxKtShotTest` 出首页, 新建, 切换项目, 群聊, 信息, 我 六屏 x 两档品牌色。
3. 主人定稿后: App 默认皮换成 HX-UI-KT, 壁纸改为可选; 核心件 (KitRow, HxButton, Sheet, 岛, 输入卡, 消息气泡) 按第 6, 7 节补齐圆角与动效, 每件画廊 + 截图; 再合入。

## 11. 聊天与 Agent 协作件: 静 (#18)

主人看了新稿 "静" 的聊天与协作屏说 "这个看着舒服多了。我希望你真实实现的时候, 能跟这个水平至少完全一致", 要先在库里做成通用件, App 以后再换。件在 `MessageInk.kt` `MessageRows.kt` `StepTrace.kt` `ConversationRows.kt` `Evidence.kt` `Dialogue.kt` `DecisionCards.kt` `FloatBar.kt` `RiseSheet.kt`, 数据进, 画出来, 每个外面包一个具名切点 (`ui.message.*`), 不写任何业务词。

颜色只从令牌派生 (`messageInk()`), 不加令牌: 页底 `background`, 面 `surface`, 次面 `surfaceAlt`, 填充 `border`, 三档字 `text` / `textSecondary` / `textTertiary`, 发丝 `hairline`, 标记色 `accent` (正在做, 需要你, 当前条), 失败 `danger`, 玻璃由次面与填充混出。配色用 7.2 的静皮肤 `HxStillSkin`: 它的主按钮是主字色, 边框是发丝线, 所以聊天页 (预览端 `ChatBoardSkin`) 在它上面只把 `accent` 换成朱色 `StillTone.crit`, `border` 换成 `StillTone.fill`, 不另起色值; 换皮不改件。

字体跟 7.3 的 `HxLook.font` 走: 件里的西文与数字都经 `LocalFonts` 取字 (`messageInk` 的字样, 输入框), 设置里换 Geist 聊天屏跟着换, 中文仍落系统字体; 默认 Inter, 所以新稿对照的各屏不变。线条风格与线条颜色不影响聊天件 (它们不画走势)。预览端聊天页只换皮, `HxLook` 取设置页的。

| 件 | 画法 |
| --- | --- |
| `HxAnswer` `HxAnswerText` `HxMine` `HxPeer` | 回答无气泡纯排版 15.5 / 1.62; 自己的消息次面胶囊圆角 18 靠右; 他人气泡; 名字小灰字在上, 头像 32 |
| `HxTrace` `HxLiveStep` | 收起一行 "N 步，用时 X 秒 ›"; 展开细竖线时间线 (勾 / 转圈 / 叉 + 名称 + 灰摘要 + 用时), 不用彩色徽章; 正在做: 标记色细转圈 + 文字微光 + "第 n 步，共 m 步" |
| `HxHandoff` | 消息流里一行可点胶囊, 点开从这一行升起成弹层 |
| `HxContextBar` | 页头下 40 高的置顶条, 点开从这条长成详情页 |
| `HxResultList` | 圆角面里 (或分节里) 40 高的行: 类型小标 + 粗标题 + 右侧状态, 运行中带转圈 |
| `HxChecklist` `HxStages` `HxOwnerRow` `HxQuote` `HxSection` | 验收 (实心勾 / 淡底叉 / 虚线圈 + 灰证据), 阶段细条, 负责人行, 引用块, 分节 |
| `HxDialogue` `HxBrief` | 类型化对话时间线 (类型小标由调用方给), 当前条标记色点带光圈; "要做" 包裹块 |
| `HxDecisionCard` `HxWorkerList` `HxPill` | 需要你的卡 (第一个按钮主字色实心, 其余次面); 在干活列表 (3dp 灰进度) |
| `HxComposer` `HxIslandDock` | 浮动输入胶囊与底部三岛; 玻璃只在这一层 (模糊 24, 发丝边, 柔投影) |
| `HxRiseSheet` `HxRisePage` | 顶 36 圆角的弹层 / 整页, 给 `HxRiseAnchor` 时从触发它的行或岛容器变换长出来, 遮罩淡入 |
| `KitOverlay(kind = KitOverlayKind.Rise)` | 同 `HxRiseSheet` 那一层, 放进单独的全屏窗口 (安卓 edge-to-edge, 遮罩盖住状态栏, 返回键关, 没有系统暗化); `top` 是顶边在状态栏下的距离 (默认 `SheetMetrics.THREAD_TOP` 68, 需要你 `NEED_TOP` 44, `null` 按内容高), `skin` 整层换皮, `handle` 抓手, `xOnly` 只能点内容里的关闭; 关时先收起再调 `onClose` |

动效: 打开不等数据, 弹层与详情页第一帧就从锚点开始长 (page 弹簧, 内容在容器长到 20% 到 70% 时淡入); 步骤行展开是高度 + 淡入, 正在做到做完交叉淡入; 状态变了才动 (标记色, 进度条), 空闲不动画, 转圈与微光只在有事在做时出现; 减弱动画时弹层与详情页只淡入, 微光停在静帧。可点的行都有按压缩放, 小件的触控区由 Compose 自动扩到 48dp。

截图: `./gradlew -PdesktopOnly=true :gallery:chatShots` 按新稿同一台手机 (390x844dp, 2x) 出 7 屏 x 深浅, 外加两屏的库默认皮, 一张 Geist 字体的群聊屏 (`room-geist-dark`), 三个弹层屏改走 `KitOverlay` Rise 的 `<屏>-rise-*` (与同名屏逐像素一致), 一张 Ink 页面上换静皮无抓手的 `rise-skin-ink`, 与两条动效帧; CI 的 `chat-shots` 产物。截图里中文按简体字形 (`gallery/fontconfig/fonts.conf`, CI 先装 `fonts-noto-cjk`); 桌面 Skia 落到中文回退字体时多行字每行多约 1dp, `MESSAGE_LINE_FIX_SP` 只在桌面减掉。
