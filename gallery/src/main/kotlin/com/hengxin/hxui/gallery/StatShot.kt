package com.hengxin.hxui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*
import com.hengxin.hxui.preview.CPU_1H
import com.hengxin.hxui.preview.agoOf
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

private const val STAT_W = 390
private const val A_H = 306
private const val B_H = 252
private const val STAT_SCALE = 2f

/**
 * 走势数字卡单张出图, 与展板 v6 (board.png, 手机框 390 宽, 内边距 16, 卡 358 宽, 2x) 同尺寸并排对照:
 * stat-{a,b}-{glow,plain}-{dark,light}.png, 字体对照 stat-a-{inter,geist}-dark.png, 读数 stat-a-read-dark.png;
 * 纵轴 stat-{a,b}-yaxis-{dark,light}.png 与关掉纵轴 stat-{a,b}-noaxis-dark.png, 鼠标悬停读数 stat-{a,b}-hover-{dark,light}.png (真发鼠标进入 + 移动事件, 不是 pinned)。
 */
fun statShots(out: File, only: String) {
    val cases = buildList {
        for (layout in listOf(StatLayout.Stacked, StatLayout.Backdrop)) for (chart in ChartStyle.entries) for (dark in listOf(true, false)) {
            val l = if (layout == StatLayout.Stacked) "a" else "b"
            add(Triple("stat-$l-${chart.name.lowercase()}-${if (dark) "dark" else "light"}", HxLook(chart = chart, stat = layout, font = HxFontFace.Geist), dark to null as Int?))
        }
        for (f in HxFontFace.entries) add(Triple("stat-a-${f.name.lowercase()}-dark", HxLook(font = f), true to null))
        add(Triple("stat-a-read-dark", HxLook(font = HxFontFace.Geist), true to 30))
        add(Triple("stat-b-read-light", HxLook(font = HxFontFace.Geist, stat = StatLayout.Backdrop), false to 30))
        for (layout in listOf(StatLayout.Stacked, StatLayout.Backdrop)) {
            val l = if (layout == StatLayout.Stacked) "a" else "b"
            for (dark in listOf(true, false)) {
                val th = if (dark) "dark" else "light"
                add(Triple("stat-$l-yaxis-$th", HxLook(font = HxFontFace.Geist, stat = layout), dark to null as Int?))
                add(Triple("stat-$l-hover-$th", HxLook(font = HxFontFace.Geist, stat = layout), dark to HOVER))
            }
            add(Triple("stat-$l-noaxis-dark", HxLook(font = HxFontFace.Geist, stat = layout, axis = false), true to null as Int?))
        }
    }
    for ((name, look, spec) in cases) if (name.startsWith(only)) {
        val (dark, pin) = spec
        val hover = pin == HOVER
        val pinned = pin.takeUnless { hover }
        val h = if (look.stat == StatLayout.Stacked) A_H else B_H
        // 悬停点: 卡内横向 62% 处 (约 37 分钟前的低谷之后), 纵向在走势中段
        statShot(out, name, h, hoverAt = if (hover) Offset(16f + (STAT_W - 32) * 0.62f, h - 60f) else null) {
            HxTheme(Appearance(dark = dark, hxLook = look), HxStillSkin) {
                Box(Modifier.fillMaxSize().background(Aioa.colors.background).padding(16.dp)) {
                    StatTrendCard(
                        CPU_1H, "36.4", label = "CPU", unit = "%", caption = "4 核 · 负载 1.42",
                        axis = listOf("1 小时前", "30 分", "现在 36.4%"), range = "近 1 小时", at = { i -> agoOf(i, CPU_1H.size) }, pinned = pinned,
                    )
                }
            }
        }
    }
}

/** 悬停出图的记号 (不是真的点序号)。 */
private const val HOVER = -1

@OptIn(ExperimentalComposeUiApi::class)
private fun statShot(out: File, name: String, h: Int, hoverAt: Offset? = null, content: @Composable () -> Unit) {
    val scene = ImageComposeScene((STAT_W * STAT_SCALE).toInt(), (h * STAT_SCALE).toInt(), Density(STAT_SCALE)) {
        CompositionLocalProvider(LocalDensity provides Density(STAT_SCALE)) { content() }
    }
    var t = 0L
    while (t < 1000L) {
        // 画了几帧 (布局量好宽度) 后鼠标移进卡里再挪一下, 走和桌面一样的悬停路径
        if (hoverAt != null && t == 200L) {
            val p = Offset(hoverAt.x * STAT_SCALE, hoverAt.y * STAT_SCALE)
            scene.sendPointerEvent(PointerEventType.Enter, p - Offset(20f, 0f), type = PointerType.Mouse)
            scene.sendPointerEvent(PointerEventType.Move, p - Offset(20f, 0f), type = PointerType.Mouse)
            scene.sendPointerEvent(PointerEventType.Move, p, type = PointerType.Mouse)
        }
        scene.render(t * 1_000_000).close(); t += 50L
    }
    val image = scene.render(1000L * 1_000_000)
    File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    image.close()
    scene.close()
}
