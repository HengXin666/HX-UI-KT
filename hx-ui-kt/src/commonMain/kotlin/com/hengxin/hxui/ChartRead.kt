// HX-UI: 无对应件。折线与柱图共用的按住读数: 手势, 竖线与单行气泡 (同 Web KitSpark 的读数)
package com.hengxin.hxui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/** 读数气泡那一条的高: 11sp 字 + 上下 3dp, 同 Web KIT_SPARK_BAND。 */
val SPARK_BAND = 20.dp
private const val CURSOR_ALPHA = 0.6f

/** 按住读数的状态: x 是手指 (或鼠标) 的横坐标, null 是没在读。 */
class ChartRead internal constructor(internal val x: MutableState<Float?>) {
    val active: Boolean get() = x.value != null

    /** 手指落在 n 个等分格的第几格 (柱图), 没在读时是 pinned。 */
    fun slot(n: Int, left: Float, width: Float, pinned: Int? = null): Int? =
        x.value?.let { (((it - left) / width) * n).toInt().coerceIn(0, n - 1) } ?: pinned?.coerceIn(0, n - 1)

    /** 手指离哪个点最近 (折线, n 个点铺满 [left, left + width]), 没在读时是 pinned。 */
    fun point(n: Int, left: Float, width: Float, pinned: Int? = null): Int? =
        x.value?.let { (((it - left) / width) * (n - 1) + 0.5f).toInt().coerceIn(0, n - 1) } ?: pinned?.coerceIn(0, n - 1)
}

/** 记住一份读数状态和它的手势; on 为假时不接手势 (行里只看走向的迷你线)。 */
@Composable
fun rememberChartRead(key: Any?, on: Boolean = true, onTap: (() -> Unit)? = null): Pair<ChartRead, Modifier> {
    val x = remember { mutableStateOf<Float?>(null) }
    val tap by rememberUpdatedState(onTap)
    val read = remember(x) { ChartRead(x) }
    val mod = if (!on) Modifier else Modifier.pointerInput(key) { chartTouch({ x.value = it }) { tap?.invoke() } }
    return read to mod
}

/**
 * 读数: 竖线贯穿图高, 点 (底色描边) 与单行气泡 (主字色底, 底色字) 在图顶 [SPARK_BAND] 那一条里居中于点, 左右不出图。
 * top 是气泡条的下沿; 没留气泡条时 (top = 0) 气泡贴着图顶画。
 */
fun DrawScope.chartTip(tm: TextMeasurer, at: Offset, text: String, dot: Color, ink: Color, halo: Color, top: Float, bottom: Float = size.height) {
    drawLine(ink.copy(alpha = CURSOR_ALPHA), Offset(at.x, top), Offset(at.x, bottom), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
    drawCircle(halo, 5.dp.toPx(), at)
    drawCircle(dot, 3.5f.dp.toPx(), at)
    val t = tm.measure(text, TextStyle(fontSize = 11.sp, color = halo, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"))
    val padX = 8.dp.toPx()
    val padY = 3.dp.toPx()
    val bw = t.size.width + padX * 2
    val bh = t.size.height + padY * 2
    val bx = (at.x - bw / 2).coerceIn(0f, (size.width - bw).coerceAtLeast(0f))
    val by = ((top - bh) / 2).coerceAtLeast(0f)
    drawRoundRect(ink, Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2))
    drawText(t, topLeft = Offset(bx + padX, by + padY))
}

/**
 * 读数手势: 鼠标悬停即读 (进入, 移动, 按住拖动都跟, 移出清掉); 手指按住到长按时长或横向先过手势阈值就开始读数并跟手, 松手清掉; 竖向先过阈值就放手给外层滚动;
 * 都没有就松手算点一下: 不吃掉这次点按, 外层卡片的点击照常进下一层, 同时回调 [onTap]。
 */
private suspend fun PointerInputScope.chartTouch(set: (Float?) -> Unit, onTap: () -> Unit) = awaitEachGesture {
    val first = awaitPointerEvent()
    val ch = first.changes.first()
    if (ch.type == PointerType.Mouse) {
        // 鼠标: 进入即读, 悬停移动和按住拖动都跟, 移出清掉; 不吃事件, 卡片的点击照常
        var ev = first
        while (true) {
            val m = ev.changes.firstOrNull() ?: break
            if (m.type != PointerType.Mouse) break
            if (ev.type == PointerEventType.Exit) { set(null); break }
            set(m.position.x)
            ev = awaitPointerEvent()
        }
        return@awaitEachGesture
    }
    if (first.type != PointerEventType.Press) return@awaitEachGesture
    val slop = viewConfiguration.touchSlop
    var total = Offset.Zero
    var last = ch.position
    val mode = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        var m = TOUCH_WAIT
        while (m == TOUCH_WAIT) {
            val c = awaitPointerEvent().changes.firstOrNull { it.id == ch.id }
            m = when {
                c == null || c.isConsumed -> TOUCH_YIELD
                !c.pressed -> TOUCH_TAP
                else -> {
                    total += c.positionChange()
                    last = c.position
                    when {
                        abs(total.x) > slop && abs(total.x) >= abs(total.y) -> { c.consume(); TOUCH_READ }
                        abs(total.y) > slop -> TOUCH_YIELD
                        else -> TOUCH_WAIT
                    }
                }
            }
        }
        m
    } ?: TOUCH_READ
    when (mode) {
        TOUCH_TAP -> onTap()
        TOUCH_READ -> {
            set(last.x)
            while (true) {
                val c = awaitPointerEvent().changes.firstOrNull { it.id == ch.id } ?: break
                c.consume()
                if (!c.pressed) break
                set(c.position.x)
            }
            set(null)
        }
        else -> set(null)
    }
}

private const val TOUCH_WAIT = 0
private const val TOUCH_TAP = 1
private const val TOUCH_READ = 2
private const val TOUCH_YIELD = 3
