@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hengxin.hxui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 预览端声明的三个渠道: 消息 (高, 横幅), 提醒 (默认), 下载 (低, 不响); 前两个在 "社交" 组, 下载在 "系统" 组。 */
object NotifyDemo {
    val chat = HxChannel("demo.chat", "消息", HxImportance.High, "私聊与 @我, 横幅弹出", group = "social", groupName = "社交")
    val remind = HxChannel("demo.remind", "提醒", HxImportance.Default, "日程与待办", group = "social", groupName = "社交")
    val download = HxChannel("demo.download", "下载", HxImportance.Low, "后台任务进度, 不响", group = "system", groupName = "系统")
    val all = listOf(chat, remind, download)

    fun setup(n: HxNotifier) = n.channels(*all.toTypedArray())

    fun plain(n: HxNotifier) = n.post(HxNotice("小漪", "今晚八点开会, 别忘了带电脑", channel = chat.id, route = "notify/plain"))

    fun bigText(n: HxNotifier) = n.post(
        HxNotice(
            "周报已生成", "展开看全文",
            channel = remind.id,
            style = HxNoticeStyle.BigText("本周合入 12 个 PR, 关闭 9 张单。HX-UI-KT 新增系统通知: 渠道管理, 五种样式, 重要程度与分组, 点击跳转, 权限前置引导。下周计划: 预览端接入更多样张, 补桌面截图。"),
            route = "notify/bigtext",
        ),
    )

    fun bigPicture(n: HxNotifier) = n.post(
        HxNotice("新壁纸", "Ink 与 Indigo 两档品牌色", channel = remind.id, style = HxNoticeStyle.BigPicture(poster()), route = "notify/picture"),
    )

    fun progress(n: HxNotifier, id: Int, v: Float?) = n.post(
        HxNotice(
            if (v != null && v >= 1f) "下载完成" else "正在下载 hx-ui-kt-0.3.0.aar",
            if (v == null) "准备中" else if (v >= 1f) "点开查看" else "${(v * 100).toInt()}%",
            channel = download.id, style = HxNoticeStyle.Progress(v), id = id, route = "notify/progress",
        ),
    )

    fun actions(n: HxNotifier) = n.post(
        HxNotice(
            "衡岚 邀请你审阅 PR #8", "HX-UI-KT 系统通知",
            channel = chat.id,
            actions = listOf(HxNoticeAction("去审阅", "notify/action/review"), HxNoticeAction("稍后", "notify/action/later")),
            route = "notify/action",
        ),
    )

    fun group(n: HxNotifier) {
        listOf("青禾" to "构建过了", "衡岚" to "截图已贴", "小漪" to "可以合了").forEach { (who, what) ->
            n.post(HxNotice(who, what, channel = chat.id, group = "demo.room", route = "notify/group/$who"))
        }
    }

    /** 一次把五种样式和一组都发出来 (CI 实测与 "全部发一遍" 按钮用)。 */
    fun everything(n: HxNotifier) {
        setup(n)
        plain(n); bigText(n); bigPicture(n); progress(n, 4242, 0.6f); actions(n); group(n)
    }

    /** 大图样张: 代码画的渐变海报, 不带资源文件。 */
    fun poster(w: Int = 720, h: Int = 360): ImageBitmap {
        val img = ImageBitmap(w, h)
        val c = Canvas(img)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { color = HxKt.canvas })
        val p = Paint()
        Brush.linearGradient(listOf(Color(0xFF8B8DF9), Color(0xFF0B0B0D)), Offset.Zero, Offset(w.toFloat(), h.toFloat())).applyTo(androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat()), p, 1f)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        c.drawCircle(Offset(w * 0.72f, h * 0.42f), h * 0.3f, Paint().apply { color = Color(0xFFF4F4F5).copy(alpha = 0.9f) })
        c.drawCircle(Offset(w * 0.3f, h * 0.7f), h * 0.16f, Paint().apply { color = Color(0xFFF5AE39) })
        return img
    }
}

/** 点了哪条通知回来的 (安卓壳从 Intent 里取出后写进 PreviewState.arrived)。 */
@Composable
internal fun NotifyPage(state: PreviewState) {
    val c = Aioa.colors
    val n = rememberHxNotifier()
    val scope = rememberCoroutineScope()
    var channels by remember { mutableStateOf(emptyList<HxChannel>()) }
    var active by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    fun sync() { channels = n.channelList().filter { it.id.startsWith("demo.") }; active = n.activeCount() }
    LaunchedEffect(Unit) { NotifyDemo.setup(n); sync() }
    LaunchedEffect(n.status) { sync() }
    fun send(f: (HxNotifier) -> Unit) {
        n.refresh()
        if (n.status == HxNotifyStatus.Ready) { f(n); sync(); kitToast("已发出, 下拉通知栏看看") }
        else if (n.status == HxNotifyStatus.Unsupported) kitToast("桌面端不弹系统通知")
        else n.request()
    }

    PageFrame("通知", onBack = state::pop, sub = n.status.title) {
        state.arrived?.let { r -> KitNotice("从通知点进来的: $r", KitTone.Success, Modifier.hxAppear(0), title = "跳转成功", icon = "circle-check") }
        HxNotifyGate(n, Modifier.hxAppear(0), showUnsupported = true)
        KitStats(
            listOf(
                KitStat(if (n.status == HxNotifyStatus.Ready) "开" else "关", "权限", if (n.status == HxNotifyStatus.Ready) KitTone.Success else KitTone.Warning),
                KitStat("${channels.size}", "渠道"),
                KitStat("$active", "通知栏里"),
            ),
            Modifier.hxAppear(1),
        )
        NoteBlock(2, "样式", "五种常用样式, 每个按钮发一条真的系统通知。") {
            Buttons {
                HxButton("普通", onClick = { send { NotifyDemo.plain(it) } }, icon = "bell", variant = HxButtonVariant.Secondary)
                HxButton("大文本", onClick = { send { NotifyDemo.bigText(it) } }, icon = "file-text", variant = HxButtonVariant.Secondary)
                HxButton("大图", onClick = { send { NotifyDemo.bigPicture(it) } }, icon = "image", variant = HxButtonVariant.Secondary)
                HxButton("进度", loading = running, onClick = {
                    send { nn ->
                        running = true
                        scope.launch {
                            NotifyDemo.progress(nn, 4242, null); delay(600)
                            for (i in 1..10) { NotifyDemo.progress(nn, 4242, i / 10f); delay(350) }
                            running = false; sync()
                        }
                    }
                }, icon = "download", variant = HxButtonVariant.Secondary)
                HxButton("带按钮", onClick = { send { NotifyDemo.actions(it) } }, icon = "message-circle", variant = HxButtonVariant.Secondary)
            }
        }
        NoteBlock(3, "分组", "同组三条收成一叠, 库自动补组摘要; 重要程度跟着渠道走。") {
            Buttons {
                HxButton("发一组 (3 条)", onClick = { send { NotifyDemo.group(it) } }, icon = "layers", variant = HxButtonVariant.Secondary)
                HxButton("全部发一遍", onClick = { send { NotifyDemo.everything(it) } }, icon = "send")
            }
        }
        Column(Modifier.hxAppear(4)) {
            SectionTitle("渠道", count = channels.size, top = 0.dp)
            KitRowGroup {
                channels.forEach { ch ->
                    val blocked = n.status(ch.id) == HxNotifyStatus.ChannelBlocked
                    KitRow(
                        ch.name,
                        sub = ch.description,
                        value = if (blocked) "已关闭" else ch.importance.label,
                        valueTone = if (blocked) KitTone.Danger else if (ch.importance == HxImportance.High) KitTone.Primary else KitTone.Muted,
                        tags = listOfNotNull(ch.groupName?.let { KitTag(it) }),
                        end = { MetaChevron() },
                        onClick = { n.openSettings(ch.id) },
                    )
                }
                if (channels.isEmpty()) KitRow("没有渠道", sub = "桌面端只记录, 不创建系统渠道")
            }
        }
        Column(Modifier.hxAppear(5)) {
            SectionTitle("管理", top = 0.dp)
            KitRowGroup {
                KitRow("系统通知设置", sub = "应用级开关与全部渠道", lead = { GlassGlyph("settings") }, end = { MetaChevron() }, onClick = { n.openSettings() })
                KitRow("清空通知栏", sub = "撤掉本应用发出的全部通知", lead = { GlassGlyph("trash-2") }, onClick = { n.cancelAll(); sync() })
            }
        }
        CodeBlock(
            """
            val n = rememberHxNotifier()
            HxNotifyGate(n)   // 没权限时的提示卡
            n.channels(HxChannel("chat", "消息", HxImportance.High))
            n.postOrAsk(HxNotice("小漪", "开会了", channel = "chat", route = "chat/42"))
            """.trimIndent(),
            Modifier.hxAppear(6),
            title = "Kotlin",
            language = "kotlin",
        )
        Text("点任意一条通知会回到这一页, 顶上显示它带的路由。", c.textSecondary, 13, maxLines = 2)
    }
}

@Composable
private fun NoteBlock(i: Int, title: String, note: String, content: @Composable () -> Unit) {
    val c = Aioa.colors
    KitBlock(title, Modifier.hxAppear(i)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(note, c.textSecondary, 13, maxLines = 3)
            content()
        }
    }
}

@Composable
private fun Buttons(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
