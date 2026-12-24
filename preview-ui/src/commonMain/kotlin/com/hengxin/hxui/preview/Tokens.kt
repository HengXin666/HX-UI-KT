@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hengxin.hxui.preview

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/** #RRGGBB, 带透明度时 #AARRGGBB。 */
internal fun Color.hex(): String {
    val v = toArgb()
    val a = (v ushr 24) and 0xFF
    val rgb = (v and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
    return if (a == 0xFF) "#$rgb" else "#" + a.toString(16).padStart(2, '0').uppercase() + rgb
}

@Composable
internal fun TokensPage(onBack: () -> Unit) {
    var tab by remember { mutableStateOf("color") }
    PageFrame("令牌", onBack = onBack, sub = "HX-UI ${HxUi.VERSION} · 随外观切换") {
        Tabs(listOf(TabItem("color", "颜色"), TabItem("shape", "圆角"), TabItem("type", "字号"), TabItem("space", "间距")), tab, { tab = it }, Modifier.fillMaxWidth())
        KitSwap(tab) { t ->
            Column(verticalArrangement = Arrangement.spacedBy(Aioa.metrics.gap)) {
                when (t) {
                    "color" -> ColorTokens()
                    "shape" -> ShapeTokens()
                    "type" -> TypeTokens()
                    else -> SpaceTokens()
                }
            }
        }
    }
}

@Composable
private fun ColorTokens() {
    val c = Aioa.colors
    var picked by remember { mutableStateOf<Pair<String, Color>?>(null) }
    val neutral = listOf("background" to c.background, "surface" to c.surface, "popover" to c.popover, "surfaceAlt" to c.surfaceAlt, "border" to c.border)
    val text = listOf("text" to c.text, "textSecondary" to c.textSecondary, "textTertiary" to c.textTertiary)
    val brand = listOf("accent" to c.accent, "onAccent" to c.onAccent, "primaryContainer" to c.primaryContainer, "tertiary" to c.tertiary)
    val semantic = listOf("success" to c.success, "warning" to c.warning, "danger" to c.danger, "info" to c.info)
    val chart = listOf("chart1" to c.chart1, "chart2" to c.chart2, "chart3" to c.chart3, "chart4" to c.chart4, "chart5" to c.chart5)
    picked?.let { (n, col) ->
        KitNotice("$n  ${col.hex()}", KitTone.Primary, title = "选中的令牌")
    }
    SwatchGroup(0, "中性阶", "底 < 卡 < 浮层 < 次要底, 层级靠亮度台阶", neutral) { picked = it }
    SwatchGroup(1, "文字", "三档灰阶, 不靠更多颜色", text) { picked = it }
    SwatchGroup(2, "品牌", "只给主操作, 选中, 未读", brand) { picked = it }
    SwatchGroup(3, "语义", "只点在圆点, 图标, 标题上", semantic) { picked = it }
    SwatchGroup(4, "图表系列", "", chart) { picked = it }
    KitBlock("HX-UI-KT 品牌两档", Modifier.hxAppear(5)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (s in HxKtSkin.entries) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chipette(s.brand); Chipette(s.onBrand); Chipette(s.tertiary)
                Text("${s.name}  ${s.brand.hex()}", c.text, 13)
            }
        }
    }
}

@Composable
private fun Chipette(col: Color) {
    Box(Modifier.size(22.dp).clip(SquircleShape(6.dp)).background(col).border(1.dp, Aioa.colors.border, SquircleShape(6.dp)))
}

@Composable
private fun SwatchGroup(i: Int, title: String, note: String, items: List<Pair<String, Color>>, onPick: (Pair<String, Color>) -> Unit) {
    val c = Aioa.colors
    KitBlock(title, Modifier.hxAppear(i)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (note.isNotEmpty()) Text(note, c.textSecondary, 13, maxLines = 2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (it in items) Swatch(it.first, it.second) { onPick(it) }
            }
        }
    }
}

@Composable
private fun Swatch(name: String, col: Color, onClick: () -> Unit) {
    val c = Aioa.colors
    // 换外观时色块按 color 补间淡变, 不硬切
    val shown by animateColorAsState(col, hxSpec(HxMotion.color()), label = "swatch")
    Column(Modifier.width(92.dp).kitClickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().height(48.dp).clip(SquircleShape(10.dp)).background(shown).border(1.dp, c.border, SquircleShape(10.dp)))
        Text(name, c.text, 12, weight = FontWeight.Medium)
        Text(col.hex(), c.textSecondary, 11)
    }
}

@Composable
private fun ShapeTokens() {
    val c = Aioa.colors
    val scale = listOf("tag" to 6.dp, "control" to 10.dp, "row" to 12.dp, "container" to 16.dp, "overlay" to 24.dp)
    val hx = listOf("sm" to HxUi.Radius.sm, "md" to HxUi.Radius.md, "lg" to HxUi.Radius.lg, "xl" to HxUi.Radius.xl, "2xl" to HxUi.Radius.X2xl)
    RadiusBlock(0, "手机档 (连续曲率)", "嵌套时外圆角 = 内圆角 + 间距", scale, squircle = true)
    RadiusBlock(1, "HX-UI Radius", "桌面原档, 对照用", hx, squircle = false)
    Text("形状都用 SquircleShape, 拐角比普通圆角更顺。", c.textSecondary, 13, maxLines = 2)
}

@Composable
private fun RadiusBlock(i: Int, title: String, note: String, items: List<Pair<String, Dp>>, squircle: Boolean) {
    val c = Aioa.colors
    KitBlock(title, Modifier.hxAppear(i)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(note, c.textSecondary, 13, maxLines = 2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((n, r) in items) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val shape = if (squircle) SquircleShape(r) else RoundedCornerShape(r)
                    Box(Modifier.size(64.dp).clip(shape).background(c.surfaceAlt).border(1.dp, c.border, shape))
                    Text(n, c.text, 12, weight = FontWeight.Medium)
                    Text("${r.value.toInt()}dp", c.textSecondary, 11)
                }
            }
        }
    }
}

@Composable
private fun TypeTokens() {
    val c = Aioa.colors
    val scale = listOf(
        Triple("大标题", 28, FontWeight.SemiBold), Triple("标题", 22, FontWeight.SemiBold), Triple("小标题", 17, FontWeight.SemiBold),
        Triple("正文", 15, FontWeight.Normal), Triple("次行", 13, FontWeight.Normal), Triple("注", 12, FontWeight.Medium), Triple("注小", 11, FontWeight.Medium),
    )
    KitBlock("字号档", Modifier.hxAppear(0)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Inter + Noto Sans SC, 字重只用 400 / 500 / 600, 一屏不超过三种字号。", c.textSecondary, 13, maxLines = 2)
            for ((n, sp, w) in scale) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$sp", c.textTertiary, 11, Modifier.width(28.dp))
                Text("$n 敏捷 Agile 0123", c.text, sp, weight = w)
            }
        }
    }
    KitBlock("数字等宽", Modifier.hxAppear(1)) {
        Column(Modifier.padding(12.dp)) {
            BigNumber("1,284", unit = "条")
            Text("tnum: 数字对齐, 滚动不跳宽。", c.textSecondary, 13)
        }
    }
}

@Composable
private fun SpaceTokens() {
    val c = Aioa.colors
    KitBlock("4dp 网格", Modifier.hxAppear(0)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in listOf(4, 8, 12, 16, 20, 24, 32)) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$s", c.textSecondary, 12, Modifier.width(32.dp))
                Box(Modifier.width((s * 6).dp).height(12.dp).clip(SquircleShape(3.dp)).background(c.accent))
            }
        }
    }
    KitFacts(
        listOf(KitFact("页边", "16dp"), KitFact("组间", "24dp"), KitFact("卡片内边", "16dp"), KitFact("触控区", "≥ 48dp"), KitFact("列表行", "≥ 56dp"), KitFact("头像", "40 / 32dp")),
        Modifier.hxAppear(1),
    )
}
