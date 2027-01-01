// HX-UI: 无对应件; 详情页的证据件: 阶段进度, 负责人行, 引用块, 分节, 验收清单
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 顶边一条发丝线 (分节, 负责人行) */
internal fun Modifier.topHairline(color: androidx.compose.ui.graphics.Color): Modifier =
    drawBehind { drawLine(color, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }

/** 阶段进度: 4dp 细条 (主字色走到 fraction) + 下方阶段名, 当前阶段主字色加粗; fraction 变化走 smooth */
@Composable
fun HxStages(stages: List<String>, current: Int, fraction: Float, modifier: Modifier = Modifier) {
    val k = messageInk()
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), hxSpec(HxMotion.smooth()), label = "stages")
    Point("ui.message.stages") {
        Column(modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp)) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(k.fill)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(2.dp)).background(k.ink))
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                stages.forEachIndexed { i, s ->
                    if (i == current) MessageText(s, 12.5f, k.ink, weight = FontWeight.SemiBold) else MessageText(s, 12.5f, k.ink3)
                }
            }
        }
    }
}

/** 负责人行: 头像 36 + 名称 + 灰字副文 (租约, 上次进展) + 右侧小胶囊按钮; 顶边发丝线 */
@Composable
fun HxOwnerRow(
    name: String,
    sub: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    avatar: @Composable () -> Unit = { HxAvatar(HxAvatarKind.Agent, 36.dp) },
) {
    val k = messageInk()
    Point("ui.message.owner") {
        Row(
            modifier.fillMaxWidth().topHairline(k.line).padding(top = 12.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            avatar()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MessageText(name, 15f, k.ink, weight = FontWeight.SemiBold)
                MessageText(sub, 12.5f, k.ink3)
            }
            if (action != null) {
                Box(
                    Modifier.height(32.dp).clip(RoundedCornerShape(16.dp)).background(k.surface2)
                        .then(if (onAction != null) Modifier.kitClickable(onClick = onAction) else Modifier)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { MessageText(action, 13f, k.ink, weight = FontWeight.Medium) }
            }
        }
    }
}

/** 引用块: 左 2dp 填充色线 + 原话 + 来源时间 */
@Composable
fun HxQuote(text: String, modifier: Modifier = Modifier, cite: String? = null) {
    val k = messageInk()
    Point("ui.message.quote") {
        Column(
            modifier.fillMaxWidth().drawBehind { drawRect(k.fill, Offset.Zero, androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height)) }
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        ) {
            MessageText(text, 14f, k.ink2, lh = 1.55f, maxLines = Int.MAX_VALUE)
            cite?.let { MessageText(it, 12f, k.ink3, Modifier.padding(top = 8.dp)) }
        }
    }
}

/** 分节: 顶边发丝线, 粗标题 15 + 右侧灰字 (计数), 下面是内容; last 时底部不留白 */
@Composable
fun HxSection(title: String, modifier: Modifier = Modifier, meta: String? = null, last: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val k = messageInk()
    Column(modifier.fillMaxWidth().topHairline(k.line).padding(top = 12.dp, bottom = if (last) 0.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            MessageText(title, 15f, k.ink, weight = FontWeight.SemiBold)
            meta?.let { MessageText(it, 12.5f, k.ink3) }
        }
        content()
    }
}

/** 一条验收的状态: 通过, 未过, 还没验 */
enum class HxCheck { Pass, Fail, Pending }

@Immutable
data class HxCheckItem(val text: String, val state: HxCheck, val evidence: String? = null)

/** 验收清单: 通过 = 主字色实心勾, 未过 = 失败色淡底叉, 未验 = 虚线圈; 每条可带一行灰色证据; 状态变了标记颜色淡变 */
@Composable
fun HxChecklist(items: List<HxCheckItem>, modifier: Modifier = Modifier) {
    val k = messageInk()
    Point("ui.message.checklist") {
        Column(modifier.fillMaxWidth()) {
            items.forEach { it ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CheckMark(it.state, Modifier.padding(top = 1.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MessageText(it.text, 14f, k.ink, lh = 1.35f, maxLines = 3)
                        it.evidence?.let { e -> MessageText(e, 12f, k.ink3) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckMark(state: HxCheck, modifier: Modifier) {
    val k = messageInk()
    val face by animateColorAsState(
        when (state) { HxCheck.Pass -> k.ink; HxCheck.Fail -> k.failSoft; HxCheck.Pending -> k.ink.copy(alpha = 0f) },
        hxSpec(HxMotion.color()), label = "check",
    )
    Box(modifier.size(18.dp).clip(CircleShape).background(face), contentAlignment = Alignment.Center) {
        when (state) {
            HxCheck.Pass -> MessageIcon(MessageGlyph.Check, k.bg, 12.dp, 2.4f)
            HxCheck.Fail -> MessageIcon(MessageGlyph.Cross, k.fail, 11.dp, 2.4f)
            HxCheck.Pending -> Canvas(Modifier.size(18.dp)) {
                val w = 1.5.dp.toPx()
                drawCircle(k.ink3, size.minDimension / 2f - w / 2f, style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 1.6.dp.toPx()))))
            }
        }
    }
}
