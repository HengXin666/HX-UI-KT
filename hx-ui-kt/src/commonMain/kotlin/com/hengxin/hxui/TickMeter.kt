// HX-UI: 无对应件。活动卡的件: 占比条 (连续细条, 灰阶分段, 只有失败段着色), 灰阶图例, 大读数, 等宽读数行; 画法按静 (Still.kt)。
package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val PCT = 100
private val PART_GAP = 2.dp
private val LEGEND_DOT = 7.dp
/** 占比条的默认高 (新稿状态码条 8dp)。 */
val SHARE_H = 8.dp

/** 刻度条的一段: fraction 是占整条的比例 (0..1), label 进图例。 */
data class TickPart(val fraction: Float, val color: Color, val label: String = "")

/** 读数: 小标签在上, 等宽数值在下。 */
data class Readout(val label: String, val value: String)

/**
 * 占比条: 一根连续细条, 圆头, 按 parts 依次接上 (同一个总量里的几个来源), 剩下的是空轨, 一眼看出还剩多少;
 * 段色经 [StillInk.series]: 警告 / 严重色 (失败, 5xx) 照画, 其余平时按灰阶由亮到暗 (静), 荧光时一段用线色, 多段按分类色, 带同色光晕; 段间留 2dp 缝。
 * 只有一段时就是用量条 (要按阈值自动上色用 [Meter])。
 */
@Composable
fun TickMeter(parts: List<TickPart>, modifier: Modifier = Modifier, height: Dp = SHARE_H) {
    val st = stillInk()
    Canvas(modifier.fillMaxWidth().height(height)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(st.track, cornerRadius = r)
        val gap = PART_GAP.toPx()
        val shown = parts.withIndex().filter { it.value.fraction > 0f }
        // 荧光: 先在空轨外画各段的同色光晕 (裁剪之外, 光能溢出条边)
        if (st.glow) {
            var x = 0f
            shown.forEach { (k, part) ->
                val w = (part.fraction.coerceIn(0f, 1f) * size.width).coerceAtLeast(size.height).coerceAtMost(size.width - x)
                if (w > 0f) trendGlow(st, Offset(x, 0f), Size(w, size.height), st.series(k, parts.size, part.color), r)
                x += w.coerceAtLeast(0f)
            }
        }
        clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, r)) }) {
            var x = 0f
            shown.forEachIndexed { n, (k, part) ->
                val w = (part.fraction.coerceIn(0f, 1f) * size.width).coerceAtLeast(size.height).coerceAtMost(size.width - x)
                if (w <= 0f) return@forEachIndexed
                drawRect(st.series(k, parts.size, part.color), Offset(x, 0f), Size(w - if (n < shown.lastIndex) gap else 0f, size.height))
                x += w
            }
        }
    }
}

/** 占比条下的图例: 小方点 (与段同色) + 灰色名称与百分比, 一行排开。 */
@Composable
fun TickLegend(parts: List<TickPart>, modifier: Modifier = Modifier, total: Int = parts.size) {
    val c = Aioa.colors
    val st = stillInk()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        parts.withIndex().filter { it.value.label.isNotEmpty() }.forEach { (k, part) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                androidx.compose.foundation.layout.Box(Modifier.size(LEGEND_DOT).clip(RoundedCornerShape(2.dp)).background(st.series(k, total, part.color)))
                StillText("${part.label} ${(part.fraction * PCT).roundToInt()}%", c.textSecondary, 12f)
            }
        }
    }
}

/** 大读数: 小灰标签, 大数字 + 单位, 可接一句人话; 活动卡的 CPU / 内存 那种。tone 是警告 / 严重时数字上语义色, 正常不着色 (静)。 */
@Composable
fun BigReadout(label: String, value: String, modifier: Modifier = Modifier, unit: String = "", note: String = "", sizeSp: Int = BIG_NUMBER_SP, tone: DataTone? = null) {
    val c = Aioa.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, c.textSecondary, 12)
        BigNumber(value, unit, sizeSp, color = (tone ?: DataTone.Neutral).color())
        if (note.isNotEmpty()) Text(note, c.textSecondary, 12)
    }
}

/** 读数行: 均分一行, 第一列靠左, 最后一列靠右, 数值等宽。 */
@Composable
fun Readouts(items: List<Readout>, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    Row(modifier.fillMaxWidth()) {
        items.forEachIndexed { i, r ->
            val end = i == items.lastIndex && items.size > 1
            Column(Modifier.weight(1f), horizontalAlignment = if (end) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(r.label, c.textSecondary, 12)
                Text(r.value, c.text, 15)
            }
        }
    }
}
