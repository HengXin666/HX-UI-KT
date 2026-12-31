// HX-UI: 无对应件; 浮在内容上的那一层: 输入胶囊与底部三岛; 玻璃只给这一层 (模糊 24, 发丝边, 柔投影), 内容是实底
package com.hengxin.hxui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

private const val GLASS_BLUR_PX = 24f
private const val GLASS_SATURATION = 1.4f
private const val SHADOW_DARK = 0.7f
private const val SHADOW_LIGHT = 0.14f

/** 浮动层的玻璃: 柔投影在外, 有取样源 ([LocalBackdrop]) 时模糊下面的内容再铺玻璃色, 没有时铺玻璃色叠在页底上; 1dp 发丝边 */
@Composable
fun Modifier.floatGlass(shape: Shape): Modifier {
    val k = messageInk()
    val c = Aioa.colors
    val shadow = if (k.dark) Shadow(32.dp, c.scrim.copy(alpha = SHADOW_DARK), spread = (-8).dp, offset = DpOffset(0.dp, 12.dp))
    else Shadow(24.dp, c.text.copy(alpha = SHADOW_LIGHT), spread = (-6).dp, offset = DpOffset(0.dp, 8.dp))
    val backdrop = LocalBackdrop.current
    val face = if (backdrop == null) {
        Modifier.clip(shape).background(k.glass.compositeOver(k.bg))
    } else {
        val style = remember(k.glass, k.bg) {
            HazeBlurStyle {
                blurRadius(cssBlur(GLASS_BLUR_PX))
                backgroundColor(k.bg)
                colorEffects(listOf(HazeColorEffect.colorFilter(ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(GLASS_SATURATION) })), HazeColorEffect.tint(k.glass)))
                fallbackColorEffect(HazeColorEffect.tint(k.glass.compositeOver(k.bg)))
            }
        }
        Modifier.clip(shape).hazeBlur(HazeInput.Sources(backdrop), style)
    }
    return dropShadow(shape, shadow).then(face).border(1.dp, k.glassEdge, shape)
}

private val PILL = RoundedCornerShape(28.dp)

/**
 * 浮动输入胶囊: 56 高玻璃胶囊, 左 + (更多), 中间输入 (占位小灰字), 右麦克风; 有字且给了 onSend 时右边换成主字色发送键 (交叉淡入)
 * onValueChange 为空时只显示占位 (只读展示)
 */
@Composable
fun HxComposer(
    placeholder: String,
    modifier: Modifier = Modifier,
    value: String = "",
    onValueChange: ((String) -> Unit)? = null,
    onPlus: (() -> Unit)? = null,
    onMic: (() -> Unit)? = null,
    onSend: (() -> Unit)? = null,
) {
    val k = messageInk()
    Point("ui.message.composer") {
        Row(
            modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp).floatGlass(PILL).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FloatButton(MessageGlyph.Plus, 22, 1.7f, onPlus)
            Box(Modifier.weight(1f).padding(start = 4.dp), contentAlignment = Alignment.CenterStart) {
                if (onValueChange == null) {
                    MessageText(placeholder, 15f, k.ink3)
                } else {
                    BasicTextField(
                        value, onValueChange, Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = k.ink, fontSize = 15.sp, fontFamily = LocalFonts.current.of(15)),
                        cursorBrush = SolidColor(k.ink), singleLine = true,
                        decorationBox = { inner -> Box { if (value.isEmpty()) MessageText(placeholder, 15f, k.ink3); inner() } },
                    )
                }
            }
            AnimatedContent(value.isNotEmpty() && onSend != null, transitionSpec = { kitSwap() }, label = "send") { send ->
                if (send) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(k.ink).kitClickable(scale = HxMotion.ICON_SCALE) { onSend?.invoke() }, contentAlignment = Alignment.Center) {
                            MessageIcon(MessageGlyph.ArrowUp, k.bg, 20.dp, 2f)
                        }
                    }
                } else {
                    FloatButton(MessageGlyph.Mic, 21, 1.6f, onMic)
                }
            }
        }
    }
}

@Composable
private fun FloatButton(glyph: MessageGlyph, size: Int, stroke: Float, onClick: (() -> Unit)?) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).then(if (onClick != null) Modifier.kitClickable(scale = HxMotion.ICON_SCALE, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) { MessageIcon(glyph, messageInk().ink2, size.dp, stroke) }
}

/** 底部三岛: 左右两个 56 圆岛, 中间一个占满的宽岛, 间隔 10; 每个岛自己是玻璃 */
@Composable
fun HxIslandDock(lead: @Composable () -> Unit, center: @Composable RowScope.() -> Unit, trail: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Point("ui.message.dock") {
        Row(modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            lead()
            center()
            trail()
        }
    }
}

/** 圆岛: 一个图标, dot 时右上一个标记色小点 (未读); 给 anchor 时弹层可从它长出来 */
@Composable
fun HxIslandButton(glyph: MessageGlyph, modifier: Modifier = Modifier, dot: Boolean = false, anchor: HxRiseAnchor? = null, onClick: () -> Unit = {}) {
    val k = messageInk()
    Box(
        modifier.size(56.dp).then(if (anchor != null) Modifier.riseFrom(anchor) else Modifier)
            .kitClickable(scale = HxMotion.ICON_SCALE, onClick = onClick).floatGlass(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        MessageIcon(glyph, k.ink, 22.dp, if (glyph == MessageGlyph.Plus) 1.7f else 1.6f)
        if (dot) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = 13.dp).size(12.dp).clip(CircleShape).background(k.glass.compositeOver(k.bg))
                    .padding(2.dp).clip(CircleShape).background(k.mark),
            )
        }
    }
}

/** 宽岛 (切换当前空间): 左边主字色圆徽 (两三个字母), 上一行小灰字, 下一行粗名字, 右边向下的小箭头 */
@Composable
fun RowScope.HxIslandSwitcher(badge: String, overline: String, title: String, modifier: Modifier = Modifier, anchor: HxRiseAnchor? = null, onClick: () -> Unit = {}) {
    val k = messageInk()
    Row(
        modifier.weight(1f).height(56.dp).then(if (anchor != null) Modifier.riseFrom(anchor) else Modifier)
            .kitClickable(scale = HxMotion.CARD_SCALE, onClick = onClick).floatGlass(PILL).padding(start = 10.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(k.ink), contentAlignment = Alignment.Center) { MessageText(badge, 12f, k.bg, weight = FontWeight.SemiBold) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            MessageText(overline, 11.5f, k.ink3)
            MessageText(title, 15f, k.ink, weight = FontWeight.SemiBold)
        }
        MessageIcon(MessageGlyph.ChevronDown, k.ink3, 16.dp, 1.8f)
    }
}
