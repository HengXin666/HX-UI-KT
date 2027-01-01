package com.hengxin.hxui.gallery

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hengxin.hxui.ChartStyle
import com.hengxin.hxui.HxFontFace
import com.hengxin.hxui.HxLook
import com.hengxin.hxui.preview.Group
import com.hengxin.hxui.preview.Look
import com.hengxin.hxui.preview.PreviewApp
import com.hengxin.hxui.preview.PreviewState
import com.hengxin.hxui.preview.Route
import com.hengxin.hxui.preview.StillBoard
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

private const val W = 412
private const val H = 915
private const val SCALE = 2.625f
private const val SETTLE_MS = 2000L
private const val FRAME_MS = 50L

/** 静的三屏与组件页按新稿 v4 的手机尺寸 (390x844dp, 2x) 出图, 好与展板逐像素并排。 */
private const val STILL_W = 390
private const val STILL_H = 844
private const val STILL_SCALE = 2f

/** 预览端截图: 每屏一张手机尺寸 PNG (412x915dp, 2.625x; 静的几屏 390x844dp, 2x), 参数为输出目录。 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/preview-shots").apply { mkdirs() }
    val shots = buildList {
        add("home" to (listOf<Route>(Route.Home) to Look.Ink))
        add("home-indigo" to (listOf<Route>(Route.Home) to Look.Indigo))
        add("home-light" to (listOf<Route>(Route.Home) to Look.Light))
        add("components" to (listOf(Route.Home, Route.Components) to Look.Ink))
        for (g in Group.entries) add("c-${g.name.lowercase()}" to (listOf(Route.Home, Route.Components, Route.Category(g)) to Look.Ink))
        add("tokens" to (listOf(Route.Home, Route.Tokens) to Look.Ink))
        add("tokens-indigo" to (listOf(Route.Home, Route.Tokens) to Look.Indigo))
        add("motion" to (listOf(Route.Home, Route.Motion) to Look.Ink))
        add("permissions" to (listOf(Route.Home, Route.Permissions) to Look.Ink))
        add("permissions-light" to (listOf(Route.Home, Route.Permissions) to Look.Light))
        add("notify" to (listOf(Route.Home, Route.Notify) to Look.Ink))
        add("chat" to (listOf(Route.Home, Route.Chat) to Look.ChatStill))
        add("chat-light" to (listOf(Route.Home, Route.Chat) to Look.ChatStillLight))
    }
    val still = buildList {
        for ((look, tag) in listOf(Look.Still to "dark", Look.StillLight to "light")) {
            for (b in StillBoard.entries) add("still-${b.name.lowercase()}-$tag" to (listOf(Route.Home, Route.Components, Route.Category(Group.Still), Route.Board(b)) to look))
            add("still-page-$tag" to (listOf(Route.Home, Route.Components, Route.Category(Group.Still)) to look))
            add("still-settings-$tag" to (listOf(Route.Home, Route.Settings) to look))
        }
    }
    // HXUI_SHOTS=still 只出名字以它开头的几张, -PshotOnly=home,chat 只出这几屏 (本地对照时省时间); 都不设就全出
    val prefix = System.getenv("HXUI_SHOTS").orEmpty()
    val only = args.getOrNull(1)?.split(',')?.toSet()
    fun wanted(name: String) = name.startsWith(prefix) && (only == null || name in only)
    for ((name, spec) in shots) if (wanted(name)) shot(out, name, spec.first, spec.second, W, H, SCALE)
    for ((name, spec) in still) if (wanted(name)) shot(out, name, spec.first, spec.second, STILL_W, STILL_H, STILL_SCALE)
    if (only == null) statShots(out, prefix)
    // 同一页按 Geist + 平 再出一张, 看设置切换后整页跟着变
    if (wanted("still-page-geist-plain")) shot(out, "still-page-geist-plain", listOf(Route.Home, Route.Components, Route.Category(Group.Still)), Look.Still, STILL_W, STILL_H, STILL_SCALE, HxLook(font = HxFontFace.Geist, chart = ChartStyle.Plain))
    println("截图输出到 ${out.path}")
}

private fun shot(out: File, name: String, stack: List<Route>, look: Look, w: Int, h: Int, scale: Float, hxLook: HxLook = HxLook()) {
    val state = PreviewState(stack, look, hxLook)
    val scene = ImageComposeScene((w * scale).toInt(), (h * scale).toInt(), Density(scale)) {
        CompositionLocalProvider(LocalDensity provides Density(scale)) { PreviewApp(state) }
    }
    var t = 0L
    // 中间帧的图也要关, 否则每张截图留下几十张原生位图, 小内存机器上会被 OOM 杀掉
    while (t < SETTLE_MS) { scene.render(t * 1_000_000).close(); t += FRAME_MS }
    val image = scene.render(SETTLE_MS * 1_000_000)
    File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    image.close()
    scene.close()
}
