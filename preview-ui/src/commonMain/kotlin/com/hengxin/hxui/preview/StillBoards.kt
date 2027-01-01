// 预览端 "静" 数据三屏: 照新稿 v4 的 需要你 · 数据 / 主机详情 / CF 额度, 只用库件拼, 截图与展板并排对照; 数据取展板同一组 (seed 7)
package com.hengxin.hxui.preview

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/** 三屏, 顺序同展板下排。 */
enum class StillBoard(val title: String) { Bell("需要你 · 数据"), Host("主机详情"), Cf("CF 额度") }

/** 主机详情的 CPU 近 1 小时 (展板 v6 gen.py 同一组, seed 7, 72 个点, 现在 36.4)。 */
val CPU_1H = listOf(
    42.2f, 38.9f, 40.0f, 36.0f, 36.1f, 34.7f, 30.5f, 30.4f, 26.0f, 25.2f, 21.2f, 20.0f, 20.0f, 22.7f, 20.0f, 20.0f, 20.9f, 24.8f, 25.3f, 24.1f, 28.2f, 23.9f, 27.0f, 24.9f,
    21.5f, 20.0f, 20.0f, 22.6f, 20.0f, 20.5f, 21.6f, 20.8f, 21.6f, 20.0f, 20.0f, 20.0f, 22.0f, 21.7f, 20.3f, 21.5f, 21.4f, 20.0f, 23.0f, 25.1f, 23.2f, 24.2f, 24.8f, 28.5f,
    30.9f, 29.4f, 34.0f, 31.0f, 30.6f, 33.2f, 30.4f, 30.1f, 25.8f, 27.1f, 29.3f, 29.8f, 32.9f, 31.1f, 32.6f, 33.3f, 33.7f, 34.0f, 34.4f, 34.8f, 35.2f, 35.6f, 36.0f, 36.4f,
)

/** 第 i 个点是几分钟前 (72 个点铺 1 小时)。 */
fun agoOf(i: Int, n: Int): String = ((n - 1 - i) * 60 / (n - 1)).let { if (it == 0) "现在" else "$it 分钟前" }

private val HOURS = listOf(537f, 396f, 317f, 476f, 214f, 232f, 427f, 384f, 256f, 549f, 348f, 250f, 415f, 384f, 195f, 506f, 214f, 555f, 451f, 458f, 567f, 610f, 580f, 592f)

@Composable
fun StillBoardPage(board: StillBoard, onBack: () -> Unit) {
    when (board) {
        StillBoard.Bell -> BellBoard()
        StillBoard.Host -> HostBoard(onBack)
        StillBoard.Cf -> CfBoard(onBack)
    }
}

@Composable
private fun StatusLine() {
    val c = Aioa.colors
    Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 34.dp, end = 30.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        StillText("21:08", c.text, 15f, Modifier.weight(1f), weight = FontWeight.SemiBold)
        // 样机的信号与电池 (展板 sb 的两个小图), 只为截图对照
        Canvas(Modifier.size(16.dp, 11.dp)) {
            val bw = 3.dp.toPx(); val r = CornerRadius(0.7f.dp.toPx())
            listOf(7f to 4f, 5f to 6f, 2.5f to 8.5f, 0f to 11f).forEachIndexed { i, (y, h) ->
                drawRoundRect(c.text, Offset(i * 4.3f.dp.toPx(), y.dp.toPx()), Size(bw, h.dp.toPx()), r)
            }
        }
        Spacer(Modifier.width(6.dp))
        Canvas(Modifier.size(24.dp, 12.dp)) {
            val d = 1.dp.toPx()
            drawRoundRect(c.text.copy(alpha = 0.4f), Offset(0.5f * d, 0.5f * d), Size(20.5f * d, 11f * d), CornerRadius(3.2f * d), style = Stroke(d))
            drawRoundRect(c.text, Offset(2f * d, 2f * d), Size(13f * d, 8f * d), CornerRadius(1.8f * d))
            drawRoundRect(c.text.copy(alpha = 0.4f), Offset(22f * d, 4f * d), Size(1.5f * d, 4f * d), CornerRadius(0.75f * d))
        }
    }
}

/** 样机底部的手势条 (132 x 5, 离底 9)。 */
@Composable
private fun BoxScope.GestureBar() {
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp).width(132.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Aioa.colors.text.copy(alpha = 0.9f)))
}

@Composable
private fun PhoneHead(title: String, sub: String, onBack: () -> Unit) {
    val c = Aioa.colors
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(44.dp).pressable(onBack), contentAlignment = Alignment.Center) { Icon("chevron-left", c.text, 22.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            StillText(title, c.text, 18f, weight = FontWeight.SemiBold)
            StillText(sub, c.textTertiary, 12.5f)
        }
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Icon("ellipsis", c.text, 22.dp) }
    }
}

@Composable
private fun Screen(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Aioa.colors.background)) {
        Column(Modifier.fillMaxSize()) { StatusLine(); content() }
        GestureBar()
    }
}

@Composable
private fun HostBoard(onBack: () -> Unit) {
    var tab by remember { mutableStateOf("概览") }
    Screen {
        PhoneHead("nas-01", "在线 · 192.168.1.10 · Debian 13", onBack)
        Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            LineTabs(listOf("概览", "插件"), tab, { it }, { tab = it }, Modifier.padding(bottom = 18.dp))
            // 走势数字卡 (展板 v6 A, 布局跟用户设置): 替掉原来的大数字 + 右边细灰线
            StatTrendCard(
                CPU_1H, "36.4", Modifier.padding(bottom = 20.dp), label = "CPU", unit = "%", caption = "4 核 · 负载 1.42",
                axis = listOf("1 小时前", "30 分", "现在 36.4%"), range = "近 1 小时", at = { i -> agoOf(i, CPU_1H.size) },
            )
            StillSection {
                StillColumns {
                    StillStat("9.9", Modifier.weight(1f), label = "内存", unit = " / 16 GB", size = StatSize.Medium) { Meter(0.62f, Modifier.fillMaxWidth()) }
                    StillStat("3.3", Modifier.weight(1f), label = "磁盘", unit = " / 4 TB", size = StatSize.Medium) { Meter(0.82f, Modifier.fillMaxWidth()) }
                }
            }
            StillSection { StatRow(listOf("下行" to "104 KB/s", "上行" to "44 KB/s", "在线率" to "99.8%", "已运行" to "12 天")) }
            StillSection(title = "在线", meta = "近 24 小时", divider = false, pad = 18.dp) {
                StatusCells(List(48) { if (it == 40) CellStatus.Degraded else CellStatus.Up }, ticks = listOf(ChartTick(0f, "昨天 21:00"), ChartTick(1f, "现在", now = true)))
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CapsuleButton("更新探针", {}, Modifier.weight(1f))
                CapsuleButton("打开终端", {}, Modifier.weight(1f), primary = true)
            }
        }
    }
}

@Composable
private fun CfBoard(onBack: () -> Unit) {
    Screen {
        PhoneHead("CF 额度", "今天 · 08:00 重置", onBack)
        Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            QuotaRow("Workers 请求", 0.41f, caption = "41,022 / 100,000 次 · 按现在的速度，到重置约用到 78%", modifier = Modifier.padding(bottom = 18.dp))
            HairLine(Modifier.padding(bottom = 16.dp))
            QuotaRow("DO 存储", 0.86f, caption = "4.3 GB / 5.0 GB · 整个账号", modifier = Modifier.padding(bottom = 18.dp))
            HairLine(Modifier.padding(bottom = 16.dp))
            StillSection(title = "DO 请求", meta = "每小时", divider = false, pad = 18.dp) {
                StillStat("12.1k", caption = "次，比昨天同时段多 12%", size = StatSize.Large, inline = true, modifier = Modifier.padding(bottom = 14.dp))
                FocusBars(HOURS, axis = false, height = 88.dp, ticks = listOf(ChartTick(0f, "08:00"), ChartTick(0.5f, "20:00"), ChartTick(1f, "现在", now = true)), fmt = { "${it.toInt()} 次" }, labels = emptyList())
            }
            StillSection(title = "状态码", meta = "近 24 小时", divider = false, pad = 0.dp) {
                val c = Aioa.colors
                val parts = listOf(TickPart(0.82f, c.text, "2xx"), TickPart(0.10f, c.text, "3xx"), TickPart(0.06f, c.text, "4xx"), TickPart(0.02f, c.danger, "5xx"))
                TickMeter(parts, Modifier.padding(top = 2.dp))
                TickLegend(parts, Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun BellBoard() {
    val c = Aioa.colors
    var seg by remember { mutableStateOf("数据") }
    Box(Modifier.fillMaxSize().background(c.background)) {
        Column {
            StatusLine()
            // 弹层后面是变暗的会话页头 (展板 .scr.dim)
            Row(Modifier.fillMaxWidth().alpha(0.5f).padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Icon("chevron-left", c.text, 22.dp) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { StillText("消息", c.text, 16f, weight = FontWeight.SemiBold) }
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Icon("ellipsis", c.text, 22.dp) }
            }
        }
        // 遮罩: 深 45%, 浅 28% (v4 / v3 的 scrim)
        Box(Modifier.fillMaxSize().background(c.scrim.copy(alpha = if (Aioa.tokens.dark) 0.45f else 0.28f)))
        Column(
            Modifier.padding(start = 8.dp, end = 8.dp, top = 96.dp, bottom = 8.dp).fillMaxSize()
                .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomStart = 46.dp, bottomEnd = 46.dp)).background(c.surface)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(stillInk().track))
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("需要你", c.text, 22, Modifier.weight(1f), weight = FontWeight.SemiBold)
                StillSegment(listOf("协作 2", "数据"), seg, { it }, { seg = it })
            }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StillBlock("Agent 今天", meta = "1 个在跑") {
                    LaneChart(
                        listOf(Lane("HX-AIOA 开发", listOf(0.12f..0.18f, 0.30f..0.39f)), Lane("HX-AIOA 反馈", listOf(0.22f..0.26f, 0.37f..0.422f)), Lane("HXLoLi-Studio", listOf(0.04f..0.07f))),
                        axis = listOf("00:00", "12:00", "24:00"), now = 0.42f, nowLabel = "10:04", modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
                StillBlock("告警", meta = "2 条没处理") {
                    HairList(listOf(Triple("vps-1 磁盘 93%", "主机探针 · 3 分钟前 · / 分区剩 2.1 GB", DataTone.Critical), Triple("CI 失败：HX-AIOA main", "GitHub · 18 分钟前 · 截图任务", DataTone.Warn))) { (t, s, k) ->
                        AlertRow(t, s, k, onClick = {})
                    }
                }
                StillBlock("设备", meta = "2 台在线") {
                    val devices = listOf(Triple("nas-01", "52°C", listOf(0.36f, 0.62f, 0.71f)), Triple("vps-1", "41°C", listOf(0.08f, 0.41f, 0.93f)))
                    devices.forEachIndexed { i, (name, temp, v) ->
                        // 第二台起: 上留 14, 发丝线, 再留 12 (展板 .dv+.dv)
                        if (i > 0) HairLine(Modifier.padding(top = 14.dp, bottom = 12.dp))
                        SectionHead(name, Modifier.padding(bottom = 10.dp), meta = temp, sizeSp = StillType.ROW, weight = FontWeight.Medium)
                        MeterRows(listOf(MeterItem("CPU", v[0]), MeterItem("内存", v[1]), MeterItem("磁盘", v[2])))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        GestureBar()
    }
}

/** 组件页 "数据 · 静": 每个件一块, 深浅皮都能切。 */
@Composable
internal fun StillDemo(onBoard: (StillBoard) -> Unit) {
    val c = Aioa.colors
    var n by remember { mutableStateOf(0) }
    val cpu = remember(n) { if (n == 0) CPU_1H else CPU_1H.mapIndexed { i, v -> (v + n * 3 + (i * n * 7) % 9).coerceAtMost(95f) } }
    Demo(0, "三屏样张", "照新稿 v4 用库件拼出的整屏: 点开看。") {
        StillBoard.entries.forEach { b -> KitRow(b.title, onClick = { onBoard(b) }) }
    }
    Demo(1, "走势数字卡", "A 数字在上, 走势铺满下半张卡; B 走势当整张卡的底。按住拖动读数, 数字变化逐位滚动; 线条风格与颜色跟外观设置。") {
        val now = trendFmt(cpu.last())
        StatTrendCard(cpu, now, label = "CPU", unit = "%", caption = "4 核 · 负载 1.42", layout = StatLayout.Stacked, axis = listOf("1 小时前", "30 分", "现在 $now%"), at = { i -> agoOf(i, cpu.size) })
        StatTrendCard(cpu, now, label = "CPU", unit = "%", caption = "4 核 · 负载 1.42", layout = StatLayout.Backdrop, range = "近 1 小时", at = { i -> agoOf(i, cpu.size) })
        HxButton("换一组", onClick = { n++ }, size = HxButtonSize.Sm, variant = HxButtonVariant.Outline)
        StatRow(listOf("下行" to "104 KB/s", "上行" to "44 KB/s", "在线率" to "99.8%"))
    }
    Demo(2, "占用条", "连续细条: 正常是灰, 到 80% 警告, 到 90% 严重。") {
        MeterRows(listOf(MeterItem("CPU", 0.36f), MeterItem("内存", 0.84f), MeterItem("磁盘", 0.93f)))
        QuotaRow("Workers 请求", 0.41f, caption = "41,022 / 100,000 次 · 按现在的速度，到重置约用到 78%")
    }
    Demo(3, "柱与占比", "只亮现在那根柱; 占比条只有失败段着色。") {
        FocusBars(HOURS, axis = false, height = 72.dp, ticks = listOf(ChartTick(0f, "08:00"), ChartTick(1f, "现在", now = true)))
        val parts = listOf(TickPart(0.82f, c.text, "2xx"), TickPart(0.10f, c.text, "3xx"), TickPart(0.06f, c.text, "4xx"), TickPart(0.02f, c.danger, "5xx"))
        TickMeter(parts)
        TickLegend(parts)
    }
    Demo(4, "时间轴与在线条", "泳道段是中性灰, 现在线是朱色; 在线条只给出事的格上色。") {
        LaneChart(listOf(Lane("开发", listOf(0.1f..0.3f, 0.5f..0.62f)), Lane("反馈", listOf(0.35f..0.45f))), axis = listOf("00:00", "12:00", "24:00"), now = 0.58f, nowLabel = "14:00")
        StatusCells(List(36) { if (it == 20) CellStatus.Degraded else if (it == 31) CellStatus.Down else CellStatus.Up }, ticks = listOf(ChartTick(0f, "昨天"), ChartTick(1f, "现在", now = true)))
    }
    Demo(5, "多系列走势", "值为空的格断开不补, 参考线虚线, 按住读这一刻每个系列。") {
        val rx = List(30) { i -> if (i in 12..14) null else (20 + (i * 7) % 23).toFloat() }
        val tx = List(30) { i -> if (i in 12..14) null else (8 + (i * 5) % 11).toFloat() }
        AreaTrend(List(30) { "${10 + it / 6}:${(it % 6) * 10}".padEnd(5, '0') }, listOf(AreaSeries("下行", rx), AreaSeries("上行", tx)), 50f, refs = listOf(ChartRef(40f, "40K/s", c.warning)), fmt = { "${it.toInt()}K" })
    }
    Demo(6, "告警行与控件", "发丝线分行; 下划线页签, 胶囊分段, 胶囊按钮。") {
        HairList(listOf("vps-1 磁盘 93%" to DataTone.Critical, "CI 失败" to DataTone.Warn)) { (t, k) -> AlertRow(t, "主机探针 · 3 分钟前", k, onClick = {}) }
        var tab by remember { mutableStateOf("概览") }
        LineTabs(listOf("概览", "插件"), tab, { it }, { tab = it })
        var seg by remember { mutableStateOf("数据") }
        StillSegment(listOf("协作 2", "数据"), seg, { it }, { seg = it })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CapsuleButton("更新探针", {}, Modifier.weight(1f))
            CapsuleButton("打开终端", {}, Modifier.weight(1f), primary = true)
        }
    }
}
