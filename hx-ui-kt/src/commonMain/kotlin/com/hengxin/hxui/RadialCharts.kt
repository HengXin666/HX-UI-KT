package com.hengxin.hxui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// 放射柱 (#140): 一圈光线看一天 24 小时或两周每天; 静: 光线是灰阶深浅, 只有高亮那根 ("现在") 用主字色

private const val INNER = 0.42f
private const val RAY_MIN = 0.55f
private const val FULL_DEG = 360f
private const val TOP_DEG = -90f

/**
 * 放射柱: values 一项一根光线, 从 12 点顺时针排开, 长度按平方根 (小数也看得见);
 * 越长越实 (历史线灰与空轨混合); highlight 那根用主字色并在末端一个点。点一下回调 onPick(序号)。
 */
@Composable
fun RadialBars(
    values: List<Float>,
    modifier: Modifier = Modifier,
    highlight: Int = values.lastIndex,
    onPick: ((Int) -> Unit)? = null,
    center: @Composable BoxScope.() -> Unit = {},
) {
    if (values.isEmpty()) return
    val st = stillInk()
    val track = st.track
    val base = st.mark()
    val hi = st.nowOf(Color.Unspecified)
    val n = values.size
    val tap = if (onPick == null) Modifier else Modifier.pointerInput(n) {
        detectTapGestures { o ->
            val dx = o.x - size.width / 2f
            val dy = o.y - size.height / 2f
            var deg = (atan2(dy, dx) * 180 / PI).toFloat() - TOP_DEG
            if (deg < 0) deg += FULL_DEG
            onPick(((deg + FULL_DEG / n / 2) / (FULL_DEG / n)).toInt() % n)
        }
    }
    Box(modifier.then(tap), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val inner = r * INNER
            val span = r - inner - 6.dp.toPx()
            val mx = values.max().takeIf { it > 0f } ?: 1f
            val step = FULL_DEG / n
            val w = (2 * PI * inner / n * 0.55f).toFloat().coerceIn(2.dp.toPx(), 10.dp.toPx())
            val o = Offset(size.width / 2, size.height / 2)
            // 内圈细轨 + 外圈刻度点, 空的时候也像个表盘
            drawCircle(track, inner - w, o, style = Stroke(1.dp.toPx()))
            values.forEachIndexed { i, v ->
                val len = if (v <= 0f) 0f else (sqrt(v / mx) * span).coerceAtLeast(w)
                val a = ((TOP_DEG + i * step) * PI / 180).toFloat()
                val dir = Offset(cos(a), sin(a))
                val s = o + dir * inner
                val e = o + dir * (inner + len)
                drawCircle(track, w / 3, o + dir * (inner + span), alpha = 0.8f)
                if (len <= 0f) return@forEachIndexed
                val k = (v / mx).coerceIn(0f, 1f)
                val tone = if (i == highlight) hi else lerpColor(track, base, RAY_MIN + (1 - RAY_MIN) * k)
                if (i == highlight) glowLine(st, tone, s, e, w)
                drawLine(tone, s, e, w, StrokeCap.Round)
                if (i == highlight) drawCircle(hi, w * 0.75f, e)
            }
        }
        center()
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t,
    a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t,
    a.alpha + (b.alpha - a.alpha) * t,
)
