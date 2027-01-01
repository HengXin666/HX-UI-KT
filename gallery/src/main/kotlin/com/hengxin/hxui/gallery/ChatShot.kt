package com.hengxin.hxui.gallery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.HxFontFace
import com.hengxin.hxui.HxLook
import com.hengxin.hxui.HxTheme
import com.hengxin.hxui.HxSheetHeader
import com.hengxin.hxui.KitOverlay
import com.hengxin.hxui.KitOverlayKind
import com.hengxin.hxui.SheetMetrics
import com.hengxin.hxui.preview.ChatBoardSkin
import com.hengxin.hxui.Text
import com.hengxin.hxui.messageInk
import com.hengxin.hxui.preview.AutoOpen
import com.hengxin.hxui.preview.ChatScene
import com.hengxin.hxui.preview.LocalSampleImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.hengxin.hxui.preview.Look
import com.hengxin.hxui.preview.Scene
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

// 与新稿同一台手机: 390x844dp, 2x, 顶上 52 的状态栏与底部横条只是截图外框
private const val W = 390
private const val H = 844
private const val SCALE = 2f
// 转圈 800ms 与微光 1200ms 的公倍数, 截到的那一帧与新稿的静帧同相位
private const val SETTLE_MS = 2400L
private const val FRAME_MS = 50L

/** 聊天与协作 7 屏 x 静 深浅 (<屏>-dark / -light.png, 与新稿逐屏对比), 两屏 x 库默认 Ink 皮 (-ink.png), 三个弹层屏走 KitOverlay Rise (<屏>-rise-*.png), 两条动效帧 (motion-*.png) */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/chat-shots").apply { mkdirs() }
    // 中文按简体挑回退字体 (标点靠左), 同手机上的 zh-CN
    java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE)
    val only = args.getOrNull(1)?.split(',')?.toSet()
    val cat = Thread.currentThread().contextClassLoader.getResourceAsStream("sample-window-cat.jpg")!!.use { org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap() }
    val looks = listOf(Look.ChatStill to "dark", Look.ChatStillLight to "light", Look.Ink to "ink")
    for (scene in Scene.entries.filter { only == null || it.name in only }) for ((look, tag) in looks) {
        // 库默认的 HX-UI 皮只出两屏, 看聊天件在别的皮上也站得住
        if (look == Look.Ink && scene != Scene.Room && scene != Scene.Thread) continue
        val s = ImageComposeScene((W * SCALE).toInt(), (H * SCALE).toInt(), Density(SCALE)) {
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                HxTheme(look.appearance, overrides = look.skin) {
                    CompositionLocalProvider(LocalSampleImage provides cat) { Phone { ChatScene(scene, top = STATUS, paintBackground = false) } }
                }
            }
        }
        var t = 0L
        while (t < SETTLE_MS) { s.render(t * 1_000_000); t += FRAME_MS }
        val image = s.render(SETTLE_MS * 1_000_000)
        val name = scene.name.replace(Regex("([a-z])([A-Z])"), "$1-$2").lowercase()
        File(out, "$name-$tag.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        s.close()
    }
    // 设置里换成 Geist: 群聊屏再出一张, 看聊天件的西文与数字跟着 HxLook 字体走 (默认 Inter 的各屏不变)
    if (only == null || "Geist" in only) {
        val s = ImageComposeScene((W * SCALE).toInt(), (H * SCALE).toInt(), Density(SCALE)) {
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                HxTheme(Look.ChatStill.appearance.copy(hxLook = HxLook(font = HxFontFace.Geist)), overrides = Look.ChatStill.skin) {
                    CompositionLocalProvider(LocalSampleImage provides cat) { Phone { ChatScene(Scene.Room, top = STATUS, paintBackground = false) } }
                }
            }
        }
        var t = 0L
        while (t < SETTLE_MS) { s.render(t * 1_000_000); t += FRAME_MS }
        val image = s.render(SETTLE_MS * 1_000_000)
        File(out, "room-geist-dark.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        s.close()
    }
    // 三个弹层屏改走 KitOverlay(kind = Rise) 的窗口层再出一遍 (<屏>-rise-<皮>.png), 应与上面 HxRiseSheet 画的同名屏逐像素一致
    val sheets = listOf(Scene.Work, Scene.Thread, Scene.Need)
    for (scene in sheets.filter { only == null || it.name in only || "Rise" in only }) for ((look, tag) in looks) {
        if (look == Look.Ink && scene != Scene.Thread) continue
        val s = ImageComposeScene((W * SCALE).toInt(), (H * SCALE).toInt(), Density(SCALE)) {
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                HxTheme(look.appearance, overrides = look.skin) {
                    CompositionLocalProvider(LocalSampleImage provides cat) { Phone { ChatScene(scene, top = STATUS, paintBackground = false, overlay = true) } }
                }
            }
        }
        var t = 0L
        while (t < SETTLE_MS) { s.render(t * 1_000_000); t += FRAME_MS }
        val image = s.render(SETTLE_MS * 1_000_000)
        File(out, "${scene.name.lowercase()}-rise-$tag.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        s.close()
    }
    // 库默认 Ink 皮的页面上开 Rise, 换静皮 (skin), 不画抓手 (handle = false): 面, 遮罩, 字都跟静皮走, 页面仍是 Ink
    if (only == null || "Rise" in only) {
        val s = ImageComposeScene((W * SCALE).toInt(), (H * SCALE).toInt(), Density(SCALE)) {
            CompositionLocalProvider(LocalDensity provides Density(SCALE)) {
                HxTheme(Look.Ink.appearance, overrides = Look.Ink.skin) {
                    Phone {
                        Text("页面 (Ink 皮)", messageInk().ink, 17, Modifier.padding(top = STATUS + 16.dp, start = 20.dp), weight = FontWeight.SemiBold)
                        KitOverlay({}, KitOverlayKind.Rise, skin = ChatBoardSkin, top = STATUS + SheetMetrics.THREAD_TOP, handle = false) {
                            HxSheetHeader("静皮弹层", sub = "KitOverlay Rise · skin = 静 · 无抓手")
                            Text("面是静皮的 surface, 遮罩盖住状态栏", messageInk().ink2, 14)
                        }
                    }
                }
            }
        }
        var t = 0L
        while (t < SETTLE_MS) { s.render(t * 1_000_000); t += FRAME_MS }
        File(out, "rise-skin-ink.png").writeBytes(s.render(SETTLE_MS * 1_000_000).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        s.close()
    }
    if (only == null || "Motion" in only) for (auto in listOf(AutoOpen.Thread, AutoOpen.Topic)) motion(out, auto, cat)
    println("截图输出到 ${out.path}")
}

// 动效帧: 群聊屏开场 300ms 后自动打开, 从点下起截这几帧, 拼成一条 (交接行 -> 线程弹层, 置顶条 -> 议题页)
private val MOTION_MS = listOf(0L, 50L, 100L, 150L, 200L, 300L, 450L)

private fun motion(out: File, auto: AutoOpen, cat: androidx.compose.ui.graphics.ImageBitmap) {
    val s = ImageComposeScene(W, H, Density(1f)) {
        HxTheme(Look.ChatStill.appearance, overrides = Look.ChatStill.skin) {
            CompositionLocalProvider(LocalSampleImage provides cat) { Phone { ChatScene(Scene.Room, top = STATUS, paintBackground = false, autoOpen = auto) } }
        }
    }
    val frames = mutableListOf<org.jetbrains.skia.Image>()
    var t = 0L
    val start = 300L + FRAME_MS
    for (m in MOTION_MS) {
        while (t < start + m) { s.render(t * 1_000_000); t += 10 }
        frames += s.render((start + m) * 1_000_000)
    }
    val gap = 12
    val strip = org.jetbrains.skia.Surface.makeRasterN32Premul(frames.size * (W + gap), H)
    frames.forEachIndexed { i, f -> strip.canvas.drawImage(f, (i * (W + gap)).toFloat(), 0f) }
    File(out, "motion-${auto.name.lowercase()}.png").writeBytes(strip.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
    s.close()
}

@Composable
private fun Phone(content: @Composable () -> Unit) {
    val k = messageInk()
    Box(Modifier.fillMaxSize().background(k.bg)) {
        Row(Modifier.fillMaxWidth().height(STATUS).padding(start = 34.dp, end = 30.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("21:08", k.ink, 15, Modifier.weight(1f), weight = FontWeight.SemiBold)
            Canvas(Modifier.size(46.dp, 12.dp)) {
                val u = density
                listOf(4f, 6f, 8.5f, 11f).forEachIndexed { i, h -> drawRoundRect(k.ink, Offset(i * 4.3f * u, (11f - h) * u), Size(3f * u, h * u), CornerRadius(0.7f * u)) }
                drawRoundRect(k.ink.copy(alpha = 0.4f), Offset(22.5f * u, 0.5f * u), Size(20.5f * u, 11f * u), CornerRadius(3.2f * u), style = Stroke(u))
                drawRoundRect(k.ink, Offset(24f * u, 2f * u), Size(13f * u, 8f * u), CornerRadius(1.8f * u))
            }
        }
        // 屏幕内容铺满整机 (状态栏在它下面, 遮罩盖得到), 同 edge-to-edge
        content()
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp).size(132.dp, 5.dp).clip(RoundedCornerShape(5.dp)).background(k.ink.copy(alpha = 0.9f)))
    }
}

private val STATUS = 52.dp
