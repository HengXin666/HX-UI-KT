// HX-UI: 材质 / 玻璃。旧的 Haze 液态玻璃已并入琉璃 (#281): 玻璃件一律经 Liuli.kt 取材质, 这里只留取样源, 按厚度选档, 和浮动层 (输入胶囊, 底部三岛) 的玻璃面。
package com.hengxin.hxui

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** 玻璃厚度, 对应琉璃的档: Clear / Regular 是停靠卡材质, Thick 给大面积底 (弹层, 侧栏, 抽屉)。 */
enum class GlassWeight(val liuli: LiuliWeight) { Clear(LiuliWeight.Standard), Regular(LiuliWeight.Standard), Thick(LiuliWeight.Heavy) }

/** 胶囊/圆: 圆角取足够大, 由形状自身按短边收束。 */
val CAPSULE: Dp = 999.dp

/** 一屏一个: 被玻璃 "看见" 的内容挂 [glassBackdrop], 玻璃件挂 [glass] 或 [liuli]。 */
@Composable
fun rememberGlassState(): HazeState = rememberHazeState()

/**
 * 被玻璃 "看见" 的内容。zIndex: 同一个源上可以登记几层, 不在任何源里的玻璃件 (浮在上面的岛) 看得见所有层,
 * 某一层里面的玻璃件只看得见比它低的层 (Haze 的 Behind 选法)。壁纸是 0, 叠在壁纸上的内容用 [CONTENT_LAYER]。
 */
fun Modifier.glassBackdrop(state: HazeState, zIndex: Float = 0f): Modifier = hazeSource(state, zIndex)

/** 叠在壁纸上的整页内容在壁纸取样源上的层: 岛透过它看到壁纸 + 内容 (CSS backdrop-filter), 内容里的玻璃件仍只取样壁纸。 */
const val CONTENT_LAYER = 1f

/**
 * 玻璃件: 连续曲率圆角 radius (胶囊传 [CAPSULE]) 的琉璃材质, 档位由 weight 定。
 * tint 给强调色时即 "着色玻璃", 一屏最多一个 (主操作)。
 */
@Composable
fun Modifier.glass(state: HazeState, radius: Dp, weight: GlassWeight = GlassWeight.Regular, tint: Color? = null): Modifier {
    val shape = SquircleShape(radius)
    val glass = liuli(shape, weight.liuli, state)
    if (tint == null) return glass
    return glass.drawBehind { drawOutline(shape.createOutline(size, layoutDirection, this), tint.copy(alpha = Liuli.TINTED)) }
}

/**
 * 浮动层 (输入胶囊, 底部三岛, [floatGlass]) 的玻璃面, 调用方先 clip 成自己的形状。
 * 有取样源 backdrop 时: 模糊下面的内容 blurPx (CSS 像素, 经 [cssBlur]), 垫 bg, 提饱和 saturation, 再铺 tint; 模糊不可用时退成 tint 叠 bg 的实面。
 * 没有取样源时直接铺 tint 叠 bg 的实面。模糊只在材质文件里 (HX-AIOA tools/check-kit.ts KIT_MATERIAL), 别的件调这里。
 */
@Composable
internal fun Modifier.floatGlassFace(backdrop: HazeState?, tint: Color, bg: Color, blurPx: Float, saturation: Float): Modifier {
    if (backdrop == null) return background(tint.compositeOver(bg))
    val style = remember(tint, bg, blurPx, saturation) {
        HazeBlurStyle {
            blurRadius(cssBlur(blurPx))
            backgroundColor(bg)
            colorEffects(listOf(HazeColorEffect.colorFilter(ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })), HazeColorEffect.tint(tint)))
            fallbackColorEffect(HazeColorEffect.tint(tint.compositeOver(bg)))
        }
    }
    return hazeBlur(HazeInput.Sources(backdrop), style)
}
