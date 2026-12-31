// HX-UI: 无对应件; 聊天与 Agent 协作件 "静" 的公共底: 角色色, 文字, 线性图标, 头像, 转圈与微光
package com.hengxin.hxui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 聊天件的角色色, 全部由当前令牌派生, 不另加令牌: bg 页底, surface 面 (气泡, 行, 弹层), surface2 次面 (自己的消息, 次按钮),
 * fill 填充 (空轨, 抓手, 头像底), ink / ink2 / ink3 三档字, line 发丝线, mark 标记色 (正在做, 需要你, 当前条) 与它的淡底,
 * fail 失败色与淡底, glass 浮动层的玻璃底与边, scrim 弹层遮罩
 */
@Immutable
class MessageInk(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val fill: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val mark: Color,
    val markSoft: Color,
    val fail: Color,
    val failSoft: Color,
    val glass: Color,
    val glassEdge: Color,
    val scrim: Color,
    val dark: Boolean,
)

private const val SOFT_DARK = 0.16f
private const val SOFT_LIGHT = 0.10f
private const val GLASS_DARK = 0.72f
private const val GLASS_LIGHT = 0.78f
private const val EDGE_DARK = 0.07f
private const val EDGE_LIGHT = 0.06f
private const val SCRIM_DARK = 0.45f
private const val SCRIM_LIGHT = 0.28f
// 皮没给第三档字时, 从次字往页底退这么多
private const val INK3_FALLBACK = 0.4f

/** 当前主题下的聊天角色色 */
@Composable
fun messageInk(): MessageInk {
    val c = Aioa.colors
    val dark = Aioa.tokens.dark
    return remember(c, dark) {
        val soft = if (dark) SOFT_DARK else SOFT_LIGHT
        MessageInk(
            bg = c.background,
            surface = c.surface,
            surface2 = c.surfaceAlt,
            fill = c.border,
            ink = c.text,
            ink2 = c.textSecondary,
            ink3 = if (c.textTertiary == c.textSecondary) lerp(c.textSecondary, c.background, INK3_FALLBACK) else c.textTertiary,
            line = if (c.hairline.alpha > 0f) c.hairline else c.border,
            mark = c.accent,
            markSoft = c.accent.copy(alpha = soft),
            fail = c.danger,
            failSoft = c.danger.copy(alpha = soft),
            glass = if (dark) lerp(c.surfaceAlt, c.border, 0.5f).copy(alpha = GLASS_DARK) else c.surface.copy(alpha = GLASS_LIGHT),
            glassEdge = c.text.copy(alpha = if (dark) EDGE_DARK else EDGE_LIGHT),
            scrim = c.scrim.copy(alpha = if (dark) SCRIM_DARK else SCRIM_LIGHT),
            dark = dark,
        )
    }
}

/** 多行字每行要减掉的渲染端多出的行高 (sp); 安卓为 0 */
internal expect val MESSAGE_LINE_FIX_SP: Float

// 比这紧的行高只给单行字: 渲染端不把行压到字形高度以下, 由 lineBox 按行高摆, 字形在行内居中
private const val TIGHT_LH = 1.3f

// 基线在行盒中线下 (ascent - descent) / 2 个字号处 (Inter 0.969 / 0.241), 同 CSS 按主字体算半行距; 中文回退字体不改基线
private const val BASELINE_BELOW_MID = 0.364f

/** 单行字的盒子高度定为 lh (同 CSS line-height), 基线按西文主字体摆; 字比盒子高时向上下溢出, 不裁 */
private fun Modifier.lineBox(lh: androidx.compose.ui.unit.TextUnit, size: androidx.compose.ui.unit.TextUnit): Modifier = layout { m, c ->
    val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
    val h = lh.roundToPx().coerceIn(c.minHeight, c.maxHeight)
    val base = p[androidx.compose.ui.layout.FirstBaseline]
    val y = if (base == androidx.compose.ui.layout.AlignmentLine.Unspecified) (h - p.height) / 2 else (h / 2f + BASELINE_BELOW_MID * size.toPx()).toInt() - base
    layout(p.width, h) { p.place(0, y) }
}

/** 聊天件的字: 小数字号, 行高按倍数且字形在行内居中 (同 CSS line-height), 等宽数字, 不加字距 */
@Composable
internal fun MessageText(
    text: AnnotatedString,
    size: Float,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    lh: Float = 1f,
    maxLines: Int = 1,
    align: TextAlign = TextAlign.Unspecified,
    brush: Brush? = null,
) {
    val base = TextStyle(
        color = color,
        fontSize = size.sp,
        fontWeight = weight,
        fontFamily = LocalFonts.current.of(size.toInt()),
        lineHeight = (if (maxLines == 1) size * lh else size * lh - MESSAGE_LINE_FIX_SP).sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontFeatureSettings = "tnum",
        textAlign = align,
    )
    BasicText(
        text,
        if (maxLines == 1 && lh < TIGHT_LH) modifier.lineBox((size * lh).sp, size.sp) else modifier,
        style = if (brush != null) base.copy(brush = brush) else base,
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
    )
}

@Composable
internal fun MessageText(
    text: String,
    size: Float,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal,
    lh: Float = 1f,
    maxLines: Int = 1,
    align: TextAlign = TextAlign.Unspecified,
) = MessageText(AnnotatedString(text), size, color, modifier, weight, lh, maxLines, align)

/** 聊天件用的线性图标 (24 视口, 圆头圆角), 笔画粗细由调用处按新稿给; filled 的整块填色 */
enum class MessageGlyph(internal val paths: List<String>, internal val filled: Boolean = false) {
    Plus(listOf("M12 5.5v13M5.5 12h13")),
    Back(listOf("M14.5 6 8.5 12l6 6")),
    More(listOf(dot(6.5f), dot(12f), dot(17.5f)), filled = true),
    Mic(listOf("M9.3 7.2a2.7 2.7 0 0 1 5.4 0v4.6a2.7 2.7 0 0 1 -5.4 0z", "M6.5 11.5a5.5 5.5 0 0 0 11 0M12 17v2.5")),
    Chevron(listOf("m9.5 7 5 5-5 5")),
    ChevronDown(listOf("m7 10 5 5 5-5")),
    Check(listOf("m6.5 12.5 3.6 3.6 7.4-8")),
    Cross(listOf("m7 7 10 10M17 7 7 17")),
    Arrow(listOf("M5 12h13M13 7l5 5-5 5")),
    ArrowUp(listOf("M12 18.5V6M6.5 11.5 12 6l5.5 5.5")),
    File(listOf("M7 3.8h6.5L18 8.3v11.9H7z", "M13.5 3.8v4.5H18")),
    Bell(listOf("M7.2 15.5V11a4.8 4.8 0 0 1 9.6 0v4.5l1.4 1.5H5.8z", "M10.3 19.5a1.9 1.9 0 0 0 3.4 0")),
    Person(listOf("M8.7 9.6a3.3 3.3 0 1 0 6.6 0a3.3 3.3 0 1 0 -6.6 0z", "M5.6 19.2c1.1-3 3.6-4.6 6.4-4.6s5.3 1.6 6.4 4.6z"), filled = true),
    Agent(listOf("M12 5.8 17.4 9v6L12 18.2 6.6 15V9z"), filled = true),
}

private fun dot(x: Float): String = "M${x - 1.1f} 12a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0 -2.2 0z"

private val glyphCache = HashMap<String, ImageVector>()

private fun glyphVector(g: MessageGlyph, stroke: Float): ImageVector = glyphCache.getOrPut("${g.name}/$stroke") {
    val b = ImageVector.Builder(g.name, 24.dp, 24.dp, 24f, 24f)
    for (d in g.paths) {
        if (g.filled) {
            b.addPath(addPathNodes(d), fill = SolidColor(Color.Black))
        } else {
            b.addPath(addPathNodes(d), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = stroke, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
    }
    b.build()
}

/** 画一个聊天图标: size 是方框边长, stroke 是 24 视口里的笔画宽 */
@Composable
fun MessageIcon(glyph: MessageGlyph, tint: Color, size: Dp = 22.dp, stroke: Float = 1.6f, modifier: Modifier = Modifier) {
    val v = remember(glyph, stroke) { glyphVector(glyph, stroke) }
    Image(rememberVectorPainter(v), glyph.name, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}

/** 头像的种类: Agent 是主字色圆底 + 六边形, Person 是填充色圆底 + 人形; 给了图就画图 */
enum class HxAvatarKind { Agent, Person }

private const val AGENT_GLYPH = 0.56f
private const val PERSON_GLYPH = 0.6f

@Composable
fun HxAvatar(kind: HxAvatarKind = HxAvatarKind.Agent, size: Dp = 32.dp, modifier: Modifier = Modifier, image: ImageBitmap? = null) {
    val k = messageInk()
    val base = modifier.size(size).clip(CircleShape)
    if (image != null) {
        Image(image, null, base, contentScale = ContentScale.Crop)
        return
    }
    val agent = kind == HxAvatarKind.Agent
    Box(base.background(if (agent) k.ink else k.fill), contentAlignment = Alignment.Center) {
        if (agent) MessageIcon(MessageGlyph.Agent, k.bg, size * AGENT_GLYPH) else MessageIcon(MessageGlyph.Person, k.ink2, size * PERSON_GLYPH)
    }
}

private const val FULL_TURN = 360f
// CSS 圆的上边框: 从 225° 扫 90°
private const val ARC_START = 225f
private const val ARC_SWEEP = 90f

/** 细转圈: 填充色整环 + 标记色一段, 只在有事在做时出现 (加载类动画, 不算空闲动画) */
@Composable
fun HxSpin(size: Dp = 12.dp, stroke: Dp = 1.6.dp, color: Color = messageInk().mark, track: Color = messageInk().fill, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "spin").animateFloat(0f, FULL_TURN, infiniteRepeatable(tween(HxMotion.SPIN_MS, easing = LinearEasing)), label = "turn")
    Canvas(modifier.size(size)) {
        val w = stroke.toPx()
        val inset = Offset(w / 2f, w / 2f)
        val box = Size(this.size.width - w, this.size.height - w)
        drawArc(track, 0f, FULL_TURN, false, inset, box, style = Stroke(w))
        drawArc(color, ARC_START + turn, ARC_SWEEP, false, inset, box, style = Stroke(w, cap = StrokeCap.Butt))
    }
}

// 微光的亮带在字宽里的位置 (同新稿 linear-gradient 0 / 45% / 70%)
private val SHIMMER_STOPS = listOf(0f, 0.45f, 0.7f)

/** 正在做的那一步的文字微光: 次字到主字再回次字的亮带横扫; 减弱动画时停在新稿那一帧 */
@Composable
internal fun shimmerBrush(base: Color, peak: Color): Brush {
    val still = LocalReduceMotion.current
    val phase by rememberInfiniteTransition(label = "shimmer").animateFloat(0f, 1f, infiniteRepeatable(tween(HxMotion.BREATHE_MS, easing = LinearEasing)), label = "phase")
    val p = if (still) 0f else (((phase + 0.5f) % 1f) * 2f - 1f)
    return remember(p, base, peak) {
        object : ShaderBrush() {
            override fun createShader(size: Size): Shader =
                LinearGradientShader(Offset(size.width * p, 0f), Offset(size.width * (1f + p), 0f), listOf(base, peak, base), SHIMMER_STOPS, TileMode.Clamp)
        }
    }
}

