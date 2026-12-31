package com.hengxin.hxui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/** 画廊里的一种主题: HX-UI 亮 / 暗, HX-UI-KT 两档品牌色 (深色), HX-UI 2.33 seed 皮肤 (默认 / 三色扩出的 Nord, 壁纸档 13px)。 */
enum class Look(val appearance: Appearance) {
    Dark(Appearance(dark = true)),
    Light(Appearance(dark = false)),
    HxktIndigo(Appearance(dark = true, kt = HxKtSkin.Indigo)),
    HxktInk(Appearance(dark = true, kt = HxKtSkin.Ink)),
    SeedDark(Appearance(dark = true, seed = HxSeedTheme.Default)),
    SeedLight(Appearance(dark = false, seed = HxSeedTheme.Default)),
    SeedNord(Appearance(dark = true, seed = HxSeedTheme.from3(HxSeedInput("#2e3440", "#eceff4", "#88c0d0")), look = HxShellLook.Wallpaper, fontSize = 13)),
}

/** 只用库里的件拼一页样张, 证明库自己能独立渲染。 */
@Composable
fun Showcase(look: Look) {
    HxTheme(look.appearance) {
        val c = Aioa.colors
        var name by remember { mutableStateOf("HX-UI-KT") }
        var on by remember { mutableStateOf(true) }
        var tab by remember { mutableStateOf("a") }
        Column(
            Modifier.fillMaxSize().background(c.page).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("HX-UI-KT 0.5.0", c.text, 22, weight = FontWeight.SemiBold)
            Text("Look: ${look.name}", c.textSecondary, 13)
            SectionTitle("按钮")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HxButton("Default", onClick = {})
                HxButton("Outline", onClick = {}, variant = HxButtonVariant.Outline)
                HxButton("Destructive", onClick = {}, variant = HxButtonVariant.Destructive)
            }
            SectionTitle("表单")
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(name, { name = it }, label = "名称", placeholder = "输入名称")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlatSwitch(on, onChange = { on = it })
                        CheckBox(on)
                    }
                    Tabs(listOf(TabItem("a", "概览"), TabItem("b", "详情"), TabItem("c", "设置")), tab, { tab = it }, Modifier.fillMaxWidth())
                }
            }
            SectionTitle("标签与状态")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("全部", selected = true) {}
                Chip("未读", selected = false) {}
                SoftTag("beta", c.accent)
                StatusTag("运行中", c.success)
            }
            KitNotice("令牌只认 HX-UI ${HxUi.VERSION}, 使用方主题经 HxTheme 的 overrides 或 seed 注入。", KitTone.Primary, title = "提示")
            SectionTitle("进度与图表")
            ProgressBar(0.62f)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Spinner()
                RingMeter(listOf(TickPart(0.45f, c.accent), TickPart(0.2f, c.success)))
                Sparkline(listOf(3f, 5f, 4f, 7f, 6f, 9f, 8f), Modifier.size(width = 160.dp, height = 48.dp))
            }
        }
    }
}
