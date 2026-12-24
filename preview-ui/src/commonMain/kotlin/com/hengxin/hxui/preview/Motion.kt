package com.hengxin.hxui.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*
import kotlin.math.roundToInt

/** 六档弹簧, 名字与用途照 Motion.kt 的注释。 */
private enum class Spring(val label: String, val use: String, val spec: SpringSpec<Float>) {
    Press("press", "按下与松开", HxMotion.press()),
    Snappy("snappy", "开关, 芯片, 角标", HxMotion.snappy()),
    Smooth("smooth", "列表增删, 展开 (默认)", HxMotion.smooth()),
    Page("page", "页面推入, 弹层", HxMotion.page()),
    Bouncy("bouncy", "完成勾, 表情回应", HxMotion.bouncy()),
    Gentle("gentle", "大面积, 图表描线", HxMotion.gentle()),
}

@Composable
internal fun MotionPage(onBack: () -> Unit) {
    PageFrame("动效", onBack = onBack, sub = "空间用弹簧, 颜色与透明度用补间") {
        SpringRace()
        PressDemo()
        AppearDemo()
        PagesDemo()
        ColorDemo()
        PopDemo()
    }
}

/** 六档同时从左跑到右, 下面画出各自的位移曲线, 一眼看出快慢与过冲。 */
@Composable
private fun SpringRace() {
    val c = Aioa.colors
    val still = LocalReduceMotion.current
    var right by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf(Spring.Bouncy) }
    KitBlock("六档弹簧", Modifier.hxAppear(0)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("点 播放, 六个圆点同时出发。点一行看它的曲线。", c.textSecondary, 13, maxLines = 2)
            for (s in Spring.entries) {
                val x = remember { Animatable(0f) }
                LaunchedEffect(right, still) { x.animateTo(if (right) 1f else 0f, if (still) snap() else s.spec) }
                Row(
                    Modifier.fillMaxWidth().clip(SquircleShape(10.dp)).background(if (s == sel) c.surfaceAlt else c.surfaceAlt.copy(alpha = 0f)).kitClickable { sel = s }.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(s.label, c.text, 13, Modifier.width(64.dp))
                    BoxWithConstraints(Modifier.weight(1f).height(20.dp)) {
                        val travel = maxWidth - 20.dp
                        Box(Modifier.fillMaxWidth().height(2.dp).align(Alignment.CenterStart).background(c.border))
                        Box(Modifier.offset(x = travel * x.value).size(20.dp).clip(SquircleShape(10.dp)).background(if (s == sel) c.accent else c.text))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HxButton("播放", onClick = { right = !right }, icon = "play")
            }
            SpringCurve(sel)
        }
    }
}

/** 用弹簧自身的规格模拟 0 -> 1 的位移, 画 1 秒内的曲线; 虚线是终点。 */
@Composable
private fun SpringCurve(s: Spring) {
    val c = Aioa.colors
    val v = remember(s) { s.spec.vectorize(Float.VectorConverter) }
    val zero = remember { androidx.compose.animation.core.AnimationVector1D(0f) }
    val one = remember { androidx.compose.animation.core.AnimationVector1D(1f) }
    val dampingRatio = s.spec.dampingRatio
    val stiffness = s.spec.stiffness
    val settle = remember(s) { v.getDurationNanos(zero, one, zero) / 1_000_000 }
    val line = c.accent
    val grid = c.border
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val top = size.height * 0.15f
            val base = size.height - 4f
            val y1 = top
            fun yOf(p: Float) = base - (base - y1) * p
            drawLine(grid, Offset(0f, yOf(1f)), Offset(size.width, yOf(1f)), 1f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            drawLine(grid, Offset(0f, base), Offset(size.width, base), 1f)
            val path = Path()
            val n = 120
            for (i in 0..n) {
                val t = i / n.toFloat() * 1_000_000_000L
                val p = v.getValueFromNanos(t.toLong(), zero, one, zero).value
                val x = size.width * i / n
                if (i == 0) path.moveTo(x, yOf(p)) else path.lineTo(x, yOf(p))
            }
            drawPath(path, line, style = Stroke(width = 3f))
        }
        Readouts(listOf(Readout("阻尼比", "$dampingRatio"), Readout("刚度", "${stiffness.roundToInt()}"), Readout("停稳", "${settle}ms")))
        Text("${s.label}: ${s.use}。横轴 1 秒。", c.textSecondary, 13, maxLines = 2)
    }
}

@Composable
private fun PressDemo() {
    val c = Aioa.colors
    KitBlock("按下", Modifier.hxAppear(1)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("按住不放感受缩放: 按钮与行 0.97, 大卡 0.98, 图标键 0.9。", c.textSecondary, 13, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((label, k) in listOf("0.97" to HxMotion.PRESS_SCALE, "0.98" to HxMotion.CARD_SCALE, "0.9" to HxMotion.ICON_SCALE)) {
                    val src = remember { MutableInteractionSource() }
                    Box(
                        Modifier.weight(1f).height(72.dp).hxPress(src, k).clip(SquircleShape(16.dp)).background(c.surfaceAlt)
                            .clickable(interactionSource = src, indication = null) {},
                        contentAlignment = Alignment.Center,
                    ) { Text(label, c.text, 15) }
                }
            }
        }
    }
}


/** 首次出现: 淡入 + 上移, 逐项错开 30ms。点重播换 key 再播一次。 */
@Composable
private fun AppearDemo() {
    val c = Aioa.colors
    var round by remember { mutableIntStateOf(0) }
    KitBlock("出现与错峰", Modifier.hxAppear(2)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("淡入 180ms + smooth 上移 12dp, 每项晚 30ms, 只排前 6 项。", c.textSecondary, 13, maxLines = 2)
            key(round) {
                KitRowGroup {
                    for (i in 0 until 5) KitRow("第 ${i + 1} 行", sub = "晚 ${HxMotion.staggerDelay(i)}ms", modifier = Modifier.hxAppear(i))
                }
            }
            HxButton("重播", onClick = { round++ }, icon = "refresh-cw", variant = HxButtonVariant.Outline, size = HxButtonSize.Sm)
        }
    }
}

private data class Mini(override val depth: Int) : KitDepth

/** KitPages: 推入从右整页滑入, 旧页退 25%; 返回反过来。 */
@Composable
private fun PagesDemo() {
    val c = Aioa.colors
    var page by remember { mutableStateOf(Mini(0)) }
    KitBlock("页面推入与返回", Modifier.hxAppear(3)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(SquircleShape(16.dp)).background(c.background)) {
                KitPages(page, Modifier.fillMaxSize()) { p ->
                    Column(Modifier.fillMaxSize().background(if (p.depth % 2 == 0) c.surface else c.popover).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("第 ${p.depth + 1} 层", c.text, 17, weight = FontWeight.SemiBold)
                        Text(if (p.depth == 0) "点 推入 进下一层" else "点 返回 回上一层", c.textSecondary, 13)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HxButton("返回", onClick = { page = Mini((page.depth - 1).coerceAtLeast(0)) }, variant = HxButtonVariant.Outline, size = HxButtonSize.Sm, enabled = page.depth > 0)
                HxButton("推入", onClick = { page = Mini(page.depth + 1) }, size = HxButtonSize.Sm)
            }
        }
    }
}


/** 颜色: easeOut 补间 180ms, 不过冲。 */
@Composable
private fun ColorDemo() {
    val c = Aioa.colors
    var i by remember { mutableIntStateOf(0) }
    val tones = listOf(c.accent, c.success, c.warning, c.danger, c.info)
    val col by animateColorAsState(tones[i % tones.size], hxSpec(HxMotion.color()), label = "demo-color")
    KitBlock("颜色淡变", Modifier.hxAppear(4)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().height(56.dp).clip(SquircleShape(12.dp)).background(col).kitClickable { i++ }, contentAlignment = Alignment.Center) {
                Text("点我换色  ${col.hex()}", contrastOn(col), 15)
            }
        }
    }
}

/** 小件出现: 从 0.9 弹出 (不从 0), 退场缩到 0.95 淡出。 */
@Composable
private fun PopDemo() {
    val c = Aioa.colors
    var shown by remember { mutableStateOf(true) }
    var n by remember { mutableIntStateOf(3) }
    KitBlock("弹出与计数", Modifier.hxAppear(5)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(40.dp)) {
                AnimatedVisibility(shown, enter = kitPopIn(), exit = kitPopOut()) { StatusTag("新消息", c.success) }
                AnimatedVisibility(shown, enter = kitPopIn(HxMotion.BADGE_SCALE), exit = kitPopOut()) { LiuliBadge(n) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HxButton(if (shown) "收起" else "弹出", onClick = { shown = !shown }, variant = HxButtonVariant.Outline, size = HxButtonSize.Sm)
                HxButton("+1", onClick = { n++ }, size = HxButtonSize.Sm)
            }
        }
    }
}
