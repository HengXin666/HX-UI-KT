@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hengxin.hxui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/** 组件分类: 每类一页, count 是该页用到的库件数 (首页与列表显示)。 */
enum class Group(val title: String, val icon: String, val sub: String, val count: Int) {
    Buttons("按钮", "circle-play", "HxButton: 七种变体, 尺寸, 加载与禁用", 1),
    Forms("表单", "square-pen", "输入框, 开关, 勾选, 分段, 芯片, 行内编辑", 6),
    Tags("标签与提示", "tag", "标签, 状态, 角标, 提示条, 进度步", 9),
    Lists("列表", "list-checks", "行, 行组, 左滑操作, 折叠, 分组树", 7),
    Overlays("浮层与反馈", "message-square", "底部弹层, 确认, 对话框, 菜单, 轻提示, 复制", 7),
    States("加载与状态", "circle-dashed", "转圈, 骨架, 空, 出错, 进度", 7),
    Charts("图表", "gauge", "折线, 面积, 环, 刻度, 热力, 排行, 堆叠", 17),
    Data("数据展示", "layout-dashboard", "数字卡, 指标, 事实, 表格, 代码块", 10),
    Still("数据 · 静", "activity", "走势数字卡, 大数字块, 占用条, 柱, 占比, 时间轴, 在线条, 走势, 发丝分段", 19),
}

@Composable
internal fun CategoryPage(g: Group, onBack: () -> Unit, onBoard: (StillBoard) -> Unit = {}) {
    PageFrame(g.title, onBack = onBack, sub = g.sub) {
        when (g) {
            Group.Buttons -> ButtonsDemo()
            Group.Forms -> FormsDemo()
            Group.Tags -> TagsDemo()
            Group.Lists -> ListsDemo()
            Group.Overlays -> OverlaysDemo()
            Group.States -> StatesDemo()
            Group.Charts -> ChartsDemo()
            Group.Data -> DataDemo()
            Group.Still -> StillDemo(onBoard)
        }
    }
}

/** 一块样张: 标题 + 一句说明 + 内容, 首次出现按序错峰升起。 */
@Composable
internal fun Demo(i: Int, title: String, note: String = "", content: @Composable ColumnScope.() -> Unit) {
    val c = Aioa.colors
    KitBlock(title, Modifier.hxAppear(i)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (note.isNotEmpty()) Text(note, c.textSecondary, 13, maxLines = 3)
            content()
        }
    }
}

@Composable
private fun Flow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

private fun toast(s: String) = kitToast(s)

@Composable
private fun ButtonsDemo() {
    var busy by remember { mutableStateOf(false) }
    Demo(0, "变体", "按下缩到 0.97 再回弹 (press 弹簧)。") {
        Flow {
            for (v in HxButtonVariant.entries) HxButton(v.key, onClick = { toast("点了 ${v.key}") }, variant = v)
        }
    }
    Demo(1, "尺寸与图标") {
        Flow {
            HxButton("Xs", onClick = {}, size = HxButtonSize.Xs)
            HxButton("Sm", onClick = {}, size = HxButtonSize.Sm)
            HxButton("Default", onClick = {})
            HxButton("Lg", onClick = {}, size = HxButtonSize.Lg)
        }
        Flow {
            HxButton("发送", onClick = {}, icon = "send")
            HxButton(onClick = {}, size = HxButtonSize.Icon, icon = "plus", variant = HxButtonVariant.Outline)
            HxButton(onClick = {}, size = HxButtonSize.IconSm, icon = "search", variant = HxButtonVariant.Secondary)
            HxButton(onClick = {}, size = HxButtonSize.IconLg, icon = "settings", variant = HxButtonVariant.Ghost)
        }
    }
    Demo(2, "加载与禁用", "加载中的键不响应点击; 禁用键整体降透明度。") {
        Flow {
            HxButton(if (busy) "提交中" else "点我提交", onClick = { busy = !busy }, loading = busy)
            HxButton("禁用", onClick = {}, enabled = false)
            HxButton("禁用描边", onClick = {}, enabled = false, variant = HxButtonVariant.Outline)
        }
    }
}

@Composable
private fun FormsDemo() {
    var name by remember { mutableStateOf("") }
    var mail by remember { mutableStateOf("hx@") }
    var note by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(true) }
    var push by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("day") }
    var chip by remember { mutableStateOf("全部") }
    var title by remember { mutableStateOf("点这行字可以改") }
    Demo(0, "输入框") {
        Field(name, { name = it }, label = "名称", placeholder = "输入名称", hint = "最多 20 字")
        Field(mail, { mail = it }, label = "邮箱", error = if (mail.contains('.')) "" else "邮箱格式不对")
        Field(note, { note = it }, label = "备注", placeholder = "可以多行", singleLine = false, minLines = 3)
    }
    Demo(1, "开关与勾选", "拇指按下会变宽, 松手跟手滑过去 (snappy)。") {
        KitRowGroup {
            KitRow("接收通知", end = { FlatSwitch(on, onChange = { on = it }) })
            KitRow("仅 @我", end = { FlatSwitch(push, onChange = { push = it }) })
            KitRow("不可改", end = { FlatSwitch(true, enabled = false) })
        }
        CheckItem("每天早上的简报", on, { on = !on }, hint = "8:00 推送")
        CheckItem("周报", push, { push = !push })
    }
    Demo(2, "分段") {
        Tabs(listOf(TabItem("day", "日"), TabItem("week", "周"), TabItem("month", "月", badge = 3)), tab, { tab = it }, Modifier.fillMaxWidth())
    }
    Demo(3, "芯片") {
        Flow { for (s in listOf("全部", "未读", "@我", "收藏")) Chip(s, selected = chip == s) { chip = s } }
    }
    Demo(4, "行内编辑", "点字进入编辑, 回车保存。") {
        KitInlineEdit(title, onSave = { title = it }, sizeSp = 17)
    }
}

@Composable
private fun TagsDemo() {
    val c = Aioa.colors
    var step by remember { mutableIntStateOf(2) }
    Demo(0, "标签") {
        Flow {
            SoftTag("beta", c.accent)
            SoftTag("新", c.success)
            SoftTag("待定", c.warning)
            StatusTag("运行中", c.success)
            StatusTag("出错", c.danger)
            for (t in KitTone.entries) KitTagChip(KitTag(t.key, t), c.text)
        }
    }
    Demo(1, "角标与圆点") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CountChip(3)
            CountChip(12, strong = true)
            LiuliBadge(7)
            LiuliBadge(99, muted = true)
            LiveDot(c.success)
            Dot(c.warning)
        }
    }
    Demo(2, "提示条") {
        KitNotice("令牌只认 HX-UI ${HxUi.VERSION}。", KitTone.Primary, title = "提示")
        KitNotice("同步完成, 共 42 条。", KitTone.Success)
        KitNotice("额度剩 10%。", KitTone.Warning, action = { HxButton("查看", onClick = {}, size = HxButtonSize.Xs, variant = HxButtonVariant.Outline) })
        KitNotice("连接断开。", KitTone.Danger, title = "出错")
    }
    Demo(3, "进度步", "点下一步, 进度条按 smooth 弹簧走。") {
        KitSteps(step, 5, label = "导入中", live = step < 5)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HxButton("上一步", onClick = { step = (step - 1).coerceAtLeast(0) }, variant = HxButtonVariant.Outline, size = HxButtonSize.Sm)
            HxButton("下一步", onClick = { step = (step + 1).coerceAtMost(5) }, size = HxButtonSize.Sm)
        }
    }
}

@Composable
private fun ListsDemo() {
    val c = Aioa.colors
    var sel by remember { mutableStateOf("a") }
    var swipe by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(setOf("g1")) }
    Demo(0, "行与行组", "可点的行按下缩 0.97, 选中底色渐变。") {
        KitRowGroup {
            KitRow("产研大群", sub = "NeKo: 安卓预览端开工", status = "10:09", selected = sel == "a", lead = { GlassGlyph("users") }, onClick = { sel = "a" })
            KitRow("HX-UI-KT", sub = "v0.1.0 已发布", status = "昨天", selected = sel == "b", lead = { GlassGlyph("git-branch") }, tags = listOf(KitTag("新", KitTone.Success)), onClick = { sel = "b" })
            KitRow("设置", value = "深色", lead = { GlassGlyph("settings") }, end = { MetaChevron() }, onClick = { sel = "c" }, selected = sel == "c")
            KitRow("退出议题", titleColor = c.danger, lead = { GlassGlyph("x", c.danger) }, onClick = { toast("只是演示") })
        }
    }
    Demo(1, "左滑操作", "向左滑露出操作, 松手按速度吸附。") {
        KitRowGroup {
            SwipeReveal(
                swipe, { swipe = it },
                listOf(RevealAction("archive", "归档", c.info) { toast("已归档") }, RevealAction("x", "删除", c.danger) { toast("已删除") }),
                null,
            ) { KitRow("左滑这一行", sub = "露出归档与删除", lead = { GlassGlyph("inbox") }) }
        }
    }
    Demo(2, "折叠") {
        KitFold("高级选项", summary = "3 项") {
            Text("折叠展开走 smooth 弹簧, 内容淡入。", c.textSecondary, 13, maxLines = 2)
            Text("箭头转 180° 用 snappy。", c.textSecondary, 13)
        }
    }
    Demo(3, "分组树") {
        KitTree(
            listOf(
                KitNode("g1", "工作区", facts = listOf(KitFact("在线", "2")), children = listOf(KitNode("g1a", "vps", leaves = listOf("HX-AIOA", "HX-UI-KT"))), leaves = listOf("hx-arch")),
                KitNode("g2", "归档", leaves = listOf("旧项目")),
            ),
            open, { id -> open = if (id in open) open - id else open + id },
        ) { leaf, _ -> KitRow(leaf, lead = { GlassGlyph("folder") }) }
    }
}

@Composable
private fun OverlaysDemo() {
    val c = Aioa.colors
    var sheet by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf(false) }
    Demo(0, "底部弹层", "从下方升起, 下拉跟手, 松手按速度收起。") {
        HxButton("打开弹层", onClick = { sheet = true })
    }
    Demo(1, "确认与对话框") {
        Flow {
            HxButton("删除…", onClick = { confirm = true }, variant = HxButtonVariant.Destructive)
            HxButton("对话框", onClick = { dialog = true }, variant = HxButtonVariant.Outline)
        }
    }
    Demo(2, "菜单") {
        KitMenuBox({
            listOf(
                KitMenuItem("复制", icon = "copy", onClick = { toast("已复制") }),
                KitMenuItem("置顶", icon = "star", checked = true),
                KitMenuItem.Sep,
                KitMenuItem("删除", icon = "x", danger = true, onClick = { toast("已删除") }),
            )
        }) { open -> HxButton("更多", onClick = open, icon = "menu", variant = HxButtonVariant.Secondary) }
    }
    Demo(3, "轻提示") {
        Flow {
            HxButton("成功", onClick = { kitToast("已保存") }, variant = HxButtonVariant.Outline)
            HxButton("出错", onClick = { kitToast("网络断开", error = true, retry = {}) }, variant = HxButtonVariant.Outline)
            HxButton("可撤销", onClick = { kitToast("已归档 1 条", undo = {}) }, variant = HxButtonVariant.Outline)
        }
    }
    Demo(4, "复制") {
        KitCopy("io.github.hengxin666:hx-ui-kt:0.5.0", label = "坐标", field = true, onCopied = { toast("已复制") })
    }
    if (sheet) Sheet({ sheet = false }) {
        SheetHeader("新建")
        KitRowGroup(Modifier.padding(16.dp)) {
            Entry("message-circle", "新会话", "和 Agent 聊", null) { sheet = false }
            Entry("folder", "新项目", "带工作区", null) { sheet = false }
            Entry("users", "新群", "拉人进来", null) { sheet = false }
        }
    }
    KitConfirm(confirm, "删除这条?", onConfirm = { toast("已删除") }, onDismiss = { confirm = false }, action = "删除", description = "删除后不能恢复。", danger = true)
    if (dialog) GlassDialog({ dialog = false }) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("对话框", c.text, 22, weight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            Text("浮层用 popover 底与投影, 遮罩淡入。", c.textSecondary, 15, maxLines = 3)
            HxButton("好", onClick = { dialog = false }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StatesDemo() {
    var p by remember { mutableStateOf(0.62f) }
    var busy by remember { mutableStateOf(true) }
    Demo(0, "转圈", "DelayedSpinner 晚 200ms 才出现, 出现后至少留 300ms。") {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Spinner()
            Spinner(28.dp, Aioa.colors.accent)
            DelayedSpinner(busy)
            HxButton(if (busy) "停" else "转", onClick = { busy = !busy }, size = HxButtonSize.Sm, variant = HxButtonVariant.Outline)
        }
    }
    Demo(1, "进度") {
        ProgressBar(p)
        ProgressLine(p)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (v in listOf(0.1f, 0.62f, 1f)) HxButton("${(v * 100).toInt()}%", onClick = { p = v }, size = HxButtonSize.Sm, variant = HxButtonVariant.Outline)
        }
    }
    Demo(2, "骨架") { KitLoading(rows = 3) }
    Demo(3, "空") { KitQuiet("还没有消息", action = { HxButton("去逛逛", onClick = {}, size = HxButtonSize.Sm) }) }
    Demo(4, "出错") { KitError("网络断开, 3 秒后重试", onRetry = { toast("重试") }) }
}

private val week = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
private fun ChartsDemo() {
    val c = Aioa.colors
    var seed by remember { mutableIntStateOf(0) }
    val vals = remember(seed) { List(12) { i -> (60 + 18 * kotlin.math.sin((i + seed * 2.3) / 1.7) + 6 * kotlin.math.cos(i * 1.3 + seed)).toFloat() } }
    Demo(0, "折线", "按住拖动看读数; 换一组数据曲线按 gentle 过渡。") {
        LineChart(vals.mapIndexed { i, v -> Point("${i + 1}月", v) }, unit = "ms", refs = listOf(ChartRef(70f, "目标", c.success)))
        HxButton("换一组", onClick = { seed++ }, size = HxButtonSize.Sm, variant = HxButtonVariant.Outline)
    }
    Demo(1, "面积与迷你线") {
        AreaChart(vals, modifier = Modifier.fillMaxWidth().height(96.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Sparkline(vals, Modifier.size(width = 140.dp, height = 40.dp))
            MiniSpark(vals, modifier = Modifier.width(140.dp), tip = { "${vals[it].toInt()}" })
        }
    }
    Demo(2, "环") {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            RingMeter(listOf(TickPart(0.45f, c.text), TickPart(0.2f, c.text), TickPart(0.05f, c.danger))) { Text("65%", c.text, 13) }
            Ring(0.72f, modifier = Modifier.size(56.dp)) { Text("72", c.text, 13) }
        }
    }
    Demo(3, "占比与用量", "灰阶为主, 只有失败段与过线的条着色 (到 80% 警告, 到 90% 严重)。") {
        val parts = listOf(TickPart(0.82f, c.text, "2xx"), TickPart(0.1f, c.text, "3xx"), TickPart(0.06f, c.text, "4xx"), TickPart(0.02f, c.danger, "5xx"))
        TickMeter(parts)
        TickLegend(parts)
        Meter(0.36f)
        Meter(0.86f)
        Meter(0.93f, strong = true)
        UsageBar("内存", 5.2f, 8f, "GB")
    }
    Demo(4, "热力") {
        Heatmap(List(7 * 16) { i -> (i * 7 + i / 5) % 5 }, rows = 7, modifier = Modifier.fillMaxWidth())
        HeatScale()
    }
    Demo(5, "排行") {
        RankBars(
            listOf(RankItem("HX-AIOA", "128", 1f), RankItem("HX-UI-KT", "86", 0.67f), RankItem("hxoa", "41", 0.32f), RankItem("blog", "12", 0.1f)),
        )
    }
    Demo(6, "堆叠柱与组合图") {
        StackBars(List(7) { i -> listOf(3f + i % 3, 2f + (i * 2) % 4, 1f + i % 2) }, listOf(c.chart1, c.chart2, c.chart3), labels = week, legend = listOf("读", "写", "删"))
        ComboChart(
            week,
            listOf(ComboSeries("请求", listOf(12f, 18f, 15f, 22f, 30f, 26f, 20f), c.accent, ComboKind.BAR), ComboSeries("延迟", listOf(40f, 38f, 52f, 47f, 60f, 44f, 41f), c.warning)),
        )
    }
    Demo(7, "状态格与走势") {
        StatusCells(List(30) { i -> if (i == 11) CellStatus.Down else if (i % 9 == 4) CellStatus.Degraded else CellStatus.Up })
        TrendChart(vals.take(8), plan = vals.takeLast(4), target = 70f)
    }
}

@Composable
private fun DataDemo() {
    val c = Aioa.colors
    Demo(0, "数字卡") {
        DataCard("cpu", "CPU", "37", unit = "%", delta = "-4%", deltaTone = c.success, caption = "过去 1 小时", chart = { col -> MiniSpark(listOf(5f, 7f, 6f, 9f, 8f, 6f, 5f, 4f), col, Modifier.size(width = 96.dp, height = 28.dp)) })
        StatCard("memory-stick", "内存", 5.2f, "GB", delta = "+0.3", trend = listOf(4f, 4.5f, 5f, 4.8f, 5.2f))
    }
    Demo(1, "大读数与滚动数字") {
        BigReadout("今日消息", "1,284", unit = "条", note = "比昨天多 12%")
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CountUp(4096, 28, c.text, suffix = " 次")
            CountUp(98, 28, c.text, suffix = "%")
        }
        Readouts(listOf(Readout("最高", "82ms"), Readout("最低", "31ms"), Readout("均值", "47ms")))
    }
    Demo(2, "指标与事实") {
        KitStats(listOf(KitStat("12", "在线"), KitStat("3", "告警", KitTone.Warning), KitStat("0", "宕机", KitTone.Success)))
        KitFacts(listOf(KitFact("版本", "0.5.0"), KitFact("令牌", "HX-UI ${HxUi.VERSION}"), KitFact("状态", "已发布", KitTone.Success)))
    }
    Demo(3, "表格") {
        KitTable(listOf("组件", "状态", "动效"), listOf(listOf("HxButton", "完成", "press"), listOf("Sheet", "完成", "page"), listOf("KitRow", "完成", "press + color")))
    }
    Demo(4, "格子") {
        KitCellGrid(List(12) { i -> KitGridCell("c$i", "${i + 1}", on = i % 3 != 0, tone = if (i == 5) KitTone.Danger else KitTone.Success) }, title = "节点", note = "绿色在线")
    }
    Demo(5, "代码块") {
        CodeBlock("HxTheme(Appearance(dark = true, kt = HxKtSkin.Ink)) {\n    HxButton(\"OK\", onClick = {})\n}", title = "用法", language = "kotlin")
    }
    Box(Modifier.height(8.dp))
}
