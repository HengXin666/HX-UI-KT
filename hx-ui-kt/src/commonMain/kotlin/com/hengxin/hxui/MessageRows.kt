// HX-UI: 无对应件; 消息排法 "静": 回答无气泡纯排版, 自己的消息浅色胶囊靠右, 他人气泡带名字与头像; 附件行, 操作行, 时间分隔
package com.hengxin.hxui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 消息排法的尺寸 (新稿 v4): 回答 15.5 / 1.62, 气泡 15 / 1.5 圆角 18, 名字 12.5, 头像 32 与正文隔 10, 消息之间 22 */
object MessageMetrics {
    const val ANSWER_SP = 15.5f
    const val ANSWER_LH = 1.62f
    const val BUBBLE_SP = 15f
    const val BUBBLE_LH = 1.5f
    const val NAME_SP = 12.5f
    val AVATAR = 32.dp
    val AVATAR_GAP = 10.dp
    val GAP = 22.dp
    val PAGE = 20.dp
    val BUBBLE_MAX = 282.dp
    val WIDE_MAX = 308.dp
    val BUBBLE_RADIUS = 18.dp
}

/** 带 @ 提及的正文: 提及用次字中等字重, 其余照常 */
@Composable
fun mentionText(mention: String, rest: String): AnnotatedString {
    val k = messageInk()
    return buildAnnotatedString {
        withStyle(SpanStyle(color = k.ink2, fontWeight = FontWeight.Medium)) { append(mention) }
        append(rest)
    }
}

@Composable
private fun Bubble(text: AnnotatedString, mine: Boolean) {
    val k = messageInk()
    val shape = RoundedCornerShape(MessageMetrics.BUBBLE_RADIUS)
    val face = if (mine) k.surface2 else k.surface
    Box(
        Modifier.clip(shape).background(face).then(if (!mine && !k.dark) Modifier.border(1.dp, k.line, shape) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        MessageText(text, MessageMetrics.BUBBLE_SP, k.ink, lh = MessageMetrics.BUBBLE_LH, maxLines = Int.MAX_VALUE)
    }
}

/** 自己的消息: 靠右的次面胶囊, 最宽 282 */
@Composable
fun HxMine(text: AnnotatedString, modifier: Modifier = Modifier) {
    Point("ui.message.mine") {
        Row(modifier.fillMaxWidth().padding(bottom = MessageMetrics.GAP), horizontalArrangement = Arrangement.End) {
            Box(Modifier.widthIn(max = MessageMetrics.BUBBLE_MAX)) { Bubble(text, mine = true) }
        }
    }
}

@Composable
fun HxMine(text: String, modifier: Modifier = Modifier) = HxMine(AnnotatedString(text), modifier)

@Composable
private fun Who(name: String, role: String?) {
    val k = messageInk()
    val t = buildAnnotatedString {
        append(name)
        if (role != null) withStyle(SpanStyle(color = k.ink3, fontSize = ROLE_SP, fontWeight = FontWeight.Normal)) { append("  $role") }
    }
    MessageText(t, MessageMetrics.NAME_SP, k.ink3, Modifier.padding(top = 2.dp, bottom = 8.dp), weight = FontWeight.Medium)
}

private val ROLE_SP = 11.5.sp

/** 他人的消息: 头像 + 名字小灰字 + 面色气泡 */
@Composable
fun HxPeer(name: String, text: AnnotatedString, modifier: Modifier = Modifier, avatar: @Composable () -> Unit = { HxAvatar(HxAvatarKind.Person) }) {
    Point("ui.message.peer") {
        Row(modifier.fillMaxWidth().padding(bottom = MessageMetrics.GAP), horizontalArrangement = Arrangement.spacedBy(MessageMetrics.AVATAR_GAP)) {
            avatar()
            Column(Modifier.widthIn(max = MessageMetrics.BUBBLE_MAX)) {
                Who(name, null)
                Bubble(text, mine = false)
            }
        }
    }
}

@Composable
fun HxPeer(name: String, text: String, modifier: Modifier = Modifier) = HxPeer(name, AnnotatedString(text), modifier)

/**
 * Agent 或他人的回答: 头像 + 名字 (可带角色小字) + 不套气泡的内容列, 最宽 308
 * 内容里放 [HxAnswerText], [HxTrace], [HxHandoff], [HxResultList] 等, 各自管自己的上下间距
 */
@Composable
fun HxAnswer(
    name: String,
    modifier: Modifier = Modifier,
    role: String? = null,
    avatar: @Composable () -> Unit = { HxAvatar(HxAvatarKind.Agent) },
    content: @Composable ColumnScope.() -> Unit,
) {
    Point("ui.message.answer") {
        Row(modifier.fillMaxWidth().padding(bottom = MessageMetrics.GAP), horizontalArrangement = Arrangement.spacedBy(MessageMetrics.AVATAR_GAP)) {
            avatar()
            Column(Modifier.weight(1f).widthIn(max = MessageMetrics.WIDE_MAX)) {
                Who(name, role)
                content()
            }
        }
    }
}

/** 回答正文: 15.5 / 1.62 主字色 */
@Composable
fun HxAnswerText(text: AnnotatedString, modifier: Modifier = Modifier) {
    MessageText(text, MessageMetrics.ANSWER_SP, messageInk().ink, modifier, lh = MessageMetrics.ANSWER_LH, maxLines = Int.MAX_VALUE)
}

@Composable
fun HxAnswerText(text: String, modifier: Modifier = Modifier) = HxAnswerText(AnnotatedString(text), modifier)

/** 时间分隔: 居中小灰字 */
@Composable
fun HxDayStamp(text: String, modifier: Modifier = Modifier) {
    MessageText(text, 12f, messageInk().ink3, modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp), weight = FontWeight.Medium, align = TextAlign.Center)
}

/** 附件行: 面色圆角 14, 文件图标 + 名字 + 小灰大小; 可点 */
@Composable
fun HxFileRow(name: String, size: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val k = messageInk()
    val shape = RoundedCornerShape(14.dp)
    Point("ui.message.file") {
        Row(
            modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(k.surface)
                .then(if (onClick != null) Modifier.kitClickable(onClick = onClick) else Modifier)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MessageIcon(MessageGlyph.File, k.ink2, 20.dp, 1.5f)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MessageText(name, 14f, k.ink, weight = FontWeight.Medium)
                MessageText(size, 12f, k.ink3)
            }
        }
    }
}

/** 一个文字操作 (复制, 重试 ...) */
data class HxTextAction(val label: String, val onClick: () -> Unit)

/** 回答下面的一排文字操作: 13 小灰字, 间隔 18 */
@Composable
fun HxMessageActions(actions: List<HxTextAction>, modifier: Modifier = Modifier) {
    val k = messageInk()
    Row(modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        actions.forEach { a -> MessageText(a.label, 13f, k.ink3, Modifier.kitClickable(onClick = a.onClick)) }
    }
}

/** 回答末尾一行小灰注 (如 "回合落定 · 待验收") */
@Composable
fun HxFootnote(text: String, modifier: Modifier = Modifier) {
    MessageText(text, 12.5f, messageInk().ink3, modifier.padding(top = 10.dp))
}
