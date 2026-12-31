// HX-UI: 无对应件; 需要你决策的卡, 在干活的工作者列表, 胶囊按钮
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 一个按钮: 文字与点击 */
@Immutable
data class HxAction(val label: String, val onClick: () -> Unit = {})

/** 胶囊按钮: primary 是主字色实心, 否则次面; 高度与字号按场合给 (卡里 36 / 13.5, 弹层底部 46 / 15) */
@Composable
fun HxPill(label: String, modifier: Modifier = Modifier, primary: Boolean = false, height: Dp = 36.dp, textSp: Float = 13.5f, onClick: () -> Unit = {}) {
    val k = messageInk()
    Box(
        modifier.height(height).clip(RoundedCornerShape(height / 2)).background(if (primary) k.ink else k.surface2)
            .kitClickable(onClick = onClick).padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) { MessageText(label, textSp, if (primary) k.bg else k.ink, weight = FontWeight.SemiBold) }
}

/**
 * 需要你决策的卡: 来源小灰字 + 右上可选标签 (标记色), 粗标题, 一句说明 (分歧), 2-3 个按钮 (第一个主按钮, 其余次面)
 * 只放能一下决定的事, 点完就回去干活
 */
@Composable
fun HxDecisionCard(
    source: String,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    tag: String? = null,
    actions: List<HxAction> = emptyList(),
) {
    val k = messageInk()
    Point("ui.message.decision") {
        Column(modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp)).background(k.bg).padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MessageText(source, 12f, k.ink3, Modifier.weight(1f, fill = false))
                tag?.let { MessageText(it, 12f, k.mark, weight = FontWeight.Medium) }
            }
            MessageText(title, 15.5f, k.ink, Modifier.padding(top = 9.dp), weight = FontWeight.SemiBold, lh = 1.35f, maxLines = 2)
            body?.let { MessageText(it, 13.5f, k.ink2, Modifier.padding(top = 5.dp), lh = 1.5f, maxLines = 4) }
            if (actions.isNotEmpty()) {
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    actions.forEachIndexed { i, a -> HxPill(a.label, primary = i == 0, onClick = a.onClick) }
                }
            }
        }
    }
}

/** 一个在干活的工作者: needsYou 时状态字用标记色; fraction 是 3dp 进度条, step 与 now 写在条下 */
@Immutable
data class HxWorker(
    val name: String,
    val task: String,
    val status: String,
    val fraction: Float,
    val step: String,
    val now: String,
    val needsYou: Boolean = false,
    val onClick: (() -> Unit)? = null,
)

/** 工作者列表 (在干活): 头像 36, 名称, 状态字, 任务一行, 3dp 灰进度条, 下方 "第 n 步" 与当前步骤; 行间发丝线, 末尾可带一行灰字 */
@Composable
fun HxWorkerList(
    workers: List<HxWorker>,
    modifier: Modifier = Modifier,
    footer: String? = null,
    avatar: @Composable (HxWorker) -> Unit = { HxAvatar(HxAvatarKind.Agent, 36.dp) },
) {
    val k = messageInk()
    Point("ui.message.workers") {
        Column(modifier.fillMaxWidth()) {
            workers.forEachIndexed { i, w ->
                Row(
                    Modifier.fillMaxWidth().then(if (i > 0) Modifier.topHairline(k.line) else Modifier)
                        .then(if (w.onClick != null) Modifier.kitClickable(scale = 1f, onClick = w.onClick) else Modifier)
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    avatar(w)
                    WorkerBody(w, Modifier.weight(1f))
                }
            }
            footer?.let { MessageText(it, 13f, k.ink3, Modifier.fillMaxWidth().topHairline(k.line).padding(top = 14.dp)) }
        }
    }
}

@Composable
private fun WorkerBody(w: HxWorker, modifier: Modifier) {
    val k = messageInk()
    val f by animateFloatAsState(w.fraction.coerceIn(0f, 1f), hxSpec(HxMotion.smooth()), label = "worker")
    val state by animateColorAsState(if (w.needsYou) k.mark else k.ink3, hxSpec(HxMotion.color()), label = "state")
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MessageText(w.name, 15.5f, k.ink, weight = FontWeight.SemiBold)
            MessageText(w.status, 12.5f, state, weight = if (w.needsYou) FontWeight.Medium else FontWeight.Normal)
        }
        MessageText(w.task, 14f, k.ink, Modifier.padding(top = 6.dp), lh = 1.4f)
        Box(Modifier.padding(top = 10.dp, bottom = 8.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(k.fill)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(2.dp)).background(k.ink2))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MessageText(w.step, 12.5f, k.ink3)
            MessageText(w.now, 12.5f, k.ink3)
        }
    }
}
