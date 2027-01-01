// HX-UI: 无对应件; 协作线程: "要做" 包裹块 (目标 + 约束小胶囊) 与类型化对话时间线 (请求, 复述, 追问, 回答, 进展 … 由调用方给字)
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** "要做" 包裹块: 页底色圆角 16, 小灰标签, 目标一句, 下面一排约束小胶囊 (验收几条, 只改哪里, 期限) */
@Composable
fun HxBrief(goal: String, modifier: Modifier = Modifier, label: String = "要做", chips: List<String> = emptyList()) {
    val k = messageInk()
    Point("ui.message.brief") {
        Column(modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(16.dp)).background(k.bg).padding(14.dp)) {
            MessageText(label, 12f, k.ink3, weight = FontWeight.Medium, lh = LABEL_LH)
            MessageText(goal, 14.5f, k.ink, Modifier.padding(top = 6.dp, bottom = 10.dp), lh = 1.5f, maxLines = 4)
            if (chips.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEach { c ->
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(k.surface2).padding(horizontal = 9.dp, vertical = 6.dp)) { MessageText(c, 12f, k.ink2) }
                    }
                }
            }
        }
    }
}

/** 对话的一条: 类型小标 (调用方的字), 发言人, 正文 */
@Immutable
data class HxEntry(val kind: String, val speaker: String, val text: String)

// 标签与发言人是行内字, 行盒按正文 16 / 1.3 撑到 20.8 (同新稿)
private const val LABEL_LH = 1.733f
private const val SPEAKER_LH = 1.6f

private val DOT = 6.dp
private val RING = 4.dp

/**
 * 类型化对话时间线: 左细线, 每条 类型小标 + 发言人 + 正文; current 那条 (默认最后一条) 的点是标记色带光圈, 正文转主字色
 * current 移动时点与字的颜色淡变
 */
@Composable
fun HxDialogue(entries: List<HxEntry>, modifier: Modifier = Modifier, current: Int = entries.lastIndex) {
    val k = messageInk()
    Point("ui.message.dialogue") {
        Column(modifier.padding(start = 4.dp).fillMaxWidth().drawBehind { drawRect(k.line, Offset.Zero, Size(1.dp.toPx(), size.height)) }) {
            entries.forEachIndexed { i, e -> EntryRow(e, i == current) }
        }
    }
}

@Composable
private fun EntryRow(e: HxEntry, cur: Boolean) {
    val k = messageInk()
    val dot by animateColorAsState(if (cur) k.mark else k.fill, hxSpec(HxMotion.color()), label = "dot")
    val ring by animateColorAsState(if (cur) k.markSoft else k.markSoft.copy(alpha = 0f), hxSpec(HxMotion.color()), label = "ring")
    val body by animateColorAsState(if (cur) k.ink else k.ink2, hxSpec(HxMotion.color()), label = "body")
    Box(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 15.dp, bottom = 13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MessageText(e.kind, 12f, k.ink3, Modifier.width(28.dp), lh = 1.4f)
            Column {
                MessageText(e.speaker, 13f, k.ink, weight = FontWeight.Medium, lh = SPEAKER_LH)
                MessageText(e.text, 14f, body, Modifier.padding(top = 2.dp), lh = 1.5f, maxLines = Int.MAX_VALUE)
            }
        }
        Box(Modifier.offset(x = (-2.5).dp - RING, y = 5.dp - RING).size(DOT + RING * 2).clip(CircleShape).background(ring).padding(RING).clip(CircleShape).background(dot))
    }
}
