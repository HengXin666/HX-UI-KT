// HX-UI: 无对应件。外观里用户自己能换的几项 (字体, 线条风格, 线条颜色, 数字卡布局, 坐标轴): 一个 HxLook 经 CompositionLocal 下发, 库件都读它; App 的设置页直接放 HxLookSettings
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

/** 西文与数字的字体; 中文始终落到系统字体, 不受它影响。 */
enum class HxFontFace(val label: String) {
    /** Inter (OFL 1.1), 大字自动换 Inter Display。 */
    Inter("Inter"),

    /** Geist (Vercel, SIL OFL 1.1): 更宽更几何, 数字更硬朗。 */
    Geist("Geist"),
}

/** 数据图的画法: 折线, 面积, 火花线, 柱, 条, 环, 泳道, 热力格。 */
enum class ChartStyle(val label: String) {
    /** 荧光: 线色模糊光晕两层 + 本色线 + 提亮的芯, 现在点带光晕, 线下三段渐变面。 */
    Glow("荧光"),

    /** 平: 静的灰阶画法 (历史灰线, 主字色现在点, 极淡渐隐面)。 */
    Plain("平"),
}

/** 走势数字卡 ([StatTrendCard]) 的布局。 */
enum class StatLayout(val label: String) {
    /** A: 标签 + 大数字 + 一句话在左上, 峰值 / 均值在右上, 走势铺满下半张卡, 底下时间轴。 */
    Stacked("数字在上"),

    /** B: 走势当整张卡的底, 数字压在左上, 右上是时间范围。 */
    Backdrop("走势作底"),
}

/** 线条颜色的几档; 警告 / 严重色不在其中, 它们只在过线时出现。 */
object HxTint {
    val Teal = Color(0xFF4FE0C0)
    val Sky = Color(0xFF5CB8FF)
    val Violet = Color(0xFFA48BFF)
    val Rose = Color(0xFFFF7EB6)
    val Lime = Color(0xFFB4E05A)

    /** 不着色: 用主题的主字色 (荧光是白光, 平是原来的灰)。 */
    val Ink = Color.Unspecified

    val presets: List<Color> = listOf(Teal, Sky, Violet, Rose, Lime, Ink)

    fun label(c: Color): String = when (c) {
        Teal -> "青"
        Sky -> "天蓝"
        Violet -> "紫"
        Rose -> "粉"
        Lime -> "黄绿"
        Ink -> "主字色"
        else -> "#" + (c.toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
    }
}

/**
 * 用户可换的外观: 字体, 线条风格, 线条颜色, 数字卡布局, 坐标轴。放进 `Appearance(hxLook = ...)` 由 [HxTheme] 下发, 也可以用 [HxLookScope] 局部换;
 * 存取用 [encode] / [HxLook.decode] (一行字符串, 放进 App 自己的设置存储)。
 */
@Immutable
data class HxLook(
    val font: HxFontFace = HxFontFace.Inter,
    val chart: ChartStyle = ChartStyle.Glow,
    val tint: Color = HxTint.Teal,
    val stat: StatLayout = StatLayout.Stacked,
    /** 走势数字卡画细纵轴 (整刻度发丝线 + 刻度字)。 */
    val axis: Boolean = true,
) {
    /** 一行字符串, 如 `font=Geist;chart=Glow;tint=FF4FE0C0;stat=Stacked;axis=on` (tint=ink 表示主字色)。 */
    fun encode(): String = listOf(
        "font=${font.name}", "chart=${chart.name}",
        "tint=" + if (tint == Color.Unspecified) "ink" else (tint.toArgb().toLong() and 0xFFFFFFFFL).toString(16).uppercase().padStart(8, '0'),
        "stat=${stat.name}",
        "axis=" + if (axis) "on" else "off",
    ).joinToString(";")

    companion object {
        /** 读 [encode] 写的字符串; 缺的或认不得的项取默认值, 不抛异常。 */
        fun decode(s: String?): HxLook {
            val m = s.orEmpty().split(';').mapNotNull { kv -> kv.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0].trim() to it[1].trim() } }.toMap()
            val d = HxLook()
            return HxLook(
                font = HxFontFace.entries.firstOrNull { it.name == m["font"] } ?: d.font,
                chart = ChartStyle.entries.firstOrNull { it.name == m["chart"] } ?: d.chart,
                tint = when (val t = m["tint"]) {
                    null -> d.tint
                    "ink" -> Color.Unspecified
                    else -> t.toLongOrNull(16)?.let { Color(it.toInt()) } ?: d.tint
                },
                stat = StatLayout.entries.firstOrNull { it.name == m["stat"] } ?: d.stat,
                axis = when (m["axis"]) { "on" -> true; "off" -> false; else -> d.axis },
            )
        }
    }
}

/** 当前的用户外观; [HxTheme] 按 `Appearance.hxLook` 提供。 */
val LocalHxLook = staticCompositionLocalOf { HxLook() }

/** 在一块界面里换用另一套用户外观 (如设置页的预览, 画廊里并排比较); 字体跟着换。 */
@Composable
fun HxLookScope(look: HxLook, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHxLook provides look, LocalFonts provides aioaFonts(look.font), content = content)
}

/**
 * 现成的设置段: 字体 / 线条风格 / 线条颜色 / 数字卡布局 / 显示坐标轴 五行, 改了立刻回调 (由调用方存下并放回 `Appearance.hxLook`);
 * preview 为真时底下带一张按当前选择画的走势卡。App 的 "设置" 页直接放这一段即可。
 */
@Composable
fun HxLookSettings(
    look: HxLook,
    onChange: (HxLook) -> Unit,
    modifier: Modifier = Modifier,
    tints: List<Color> = HxTint.presets,
    preview: Boolean = true,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KitRowGroup {
            KitRow("字体", sub = "西文与数字; 中文跟系统", end = {
                StillSegment(HxFontFace.entries, look.font, { it.label }, { onChange(look.copy(font = it)) })
            })
            KitRow("线条风格", sub = "全部图表: 线, 柱, 条, 环, 热力格", end = {
                StillSegment(ChartStyle.entries, look.chart, { it.label }, { onChange(look.copy(chart = it)) })
            })
            KitRow("线条颜色", sub = HxTint.label(look.tint) + " · 过线仍是警告 / 严重色", below = {
                TintPicker(tints, look.tint, { onChange(look.copy(tint = it)) }, Modifier.padding(top = 10.dp))
            })
            KitRow("数字卡布局", sub = if (look.stat == StatLayout.Stacked) "数字在上, 走势铺满下半张卡" else "走势当整张卡的底", end = {
                StillSegment(StatLayout.entries, look.stat, { it.label }, { onChange(look.copy(stat = it)) })
            })
            KitRow("显示坐标轴", sub = "数字卡走势上的刻度线与刻度值", end = {
                FlatSwitch(look.axis) { onChange(look.copy(axis = it)) }
            })
        }
        if (preview) HxLookScope(look) {
            StatTrendCard(LOOK_SAMPLE, "36.4", label = "CPU", unit = "%", caption = "4 核 · 负载 1.42", axis = listOf("1 小时前", "30 分", "现在"), range = "近 1 小时", color = Color.Unspecified)
        }
    }
}

/** 线条颜色的色块一排: 选中的外面一圈主字色环; 主字色那档画成半黑半白。 */
@Composable
fun TintPicker(tints: List<Color>, selected: Color, onPick: (Color) -> Unit, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        tints.forEach { t ->
            val on = t == selected
            val ring by animateColorAsState(if (on) c.text else c.text.copy(alpha = 0f), hxSpec(HxMotion.color()), label = "tint")
            Box(
                Modifier.size(30.dp).clip(CircleShape).border(1.5.dp, ring, CircleShape).clickable(remember { MutableInteractionSource() }, null) { onPick(t) },
                contentAlignment = Alignment.Center,
            ) {
                if (t == Color.Unspecified) Canvas(Modifier.size(20.dp)) {
                    drawArc(c.text, 90f, 180f, true)
                    drawArc(c.background, -90f, 180f, true)
                    drawCircle(c.textTertiary, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                } else Box(Modifier.size(20.dp).clip(CircleShape).background(t))
            }
        }
    }
}

private val LOOK_SAMPLE = listOf(
    44f, 46.1f, 43.2f, 40.8f, 41.9f, 38.2f, 35.6f, 33.1f, 30.4f, 28.9f, 26.2f, 24.8f, 25.9f, 23.1f, 24.6f, 22.8f, 25.2f, 27.9f, 28.3f, 31.2f,
    29.6f, 27.4f, 30.8f, 28.1f, 25.7f, 24.2f, 25.6f, 23.9f, 24.8f, 24.1f, 23.6f, 24.5f, 26.1f, 25.2f, 27.8f, 30.9f, 33.6f, 36.2f, 35.1f, 38.9f,
    41.2f, 39.4f, 40.8f, 37.6f, 39.9f, 41.6f, 43.2f, 42.1f, 40.3f, 41.8f, 43.9f, 42.6f, 39.1f, 37.8f, 39.6f, 40.2f, 38.7f, 37.4f, 36.4f,
)
