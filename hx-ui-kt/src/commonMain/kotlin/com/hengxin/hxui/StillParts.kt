// HX-UI: 无对应件。静的数据版式件: 滚动数字, 大数字块, 发丝分段, 额度行, 用量行, 告警行, 时间轴泳道 (新稿 v4 的 big / pair / quad / q / kv3 / al / tl)
package com.hengxin.hxui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** 静的字号 (新稿 CSS px = sp): 标签 12.5, 小读数 15, 中读数 24, 大读数 32, 主读数 44。 */
object StillType {
    const val LABEL = 12.5f
    const val AXIS = 11f
    const val TITLE = 15f
    const val ROW = 14.5f
}

private val LABEL_LEAD = 5.5.dp
/** 告警行两行字的行高倍数 (新稿 al 1.2)。 */
private const val ROW_LEAD = 1.2f
private val LABEL_GAP = 13.dp
private val CAPTION_LEAD = 11.dp
private val CAPTION_TAIL = 3.5.dp

/** 大数字的档: 字号, 单位字号, 单位用次字还是三级字, 字距。 */
enum class StatSize(val sp: Float, val unitSp: Float, val unitInk2: Boolean, val tracking: Float) {
    Hero(44f, 18f, true, -0.03f),
    Large(32f, 12.5f, false, -0.02f),
    Medium(24f, 13f, false, -0.02f),
    Small(15f, 12.5f, false, 0f),
}

/** 静的单行字: 行高等于字号乘 [lead] (默认 1, 即 CSS line-height:1), 等宽数字; maxLines > 1 时行高 1.4 倍。版式件都用它, 拼整屏时页头等也可直接用。 */
@Composable
fun StillText(text: String, color: Color, sp: Float, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f, maxLines: Int = 1, lead: Float = 1f) {
    val fonts = LocalFonts.current
    // 单行时版式高度钉死为一个字号: 中英混排时回退字体 (中文) 会把行撑高 (桌面 Skia 不对回退字体套行高), 撑高的部分上下均分, 字形仍居中
    val box = if (maxLines == 1) Modifier.layout { m, c ->
        val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
        val h = (sp * lead).sp.roundToPx().coerceIn(c.minHeight, c.maxHeight)
        layout(p.width, h) { p.place(0, (h - p.height) / 2) }
    } else Modifier
    BasicText(
        text, modifier.then(box), maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        // 单行字的行高等于字号 (新稿 CSS line-height:1), 字形在行内居中; 多行 1.4 倍; 这样版式间距与展板逐 dp 对得上
        style = TextStyle(
            color = color, fontSize = sp.sp, fontWeight = weight, fontFamily = fonts.of(sp.toInt()), letterSpacing = tracking.em, fontFeatureSettings = "tnum",
            lineHeight = (sp * if (maxLines > 1) 1.4f else lead).sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        ),
    )
}

/**
 * 滚动数字: 每一位单独换, 变了的那一位从下往上滚进来 ([HxMotion.FADE_IN_MS], 减弱动效时直接换); 位数按右对齐, 小数点与千分位不动。
 * 首帧直接是目标值, 不从 0 滚。
 */
@Composable
fun RollingNumber(text: String, color: Color, sp: Float, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.Medium, tracking: Float = 0f) {
    val still = LocalReduceMotion.current
    Row(modifier) {
        text.reversed().mapIndexed { i, ch -> i to ch }.reversed().forEach { (pos, ch) ->
            androidx.compose.runtime.key(pos) {
                AnimatedContent(
                    ch,
                    transitionSpec = {
                        if (still || !(initialState.isDigit() && targetState.isDigit())) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        else {
                            val up = targetState > initialState
                            (slideInVertically(tween(HxMotion.FADE_IN_MS, easing = HxMotion.easeOut)) { h -> if (up) h else -h } + fadeIn(HxMotion.fadeIn())) togetherWith
                                (slideOutVertically(tween(HxMotion.FADE_IN_MS, easing = HxMotion.easeOut)) { h -> if (up) -h else h } + fadeOut(HxMotion.fadeOutFast()))
                        }
                    },
                    label = "digit",
                ) { c -> StillText(c.toString(), color, sp, weight = weight, tracking = tracking) }
            }
        }
    }
}

/**
 * 大数字块: 小灰标签, 大数字 (+ 单位), 一句人话 (caption); trailing 放在右侧底对齐 (迷你走势), below 接在数字下 (占用条)。
 * inline 为真时 caption 跟在数字后面同一行 (新稿 CF 页 "12.1k 次, 比昨天同时段多 12%")。tone 只在过线时给数字上语义色。
 */
@Composable
fun StillStat(
    value: String,
    modifier: Modifier = Modifier,
    label: String = "",
    unit: String = "",
    caption: String = "",
    size: StatSize = StatSize.Hero,
    tone: DataTone = DataTone.Neutral,
    inline: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = Aioa.colors
    val num = tone.color()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            // 标签行与说明行按新稿实际排出来的高度 (约 21dp, 字底在 16dp 处) 留白: 标签上 5.5, 下 13; 说明上 11, 下 3.5
            if (label.isNotEmpty()) StillText(
                label, c.textTertiary, StillType.LABEL,
                if (size == StatSize.Small) Modifier.padding(bottom = 8.dp) else Modifier.padding(top = LABEL_LEAD, bottom = LABEL_GAP),
            )
            Row(verticalAlignment = Alignment.Bottom) {
                RollingNumber(value, num, size.sp, tracking = size.tracking)
                val u = if (inline) caption else unit
                if (u.isNotEmpty()) StillText(
                    u, if (size.unitInk2 && !inline) c.textSecondary else c.textTertiary, if (inline) StillType.LABEL else size.unitSp,
                    Modifier.padding(start = if (inline) 8.dp else 2.dp, bottom = (size.sp * 0.12f).dp),
                )
            }
            if (caption.isNotEmpty() && !inline) StillText(caption, c.textTertiary, StillType.LABEL, Modifier.padding(top = CAPTION_LEAD, bottom = CAPTION_TAIL), maxLines = 2)
            if (below != null) Column(Modifier.padding(top = 12.dp)) { below() }
        }
        if (trailing != null) trailing()
    }
}

/** 一排小读数 (新稿 quad): 等分, 都靠左, 灰标签在上, 15sp 读数在下。 */
@Composable
fun StatRow(items: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    Row(modifier.fillMaxWidth()) {
        items.forEach { (k, v) ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StillText(k, c.textTertiary, StillType.LABEL)
                StillText(v, c.text, StillType.TITLE, weight = FontWeight.Medium)
            }
        }
    }
}

/** 发丝线: 1dp, 皮肤的 hairline (静皮是主字色 7%)。 */
@Composable
fun HairLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(stillInk().hair))
}

/** 区块头: 标题 (15sp 粗) + 右侧灰说明, 基线对齐。 */
@Composable
fun SectionHead(title: String, modifier: Modifier = Modifier, meta: String = "", sizeSp: Float = StillType.TITLE, weight: FontWeight = FontWeight.SemiBold) {
    val c = Aioa.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        StillText(title, c.text, sizeSp, Modifier.weight(1f), weight = weight)
        if (meta.isNotEmpty()) StillText(meta, c.textTertiary, StillType.LABEL)
    }
}

/**
 * 发丝分段: 页面上一段内容 (不套卡片), 上下各留 [pad], divider 为真时底部一条发丝线隔开下一段; 有 title 时先画区块头。
 * 层级靠留白与发丝线, 不叠卡中卡。
 */
@Composable
fun StillSection(
    modifier: Modifier = Modifier,
    title: String = "",
    meta: String = "",
    divider: Boolean = true,
    pad: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = pad)) {
            if (title.isNotEmpty()) SectionHead(title, Modifier.padding(bottom = 12.dp), meta)
            content()
        }
        if (divider) HairLine()
    }
}

/** 底板块 (新稿 blk): 弹层 (面) 上的一块页底色圆角 20 区域, 内边距 16; 弹层里分组用, 页面上用 [StillSection]。 */
@Composable
fun StillBlock(title: String, modifier: Modifier = Modifier, meta: String = "", content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Aioa.colors.background).padding(16.dp)) {
        SectionHead(title, Modifier.padding(bottom = 12.dp), meta)
        content()
    }
}

/** 额度行 (新稿 CF 页 q): 名称 + 右侧占比 (过线着色), 6dp 占用条, 一句人话 (已用 / 总量, 按现在的速度到重置用到多少)。 */
@Composable
fun QuotaRow(title: String, fraction: Float, modifier: Modifier = Modifier, caption: String = "", value: String = "${(fraction * 100).toInt()}%") {
    val c = Aioa.colors
    val tone = stillToneOf(fraction)
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
            StillText(title, c.text, StillType.TITLE, Modifier.weight(1f), weight = FontWeight.Medium)
            RollingNumber(value, tone.color(), 20f)
        }
        Meter(fraction, Modifier.fillMaxWidth(), strong = true)
        if (caption.isNotEmpty()) StillText(caption, c.textTertiary, StillType.LABEL, Modifier.padding(top = 10.dp), maxLines = 2)
    }
}

/** 用量行的一项: 名称, 占比 (0..1), 右侧读数 (默认写百分比)。 */
data class MeterItem(val label: String, val fraction: Float, val value: String = "${(fraction * 100).toInt()}%")

/** 用量行 (新稿设备 kv3): 每项一行, 名称 36dp | 4dp 占用条 | 右对齐读数 40dp; 过线的条与读数着色。 */
@Composable
fun MeterRows(items: List<MeterItem>, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        items.forEach { m ->
            val tone = stillToneOf(m.fraction)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StillText(m.label, c.textTertiary, StillType.LABEL, Modifier.width(36.dp))
                Meter(m.fraction, Modifier.weight(1f))
                Box(Modifier.width(40.dp), contentAlignment = Alignment.CenterEnd) {
                    StillText(m.value, if (tone == DataTone.Neutral) c.text else tone.color(), StillType.LABEL)
                }
            }
        }
    }
}

/** 一组行, 行间一条发丝线 (首行上与末行下不画)。 */
@Composable
fun <T> HairList(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    Column(modifier.fillMaxWidth()) {
        items.forEachIndexed { i, it ->
            if (i > 0) HairLine()
            row(it)
        }
    }
}

/** 告警行 (新稿 al): 8dp 语义色点 (严重朱 / 警告黄) + 标题 + 灰次行 (来源 · 多久前 · 说明) + 行尾 ›; 点了进下一层。 */
@Composable
fun AlertRow(title: String, sub: String, tone: DataTone, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = Aioa.colors
    val st = stillInk()
    Row(modifier.fillMaxWidth().pressable(onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (tone == DataTone.Critical) st.crit else if (tone == DataTone.Warn) st.warn else st.line))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StillText(title, c.text, StillType.ROW, weight = FontWeight.Medium, lead = ROW_LEAD)
            StillText(sub, c.textTertiary, 12f, lead = ROW_LEAD)
        }
        if (onClick != null) Icon("chevron-right", c.textTertiary, 16.dp)
    }
}

/** 时间轴的一条泳道: 名称与段 (from / to 是 0..1 的横向比例)。 */
data class Lane(val name: String, val segments: List<ClosedFloatingPointRange<Float>>)

private val LANE_LABEL_W = 112.dp
private val LANE_ROW_H = 26.dp
private val LANE_SEG_TOP = 7.dp
private val LANE_FOOT = 16.dp
private val NOW_OVERHANG = 14.dp
private const val NOW_SP = 10.5f

/**
 * 时间轴泳道 (新稿任务看板 "Agent 今天"): 左列名称, 每条泳道顶上一条发丝线, 段是 12dp 高的圆角块 (平时中性灰, 荧光时每条泳道一个分类色并带光晕);
 * 顶部横轴写 axis (均匀铺开); now 是现在的横向比例, 画 1dp 朱色竖线并在底下写 nowLabel。
 */
@Composable
fun LaneChart(lanes: List<Lane>, modifier: Modifier = Modifier, axis: List<String> = emptyList(), now: Float? = null, nowLabel: String = "") {
    val c = Aioa.colors
    val st = stillInk()
    Column(modifier.fillMaxWidth()) {
        if (axis.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = LANE_LABEL_W, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            axis.forEach { StillText(it, c.textTertiary, StillType.AXIS) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val track = maxWidth - LANE_LABEL_W
            Column {
                lanes.forEachIndexed { li, lane ->
                    Row(Modifier.fillMaxWidth().height(LANE_ROW_H), verticalAlignment = Alignment.CenterVertically) {
                        StillText(lane.name, c.textSecondary, StillType.LABEL, Modifier.width(LANE_LABEL_W).padding(end = 10.dp))
                        Canvas(Modifier.weight(1f).height(LANE_ROW_H)) {
                            drawLine(st.hair, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx())
                            val top = LANE_SEG_TOP.toPx()
                            lane.segments.forEach { s ->
                                val x = s.start.coerceIn(0f, 1f) * size.width
                                val w = ((s.endInclusive - s.start).coerceIn(0f, 1f) * size.width).coerceAtLeast(3.dp.toPx())
                                val seg = Size(w, Still.LANE.toPx())
                                trendGlow(st, Offset(x, top), seg, st.laneOf(li), CornerRadius(3.dp.toPx()))
                                drawRoundRect(st.laneOf(li), Offset(x, top), seg, CornerRadius(3.dp.toPx()))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(LANE_FOOT))
            }
            if (now != null) {
                // 现在线从第一条泳道顶画到泳道底下再出 14dp (新稿 nowl: top 19 / bottom -14), 时间写在线尾右侧, 字底比线尾低 4dp
                val x = LANE_LABEL_W + track * now.coerceIn(0f, 1f)
                val lineH = LANE_ROW_H * lanes.size + LANE_FOOT + NOW_OVERHANG
                // 线与时间都伸出泳道底, 不占版面高度 (同新稿绝对定位)
                Box(Modifier.noHeight()) {
                    Box(Modifier.offset(x = x).width(1.dp).height(lineH).background(st.crit))
                    if (nowLabel.isNotEmpty()) StillText(nowLabel, st.crit, NOW_SP, Modifier.offset(x = x + 5.dp, y = lineH + 4.dp - NOW_SP.dp), weight = FontWeight.Medium)
                }
            }
        }
    }
}

/** 一行两到四列等分 (新稿 pair / quad), 列间距 gap。 */
@Composable
fun StillColumns(modifier: Modifier = Modifier, gap: Dp = 24.dp, content: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), content = content)
}

/** 照常量宽画出, 但向外报 0 高: 给伸出版面的装饰 (现在线) 用。 */
private fun Modifier.noHeight(): Modifier = layout { m, c ->
    val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
    layout(p.width, 0) { p.place(0, 0) }
}
