// HX-UI: 无对应件 (同 shadcn Trace); 步骤行: 过程默认收成一行灰字, 展开是一条细竖线时间线; 正在做的那一步转圈 + 文字微光
package com.hengxin.hxui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 一步的状态: 做完 (勾), 正在做 (细转圈), 失败 (失败色叉) */
enum class HxStepState { Done, Running, Failed }

/** 一步: 名称, 一行灰色摘要, 右侧用时 */
@Immutable
data class HxStep(val title: String, val detail: String? = null, val time: String? = null, val state: HxStepState = HxStepState.Done)

/** 正在做的那一步: 文字 (微光), 右侧进度 ("第 4 步，共 5 步") */
@Immutable
data class HxLive(val text: String, val progress: String? = null)

// 竖线在时间线左边, 标记圆心落在线右 2.5 处, 文字从线右 17 起 (新稿 border-left 1 + padding 2 + 14)
private val LINE_W = 1.dp
private val TEXT_INSET = 17.dp
private val MARK = 15.dp
private val MARK_X = (-5).dp
private const val ROTATE_OPEN = -90f
// 新稿里这一行是行内元素, 行盒按正文的 16 / 1.3 撑高到 20.8
private const val STRUT_LH = 1.6f

/**
 * 步骤行; 收起时一行 "N 步，用时 X 秒 ›" (summary 由调用方给), 点开展开细线时间线; live 不为空时这一行换成正在做的那一步,
 * 正在做与做完之间交叉淡入, 展开与收起是高度 + 淡入的连续过渡
 */
@Composable
fun HxTrace(
    summary: String,
    steps: List<HxStep>,
    modifier: Modifier = Modifier,
    live: HxLive? = null,
    initiallyExpanded: Boolean = false,
) {
    var open by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val toggle = { if (steps.isNotEmpty()) open = !open }
    Point("ui.message.trace") {
        Column(modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            AnimatedContent(live, transitionSpec = { kitSwap() }, contentKey = { it == null }, label = "trace-head") { l ->
                if (l != null) HxLiveStep(l, Modifier.kitClickable(scale = 1f, onClick = toggle), bottom = 0.dp) else TraceHead(summary, open, toggle)
            }
            AnimatedVisibility(open, enter = kitRevealIn(), exit = kitRevealOut()) { Timeline(steps) }
        }
    }
}

@Composable
private fun TraceHead(summary: String, open: Boolean, onClick: () -> Unit) {
    val k = messageInk()
    val turn by animateFloatAsState(if (open) ROTATE_OPEN else 0f, hxSpec(HxMotion.snappy()), label = "chev")
    Row(Modifier.kitClickable(scale = 1f, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        MessageText(summary, 13f, k.ink3, lh = STRUT_LH)
        Spacer(Modifier.width(4.dp))
        MessageIcon(MessageGlyph.Chevron, k.ink3, 14.dp, 1.7f, Modifier.rotate(turn))
    }
}

@Composable
private fun Timeline(steps: List<HxStep>) {
    val k = messageInk()
    Column(
        // 时间线自己的下边距 4 与整行的 12 折叠 (同 CSS 外边距折叠), 只留 12
        Modifier.padding(top = 12.dp).fillMaxWidth()
            .drawBehind { drawRect(k.line, Offset.Zero, Size(LINE_W.toPx(), size.height)) },
    ) {
        steps.forEach { StepRow(it) }
    }
}

@Composable
private fun StepRow(s: HxStep) {
    val k = messageInk()
    Box(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = TEXT_INSET, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                MessageText(s.title, 13.5f, if (s.state == HxStepState.Failed) k.fail else k.ink, weight = FontWeight.Medium, lh = 1.2f)
                s.detail?.let { MessageText(it, 12.5f, k.ink3, lh = 1.2f) }
            }
            s.time?.let { MessageText(it, 12f, k.ink3, lh = 1.3f) }
        }
        Box(Modifier.offset(x = MARK_X).size(MARK).clip(CircleShape).background(k.bg), contentAlignment = Alignment.Center) {
            when (s.state) {
                HxStepState.Done -> MessageIcon(MessageGlyph.Check, k.ink2, 13.dp, 2.2f)
                HxStepState.Running -> HxSpin(10.dp, 1.4.dp)
                HxStepState.Failed -> MessageIcon(MessageGlyph.Cross, k.fail, 12.dp, 2.2f)
            }
        }
    }
}

/** 正在做的那一步: 标记色细转圈 + 微光文字 + 右侧 "第 n 步，共 m 步" */
@Composable
fun HxLiveStep(live: HxLive, modifier: Modifier = Modifier, bottom: androidx.compose.ui.unit.Dp = 12.dp) {
    val k = messageInk()
    Point("ui.message.live") {
        Row(modifier.fillMaxWidth().padding(bottom = bottom), verticalAlignment = Alignment.CenterVertically) {
            HxSpin()
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { MessageText(androidx.compose.ui.text.AnnotatedString(live.text), 13f, k.ink2, brush = shimmerBrush(k.ink2, k.ink)) }
            live.progress?.let {
                Spacer(Modifier.width(8.dp))
                MessageText(it, 13f, k.ink3)
            }
        }
    }
}
