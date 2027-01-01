// HX-UI: 无对应件; 会话里的一行件: 页头, 置顶上下文条, 交接行, 结果 / 证据列表
package com.hengxin.hxui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
internal fun MessageIconButton(glyph: MessageGlyph, stroke: Float, onClick: (() -> Unit)?) {
    val k = messageInk()
    Box(
        Modifier.size(44.dp).clip(CircleShape).then(if (onClick != null) Modifier.kitClickable(scale = HxMotion.ICON_SCALE, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { MessageIcon(glyph, k.ink, 22.dp, stroke) }
}

/** 会话页头: 返回, 居中的标题 16 与一行灰字副标题, 右侧 ⋯; sub 为空串时留出副标题的间距 */
@Composable
fun HxConversationHeader(title: String, modifier: Modifier = Modifier, sub: String? = null, onBack: (() -> Unit)? = null, onMore: (() -> Unit)? = null) {
    val k = messageInk()
    Point("ui.message.header") {
        Row(modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            MessageIconButton(MessageGlyph.Back, 1.7f, onBack)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MessageText(title, 16f, k.ink, weight = FontWeight.SemiBold)
                if (sub != null) {
                    if (sub.isEmpty()) Spacer(Modifier.height(0.dp)) else MessageText(sub, 12f, k.ink3)
                }
            }
            MessageIconButton(MessageGlyph.More, 1.6f, onMore)
        }
    }
}

/** 详情页头: 返回, 靠左的标题 18 与一行灰字, 右侧 ⋯ */
@Composable
fun HxPageHeader(title: String, modifier: Modifier = Modifier, sub: String? = null, onBack: (() -> Unit)? = null, onMore: (() -> Unit)? = null) {
    val k = messageInk()
    Point("ui.message.page.header") {
        Row(modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            MessageIconButton(MessageGlyph.Back, 1.7f, onBack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MessageText(title, 18f, k.ink, weight = FontWeight.SemiBold)
                sub?.let { MessageText(it, 12.5f, k.ink3) }
            }
            MessageIconButton(MessageGlyph.More, 1.6f, onMore)
        }
    }
}

/**
 * 置顶上下文条: 会话页头下 40 高的一条, 编号, 标题, 状态, 进度, ›; 点开推入详情页 (给 anchor 时详情页从这条容器变换长出来)
 * 进度与状态都是调用方的文字, 如 "在做" "验收 1/3"
 */
@Composable
fun HxContextBar(
    code: String,
    title: String,
    status: String,
    modifier: Modifier = Modifier,
    progress: String? = null,
    anchor: HxRiseAnchor? = null,
    onClick: (() -> Unit)? = null,
) {
    val k = messageInk()
    Point("ui.message.context") {
        Row(
            modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp).fillMaxWidth().height(40.dp)
                .then(if (anchor != null) Modifier.riseFrom(anchor) else Modifier)
                .clip(RoundedCornerShape(12.dp)).background(k.surface)
                .then(if (onClick != null) Modifier.kitClickable(scale = HxMotion.CARD_SCALE, onClick = onClick) else Modifier)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MessageText(code, 13f, k.ink3)
            MessageText(title, 13f, k.ink, Modifier.weight(1f), weight = FontWeight.Medium)
            MessageText(status, 13f, k.ink)
            progress?.let { MessageText(it, 13f, k.ink3) }
            MessageIcon(MessageGlyph.Chevron, k.ink3, 14.dp, 1.7f)
        }
    }
}

/**
 * 交接行: 消息流里一行可点胶囊, 箭头 + "动作 对象 · 摘要" + 右侧状态或轮次 + ›; 点开升起成弹层 (给 anchor 时从这一行长出来)
 * action 是粗字部分 ("委派 Claude Code"), summary 是其后的灰字
 */
@Composable
fun HxHandoff(
    action: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    trailing: String? = null,
    anchor: HxRiseAnchor? = null,
    onClick: (() -> Unit)? = null,
) {
    val k = messageInk()
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = k.ink, fontWeight = FontWeight.Medium)) { append(action) }
        summary?.let { append(" · $it") }
    }
    Point("ui.message.handoff") {
        Row(
            modifier.padding(vertical = 12.dp).fillMaxWidth()
                .then(if (anchor != null) Modifier.riseFrom(anchor) else Modifier)
                .clip(RoundedCornerShape(HANDOFF_RADIUS)).background(k.surface)
                .then(if (onClick != null) Modifier.kitClickable(scale = HxMotion.CARD_SCALE, onClick = onClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MessageIcon(MessageGlyph.Arrow, k.ink3, 15.dp, 1.7f)
            Box(Modifier.weight(1f)) { MessageText(text, 13f, k.ink2, lh = 1.2f) }
            trailing?.let { MessageText(it, 13f, k.ink3, lh = 1.2f) }
            MessageIcon(MessageGlyph.Chevron, k.ink3, 14.dp, 1.7f)
        }
    }
}

/** 交接行的圆角, 也是它长成弹层时的起始圆角 */
val HANDOFF_RADIUS = 14.dp

/** 结果 / 证据的一行: 小灰类型标签, 粗标题 (可带灰色补充), 右侧状态; running 时状态前带细转圈, dim 时状态用第三档字 */
@Immutable
data class HxResult(
    val kind: String,
    val title: String,
    val status: String,
    val detail: String? = null,
    val running: Boolean = false,
    val dim: Boolean = false,
    val onClick: (() -> Unit)? = null,
)

/** 结果 / 证据列表: framed 时是圆角 14 的面 (消息流里), 否则直接铺在分节里 (详情页); 行高 40, 行间发丝线 */
@Composable
fun HxResultList(rows: List<HxResult>, modifier: Modifier = Modifier, framed: Boolean = true) {
    val k = messageInk()
    Point("ui.message.results") {
        Column(
            if (framed) modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(k.surface).padding(horizontal = 14.dp, vertical = 4.dp)
            else modifier.fillMaxWidth(),
        ) {
            rows.forEachIndexed { i, r -> ResultRow(r, divider = i > 0) }
        }
    }
}

@Composable
private fun ResultRow(r: HxResult, divider: Boolean) {
    val k = messageInk()
    Row(
        Modifier.fillMaxWidth().height(40.dp)
            .then(if (divider) Modifier.drawBehind { drawLine(k.line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) } else Modifier)
            .then(if (r.onClick != null) Modifier.kitClickable(scale = 1f, onClick = r.onClick) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MessageText(r.kind, 12f, k.ink3, Modifier.width(30.dp))
        if (r.detail == null) {
            MessageText(r.title, 13.5f, k.ink, Modifier.weight(1f), weight = FontWeight.Medium)
        } else {
            MessageText(r.title, 13.5f, k.ink, weight = FontWeight.Medium)
            MessageText(r.detail, 13.5f, k.ink3, Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (r.running) { HxSpin(); Spacer(Modifier.width(6.dp)) }
            MessageText(r.status, 12.5f, if (r.dim) k.ink3 else k.ink2)
        }
    }
}
