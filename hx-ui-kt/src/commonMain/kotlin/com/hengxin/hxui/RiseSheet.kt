// HX-UI: 无对应件; 从触发它的行或岛容器变换长出来的弹层与详情页 (同 M3 container transform), 遮罩淡入; 弹层头与小分段
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch

/** 弹层与详情页从哪长出来: 触发它的行或岛挂 [riseFrom], 打开时从这块的位置与圆角变换到终态 */
@Stable
class HxRiseAnchor {
    var rect by mutableStateOf<Rect?>(null)
        internal set
}

@Composable
fun rememberRiseAnchor(): HxRiseAnchor = remember { HxRiseAnchor() }

fun Modifier.riseFrom(anchor: HxRiseAnchor): Modifier = onGloballyPositioned { anchor.rect = it.boundsInRoot() }

/** 弹层的尺寸 (新稿): 离屏边 8, 顶角 36, 底角 46, 内边 20 / 上 10 / 下 34, 抓手 36x4 下留 18; 高弹层的顶边在状态栏下 68 (线程) / 44 (需要你) */
object SheetMetrics {
    val INSET = 8.dp
    val TOP_RADIUS = 36.dp
    val BOTTOM_RADIUS = 46.dp
    val PAD = 20.dp
    val GRAB_W = 36.dp
    val GRAB_H = 4.dp
    /** 协作线程弹层顶边在状态栏下这么远 (新稿 120 - 状态栏 52) */
    val THREAD_TOP = 68.dp
    /** 需要你弹层顶边在状态栏下这么远 (新稿 96 - 52) */
    val NEED_TOP = 44.dp
}

private const val DISMISS_FRACTION = 0.25f
private const val DISMISS_VELOCITY = 1200f
// 内容在容器长到这一段时淡入 (fade through), 容器先长, 字后到
private const val CONTENT_FROM = 0.2f
private const val CONTENT_SPAN = 0.5f

/** 打开与关闭的进度 (page 弹簧) 和遮罩 (淡入淡出); 减弱动画时进度直接到位, 只剩遮罩与内容的淡入; 收起的两段都放完后调 onGone */
@Composable
private fun riseState(open: Boolean, onGone: () -> Unit = {}): Pair<Animatable<Float, *>, Animatable<Float, *>> {
    val still = LocalReduceMotion.current
    val p = remember { Animatable(0f) }
    val veil = remember { Animatable(0f) }
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(open) {
        val fade = launch { veil.animateTo(if (open) 1f else 0f, if (open) HxMotion.fadeIn() else HxMotion.fadeOut()) }
        if (still) p.snapTo(if (open) 1f else 0f) else p.animateTo(if (open) 1f else 0f, HxMotion.page(0.001f))
        fade.join()
        if (!open) gone()
    }
    return p to veil
}

/** 容器变换: 本层先摆在锚点那块 (位置, 宽高, 圆角), 随 k 长到自己的终态; 没锚点时从下面整块升起; 减弱时只淡入 */
private fun Modifier.rise(k: () -> Float, anchor: HxRiseAnchor?, self: () -> Rect?, fromRadius: Dp, top: Dp, bottom: Dp, still: Boolean): Modifier = graphicsLayer {
    val t = k()
    if (still) { alpha = t; return@graphicsLayer }
    val a = anchor?.rect
    val s = self()
    if (a == null || s == null) {
        translationY = (1f - t) * size.height
        return@graphicsLayer
    }
    val fromLeft = a.left - s.left
    val fromTop = a.top - s.top
    translationY = lerp(fromTop, 0f, t)
    val box = Rect(lerp(fromLeft, 0f, t), 0f, lerp(fromLeft + a.width, size.width, t), lerp(a.height, size.height, t))
    val rt = lerp(fromRadius.toPx(), top.toPx(), t)
    val rb = lerp(fromRadius.toPx(), bottom.toPx(), t)
    shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
            Outline.Rounded(RoundRect(box, CornerRadius(rt), CornerRadius(rt), CornerRadius(rb), CornerRadius(rb)))
    }
    clip = true
}

private fun contentAlpha(t: Float): Float = ((t - CONTENT_FROM) / CONTENT_SPAN).coerceIn(0f, 1f)

/**
 * 底部弹层: 页面根上的一层 (放在铺满屏的 Box 里最后画); 实底面色, 顶角 36, 抓手; 给 anchor 时从那一行或岛长出来, 否则从下升起;
 * 遮罩淡入, 点遮罩或下拉关闭 (onDismiss 里把 open 置假, 收起动画自己播完); top 给出时弹层顶边离本层顶边这么远, 否则按内容高。
 * 要单独一个窗口层 (遮罩盖住状态栏, 返回键关) 时用 KitOverlay(kind = KitOverlayKind.Rise), 画的是同一层
 */
@Composable
fun HxRiseSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: HxRiseAnchor? = null,
    top: Dp? = null,
    fromRadius: Dp = HANDOFF_RADIUS,
    content: @Composable ColumnScope.() -> Unit,
) = RiseSheetLayer(open, onDismiss, {}, modifier, anchor, top, fromRadius, handle = true, dismissible = true, content = content)

/**
 * [HxRiseSheet] 与 KitOverlay Rise 共用的一层。onGone 在收起动画放完后调; handle 画抓手;
 * dismissible 为假时点遮罩与下拉都不关 (xOnly), 只能由内容里的按钮关
 */
@Composable
internal fun RiseSheetLayer(
    open: Boolean,
    onDismiss: () -> Unit,
    onGone: () -> Unit,
    modifier: Modifier,
    anchor: HxRiseAnchor?,
    top: Dp?,
    fromRadius: Dp,
    handle: Boolean,
    dismissible: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val k = messageInk()
    val still = LocalReduceMotion.current
    val (p, veil) = riseState(open, onGone)
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    var self by remember { mutableStateOf<Rect?>(null) }
    var height by remember { mutableStateOf(1f) }
    LaunchedEffect(open) { if (open) drag.snapTo(0f) }
    if (!open && p.value == 0f && veil.value == 0f) return
    val dragState = rememberDraggableState { d -> scope.launch { drag.snapTo((drag.value + d).coerceAtLeast(0f)) } }
    val shape = RoundedCornerShape(SheetMetrics.TOP_RADIUS, SheetMetrics.TOP_RADIUS, SheetMetrics.BOTTOM_RADIUS, SheetMetrics.BOTTOM_RADIUS)
    Point("ui.message.sheet") {
        Box(Modifier.fillMaxSize()) {
            Scrim(k.scrim, { veil.value }, if (dismissible) onDismiss else ({}))
            val place = if (top != null) Modifier.fillMaxSize().padding(start = SheetMetrics.INSET, end = SheetMetrics.INSET, bottom = SheetMetrics.INSET, top = top)
            else Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(SheetMetrics.INSET)
            val pull = if (dismissible) Modifier.draggable(dragState, Orientation.Vertical, onDragStopped = { v ->
                if (drag.value > height * DISMISS_FRACTION || v > DISMISS_VELOCITY) onDismiss() else drag.animateTo(0f, HxMotion.page(), v)
            }) else Modifier
            Column(
                modifier.then(place)
                    .onGloballyPositioned { self = it.boundsInRoot(); height = it.size.height.toFloat() }
                    .graphicsLayer { translationY = drag.value }
                    .rise({ p.value }, anchor, { self }, fromRadius, SheetMetrics.TOP_RADIUS, SheetMetrics.BOTTOM_RADIUS, still)
                    .background(k.surface, shape)
                    .then(pull)
                    .padding(start = SheetMetrics.PAD, end = SheetMetrics.PAD, top = 10.dp, bottom = 34.dp),
            ) {
                Column(Modifier.graphicsLayer { alpha = if (still) 1f else contentAlpha(p.value) }) {
                    if (handle) Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp).size(SheetMetrics.GRAB_W, SheetMetrics.GRAB_H).clip(RoundedCornerShape(2.dp)).background(k.fill))
                    content()
                }
            }
        }
    }
}

/**
 * 详情页: 页面根上的一层, 铺满, 页底色; 给 anchor 时从那一条 (如置顶上下文条) 容器变换长成整页, 否则从下升起; 减弱时淡入
 * 内容自己画页头与返回 (返回里把 open 置假)
 */
@Composable
fun HxRisePage(open: Boolean, modifier: Modifier = Modifier, anchor: HxRiseAnchor? = null, fromRadius: Dp = 12.dp, content: @Composable BoxScope.() -> Unit) {
    val k = messageInk()
    val still = LocalReduceMotion.current
    val (p, veil) = riseState(open)
    var self by remember { mutableStateOf<Rect?>(null) }
    if (!open && p.value == 0f && veil.value == 0f) return
    Point("ui.message.page") {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = veil.value }.background(k.scrim))
            Box(
                modifier.fillMaxSize().onGloballyPositioned { self = it.boundsInRoot() }
                    .rise({ p.value }, anchor, { self }, fromRadius, 0.dp, 0.dp, still)
                    .background(k.bg),
            ) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (still) 1f else contentAlpha(p.value) }, content = content)
            }
        }
    }
}

@Composable
private fun Scrim(color: Color, alpha: () -> Float, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha() }.background(color)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
    )
}

/** 弹层头: 标题 22; 有 sub 时标题下一行灰字, 否则右侧放 trailing (计数, 分段) */
@Composable
fun HxSheetHeader(title: String, modifier: Modifier = Modifier, sub: String? = null, trailing: (@Composable () -> Unit)? = null) {
    val k = messageInk()
    Row(modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            MessageText(title, 22f, k.ink, weight = FontWeight.SemiBold)
            sub?.let { MessageText(it, 12.5f, k.ink3) }
        }
        trailing?.invoke()
    }
}

/** 弹层头右侧的灰字计数 */
@Composable
fun HxSheetCount(text: String) = MessageText(text, 14f, messageInk().ink3)

/** 小分段 (弹层头右侧): 页底色槽, 选中项填充色底主字色; 换选中时底色淡变 */
@Composable
fun HxMiniTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val k = messageInk()
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(k.bg).padding(3.dp)) {
        items.forEachIndexed { i, s ->
            val on = i == selected
            val face by animateColorAsState(if (on) k.fill else k.fill.copy(alpha = 0f), hxSpec(HxMotion.color()), label = "tab")
            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(face).kitClickable(scale = 1f) { onSelect(i) }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                MessageText(s, 13f, if (on) k.ink else k.ink2, weight = FontWeight.Medium)
            }
        }
    }
}
