package com.hengxin.hxui.gallery

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hengxin.hxui.preview.Group
import com.hengxin.hxui.preview.Look
import com.hengxin.hxui.preview.PreviewApp
import com.hengxin.hxui.preview.PreviewState
import com.hengxin.hxui.preview.Route
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

private const val W = 412
private const val H = 915
private const val SCALE = 2.625f
private const val SETTLE_MS = 2000L
private const val FRAME_MS = 50L

/** 预览端截图: 每屏一张手机尺寸 PNG (412x915dp, 2.625x), 参数为输出目录。 */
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
    }
    for ((name, spec) in shots) {
        val (stack, look) = spec
        val state = PreviewState(stack, look)
        val scene = ImageComposeScene((W * SCALE).toInt(), (H * SCALE).toInt(), Density(SCALE)) {
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) { PreviewApp(state) }
        }
        var t = 0L
        while (t < SETTLE_MS) { scene.render(t * 1_000_000); t += FRAME_MS }
        val image = scene.render(SETTLE_MS * 1_000_000)
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }
    println("截图输出到 ${out.path}")
}
