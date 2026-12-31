// 预览端 "聊天与协作" 的入口页: 7 屏的目录, 底部三岛 (点岛弹层从岛长出来), 与每屏的全屏页
package com.hengxin.hxui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

@Composable
internal fun ChatPage(state: PreviewState) {
    val plus = rememberRiseAnchor()
    val bell = rememberRiseAnchor()
    var work by remember { mutableStateOf(false) }
    var need by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Aioa.colors.page)) {
        PageFrame("聊天与协作", onBack = state::pop, sub = "新稿 静 · ${Scene.entries.size} 屏, 都能点") {
            Tabs(CHAT_LOOKS.map { TabItem(it.first, it.second) }, state.chatLook?.name ?: "follow", { id -> state.chatLook = if (id == "follow") null else Look.valueOf(id) }, Modifier.fillMaxWidth())
            KitRowGroup(Modifier.hxAppear(0)) {
                Scene.entries.forEach { s -> KitRow(s.title, sub = s.sub, end = { MetaChevron() }, onClick = { state.push(Route.ChatScene(s)) }) }
            }
            Column(Modifier.hxAppear(1).padding(bottom = 96.dp)) {
                Text("底部三岛: 点 + 看在干活, 点铃铛看需要你; 弹层从点的那个岛长出来。", Aioa.colors.textSecondary, 13, maxLines = 3)
            }
        }
        HxIslandDock(
            lead = { HxIslandButton(MessageGlyph.Plus, anchor = plus) { work = true } },
            center = { HxIslandSwitcher("HX", "HengXin", "HX-AIOA") },
            trail = { HxIslandButton(MessageGlyph.Bell, dot = true, anchor = bell) { need = true } },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp),
        )
        HxRiseSheet(work, { work = false }, anchor = plus, fromRadius = 28.dp) {
            HxSheetHeader("在干活", trailing = { HxSheetCount("3 个") })
            HxWorkerList(
                listOf(
                    HxWorker("Codex", "#789 安卓窗口只给定时巡群任务", "工作中", 0.66f, "第 4 步，共 6 步", "画胶囊弹层"),
                    HxWorker("Claude Code", "#775 群文件按类型分组", "需要你", 0.75f, "第 3 步，共 4 步", "等你定压缩包算不算文档", needsYou = true),
                ),
            )
        }
        HxRiseSheet(need, { need = false }, anchor = bell, fromRadius = 28.dp) {
            HxSheetHeader("需要你")
            HxDecisionCard("#2423 议题卡结构化字段 · 待验收", "PR #2433 评审过了，CI 全绿", body = "合入后这条议题按验收规则自动标已结", actions = listOf(HxAction("合入") { need = false }, HxAction("看改动")))
        }
    }
}

/** 聊天页与它的各屏按 [PreviewState.chatLook] 换皮, 不动首页外观 */
@Composable
internal fun ChatLook(state: PreviewState, content: @Composable () -> Unit) {
    val look = state.chatLook ?: state.look
    // 字体等用户外观 (HxLook) 跟设置页走, 聊天页只换皮
    HxTheme(look.appearance.copy(hxLook = state.hxLook), overrides = look.skin) { Box(Modifier.fillMaxSize().background(Aioa.colors.page)) { content() } }
}

private val CHAT_LOOKS = listOf("ChatStill" to "静", "ChatStillLight" to "静 亮", "follow" to "跟随首页")

@Composable
internal fun ChatScenePage(scene: Scene, onBack: () -> Unit) {
    ChatScene(scene, onBack)
}
