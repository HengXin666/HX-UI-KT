// 预览端 "聊天与协作": 新稿 静 的 7 屏, 全部只用库里的聊天件拼; 截图任务 :gallery:chatShots 逐屏出图与新稿对比
package com.hengxin.hxui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/**
 * 聊天页用的静: 就是库里的 [HxStillSkin] (#16 的静皮肤, 色值只有 [StillTone] 一份), 只换聊天件认的两个角色:
 * 标记色 (正在做, 需要你, 当前条) 用朱色 crit, 填充 (自己的消息, 头像底, 空轨) 用 fill; 静皮肤里主按钮是主字色, 边框是发丝线, 聊天件不改
 */
val ChatBoardSkin = HxSkin(
    light = HxStillSkin.light.copy(border = StillTone.Light.fill, accent = StillTone.Light.crit, onAccent = StillTone.Light.surf),
    dark = HxStillSkin.dark.copy(border = StillTone.Dark.fill, accent = StillTone.Dark.crit, onAccent = StillTone.Dark.bg),
)

/** 示例图 (回合里生成的那张): 宿主给了就画, 没给画渐变占位; 只是示例内容 */
val LocalSampleImage = staticCompositionLocalOf<ImageBitmap?> { null }

/** 群聊屏开场后自动打开的那一层 (演示与动效截图用): 交接行升起的线程弹层, 或置顶条长成的议题页 */
enum class AutoOpen { None, Thread, Topic }

// 自动打开前先停这么久, 让锚点量好位置
private const val AUTO_OPEN_MS = 300L

/** 7 屏, 名字与新稿的说明一致 */
enum class Scene(val title: String, val sub: String) {
    TurnGoing("回合 · 进行中", "正在做的那一步微光, 过程收成一行"),
    TurnOpen("回合 · 完成, 展开步骤", "细线时间线, 没有 \"完成\" 徽章"),
    Work("在干活", "工作者列表, 需要你用标记色"),
    Room("群聊 · 议题现场", "置顶上下文条, 交接一行, 证据列表"),
    Topic("议题页 · 证据链", "阶段, 负责人, 原话, 验收, 交付, 协作"),
    Thread("协作线程", "要做包裹块 + 类型化对话"),
    Need("需要你 · 协作", "只放能一下决定的卡"),
}

// 新稿的弹层顶边离屏顶 96 / 120, 减去 52 的状态栏
private val TALL2 = SheetMetrics.NEED_TOP
private val TALL3 = SheetMetrics.THREAD_TOP

/**
 * 一屏: 页底色铺满 (宿主自己铺时传 paintBackground = false), 内容, 浮动层; 弹层与详情页画在最上面; top 是状态栏让出的高度。
 * overlay 为真时三个弹层屏改走 KitOverlay(kind = Rise) 的单独窗口层 (截图对比两条路画得一样); 窗口里的状态栏由 WindowInsets 让,
 * 所以只给没有系统状态栏的桌面截图用 (top 是画出来的假状态栏)
 */
@Composable
fun ChatScene(scene: Scene, onBack: () -> Unit = {}, top: Dp = 0.dp, paintBackground: Boolean = true, autoOpen: AutoOpen = AutoOpen.None, overlay: Boolean = false) {
    val k = messageInk()
    Box(Modifier.fillMaxSize().then(if (paintBackground) Modifier.background(k.bg) else Modifier)) {
        val inset = Modifier.padding(top = top)
        when (scene) {
            Scene.TurnGoing -> TurnGoing(onBack, inset)
            Scene.TurnOpen -> TurnOpen(onBack, inset)
            Scene.Work -> Behind("HX-AIOA 开发", "4 人在线", inset) { open, close -> if (overlay) { if (open) KitOverlay(close, KitOverlayKind.Rise, top = null) { WorkSheet() } } else HxRiseSheet(open, close) { WorkSheet() } }
            Scene.Room -> Room(onBack, inset, top, autoOpen)
            Scene.Topic -> Box(inset) { TopicPage(onBack) }
            Scene.Thread -> Behind("AIOA 开发群", "", inset) { open, close -> if (overlay) { if (open) KitOverlay(close, KitOverlayKind.Rise, top = top + TALL3) { ThreadSheet() } } else HxRiseSheet(open, close, top = top + TALL3) { ThreadSheet() } }
            Scene.Need -> Behind("消息", "", inset) { open, close -> if (overlay) { if (open) KitOverlay(close, KitOverlayKind.Rise, top = top + TALL2) { NeedSheet() } } else HxRiseSheet(open, close, top = top + TALL2) { NeedSheet() } }
        }
    }
}

/** 弹层屏的底: 半透明的页头 (同新稿 dim), 弹层开着; 关了以后点页头再打开 */
@Composable
private fun BoxScope.Behind(title: String, sub: String, inset: Modifier, sheet: @Composable (Boolean, () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(true) }
    Column(inset.fillMaxSize().graphicsLayer { alpha = DIM }) { HxConversationHeader(title, sub = sub, onMore = { open = true }) }
    sheet(open) { open = false }
}

private const val DIM = 0.5f

@Composable
private fun Thread(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MessageMetrics.PAGE).padding(top = 4.dp, bottom = 110.dp), content = content)
}

@Composable
private fun BoxScope.Composer(placeholder: String) {
    var text by remember { mutableStateOf("") }
    HxComposer(placeholder, Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp), value = text, onValueChange = { text = it }, onSend = { text = "" })
}

@Composable
private fun BoxScope.TurnGoing(onBack: () -> Unit, inset: Modifier) {
    Column(inset.fillMaxSize()) {
        HxConversationHeader("AIOA 开发群", sub = "3 人 · Hark 在工作", onBack = onBack)
        Thread {
            HxDayStamp("15:29")
            HxPeer("林", "NAS 首页先调研一下再定稿")
            HxMine(mentionText("@Hark", " 调研群晖 DSM、飞牛 fnOS、Unraid 三家 NAS 的首页布局，每家一张图，再一张对比图，结论 300 字以内"))
            HxAnswer("Hark") {
                HxLiveStep(HxLive("正在生成对比图", "第 4 步，共 5 步"))
                HxAnswerText("收到，开始做。三家各配一张实际界面图，再画一张对比的线框图，最后写一段结论。")
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DemoThumb("群晖 DSM 7", Color(0xFF3A4A5C), Color(0xFF22303D))
                    DemoThumb("飞牛 fnOS", Color(0xFF4A4A3E), Color(0xFF2D2E27))
                    Box(Modifier.size(96.dp).clip(RoundedCornerShape(14.dp)).background(messageInk().surface), contentAlignment = Alignment.Center) { HxSpin(18.dp, 2.dp) }
                }
            }
        }
    }
    Composer("发消息")
}

/** 示例图: 渐变底 + 一块浅色窗口 + 左下小字 (只是示例内容, 不是库件) */
@Composable
private fun DemoThumb(label: String, from: Color, to: Color) {
    Box(Modifier.size(96.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(from, to)))) {
        Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 30.dp).fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.12f)))
        Box(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 7.dp)) { Text(label, Color.White.copy(alpha = 0.75f), 10, weight = androidx.compose.ui.text.font.FontWeight.Medium) }
    }
}

@Composable
private fun BoxScope.TurnOpen(onBack: () -> Unit, inset: Modifier) {
    Column(inset.fillMaxSize()) {
        HxConversationHeader("AIOA 开发群", sub = "3 人在线", onBack = onBack)
        Thread {
            HxMine(mentionText("@Hark", " 查查橘猫的性格，画一只在窗台上的"))
            HxAnswer("Hark") {
                HxTrace(
                    "3 步，用时 15 秒",
                    listOf(HxStep("搜索网页", "橘猫 性格 · 5 条结果", "1.8 秒"), HxStep("打开网页", "百科 · 橘猫", "2.4 秒"), HxStep("生成图片", "窗台上的橘猫", "11 秒")),
                    initiallyExpanded = true,
                )
                HxAnswerText("橘猫多半亲人、贪吃、好奇心重，喜欢晒太阳。画好了，一只趴在窗台上的：")
                val img = LocalSampleImage.current
                val frame = Modifier.padding(top = 12.dp).fillMaxWidth().height(154.dp).clip(RoundedCornerShape(16.dp))
                if (img != null) Image(img, null, frame, contentScale = ContentScale.Crop)
                else Box(frame.background(Brush.verticalGradient(listOf(Color(0xFFB98A5A), Color(0xFF6B4A2E)))))
                HxFileRow("橘猫资料.pdf", "177 KB", onClick = {})
                HxMessageActions(listOf(HxTextAction("复制") {}, HxTextAction("重试") {}))
            }
        }
    }
    Composer("发消息")
}

@Composable
private fun ColumnScope.WorkSheet() {
    HxSheetHeader("在干活", trailing = { HxSheetCount("3 个") })
    HxWorkerList(
        listOf(
            HxWorker("Codex", "#789 安卓窗口只给定时巡群任务", "工作中", 0.66f, "第 4 步，共 6 步", "画胶囊弹层"),
            HxWorker("Claude Code", "#775 群文件按类型分组", "需要你", 0.75f, "第 3 步，共 4 步", "等你定压缩包算不算文档", needsYou = true),
            HxWorker("Hark", "#820 读 issue 与评论", "工作中", 0.2f, "第 1 步，共 3 步", "读 issue 与评论"),
        ),
        footer = "Gemini CLI 空闲 · 正在读群消息",
    )
}

@Composable
private fun BoxScope.Room(onBack: () -> Unit, inset: Modifier, top: Dp, autoOpen: AutoOpen) {
    val bar = rememberRiseAnchor()
    val hand = rememberRiseAnchor()
    var topic by remember { mutableStateOf(false) }
    var thread by remember { mutableStateOf(false) }
    LaunchedEffect(autoOpen) {
        if (autoOpen == AutoOpen.None) return@LaunchedEffect
        // 按帧时钟等 (截图里的时间是帧时间, 不是墙钟)
        val t0 = withFrameMillis { it }
        do { val now = withFrameMillis { it } } while (now - t0 < AUTO_OPEN_MS)
        if (autoOpen == AutoOpen.Thread) thread = true else topic = true
    }
    Column(inset.fillMaxSize()) {
        HxConversationHeader("AIOA 开发群", sub = "3 人 · 2 个 Agent", onBack = onBack)
        HxContextBar("#2423", "议题卡结构化字段", "在做", progress = "验收 1/3", anchor = bar) { topic = true }
        Thread {
            HxMine("议题卡上要能看出谁负责、做到哪、怎么算做完、做在哪")
            HxAnswer("Codex", role = "负责人") {
                HxAnswerText("收到。拆成三条验收：两端显示证据链、缺环标红、对账改读字段。先做协议和服务端。")
                HxHandoff("委派 Claude Code", summary = "安卓证据链", trailing = "第 2 轮", anchor = hand) { thread = true }
                HxLiveStep(HxLive("在跑服务端测试", "第 3 步，共 5 步"))
            }
            HxAnswer("Codex") {
                HxAnswerText("协议和服务端好了，PR 已开。等评审和 CI，过了才算完成。")
                HxResultList(listOf(HxResult("PR", "#2433 议题卡结构化字段", "评审中"), HxResult("CI", "android · server · web", "2/3", running = true)))
                HxFootnote("回合落定 · 待验收")
            }
        }
    }
    Composer("发到 #2423")
    HxRiseSheet(thread, { thread = false }, anchor = hand, top = top + TALL3) { ThreadSheet() }
    HxRisePage(topic, anchor = bar) { Box(inset) { TopicPage { topic = false } } }
}

@Composable
private fun TopicPage(onBack: () -> Unit) {
    var accepted by remember { mutableIntStateOf(1) }
    Column(Modifier.fillMaxSize()) {
        HxPageHeader("#2423 议题卡结构化字段", sub = "AIOA 开发群 · 开于 1 月 1 日 00:12", onBack = onBack)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MessageMetrics.PAGE)) {
            HxStages(listOf("在做", "等你", "待验收", "已结"), current = 0, fraction = 0.34f)
            HxOwnerRow("Codex 负责", "租约还剩 42 分钟 · 18 分钟前有进展", action = "换人", onAction = {})
            HxQuote("“议题卡上要能看出谁负责、做到哪、怎么算做完、做在哪”", Modifier.padding(bottom = 6.dp), cite = "你 · 1 月 1 日 00:10")
            HxSection("验收", meta = "$accepted / 3 通过") {
                HxChecklist(
                    listOf(
                        HxCheckItem("两端议题卡显示证据链", HxCheck.Pass, "评审 · PR #2433"),
                        HxCheckItem("缺环标红", if (accepted > 1) HxCheck.Pass else HxCheck.Pending),
                        HxCheckItem("对账改读字段，停用【等主人】解析", HxCheck.Fail, "CI：idle-watch 2 条失败"),
                    ),
                )
            }
            HxSection("交付", meta = "3 项") {
                HxResultList(
                    listOf(HxResult("PR", "#2433 议题卡结构化字段", "评审中", onClick = { accepted = 2 }), HxResult("提交", "a41f9c2 协议字段", "已推"), HxResult("实测", "—", "没做", dim = true)),
                    framed = false,
                )
            }
            HxSection("协作", meta = "2 条线程 · 轮数 7 / 20", last = true) {
                HxResultList(
                    listOf(HxResult("委派", "Claude Code", "进行中", detail = "写安卓证据链"), HxResult("评审", "Gemini CLI", "交了结果", detail = "只读复核协议")),
                    framed = false,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColumnScope.ThreadSheet() {
    HxSheetHeader("Codex → Claude Code", sub = "委派 · #2423 · 第 2 轮，上限 6 轮")
    HxBrief("安卓议题卡显示 owner、验收、交付，缺环标红", chips = listOf("验收 2 条", "只改 client/android", "今天 03:00 前"))
    HxDialogue(
        listOf(
            HxEntry("请求", "Codex", "按交接包做，协议字段见 #2433"),
            HxEntry("复述", "Claude Code", "我理解是：只读字段画证据链，不在端上判定完成"),
            HxEntry("追问", "Claude Code", "压缩包算不算交付里的“提交”？"),
            HxEntry("回答", "Codex", "不算，只认 PR、提交、部署、实测四种"),
            HxEntry("进展", "Claude Code", "议题卡头部和验收列表画完，正在写截图测试"),
        ),
    )
    Spacer(Modifier.weight(1f))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HxPill("升级给我", Modifier.weight(1f), height = 46.dp, textSp = 15f)
        HxPill("打开议题", Modifier.weight(1f), height = 46.dp, textSp = 15f)
    }
}

@Composable
private fun ColumnScope.NeedSheet() {
    var tab by remember { mutableIntStateOf(0) }
    HxSheetHeader("需要你", trailing = { HxMiniTabs(listOf("协作 3", "数据"), tab, { tab = it }) })
    HxDecisionCard(
        "#2425 协作线程协议 · 升级", "Codex 和 Claude Code 来回 4 轮没结论",
        body = "分歧：旧 ctx ask 不挂议题时，线程落进“探活议题”，还是只问不落？", tag = "乒乓",
        actions = listOf(HxAction("只问不落"), HxAction("落探活议题"), HxAction("看线程")),
    )
    HxDecisionCard("#2423 议题卡结构化字段 · 待验收", "PR #2433 评审过了，CI 全绿", body = "合入后这条议题按验收规则自动标已结", actions = listOf(HxAction("合入"), HxAction("看改动")))
    HxDecisionCard("#2419 本地 Agent 适配器 · 卡住", "Grok 主力号鉴权失效", body = "已停下，不计为失败，登录后从第 3 步续跑", tag = "鉴权", actions = listOf(HxAction("重新登录")))
}
