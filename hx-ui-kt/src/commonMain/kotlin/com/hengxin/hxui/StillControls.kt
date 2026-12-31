// HX-UI: 无对应件。静的三个控件: 下划线页签 (新稿 seg2), 胶囊分段 (sseg), 胶囊按钮 (主 = 主字色实心, 次 = 次面)
package com.hengxin.hxui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 下划线页签: 15sp, 没选中三级字, 选中主字色 + 2dp 主字色下划线 (压在底部发丝线上, 字下共 12dp); 颜色变化走 [HxMotion.color]。 */
@Composable
fun <T> LineTabs(items: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    Column(modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            items.forEach { item ->
                val on = item == selected
                val fg by animateColorAsState(if (on) c.text else c.textTertiary, hxSpec(HxMotion.color()), label = "tab")
                Column(
                    Modifier.width(IntrinsicSize.Max).clickable(remember { MutableInteractionSource() }, null) { onPick(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    StillText(label(item), fg, StillType.TITLE, Modifier.padding(top = 4.dp, bottom = 10.dp), weight = FontWeight.Medium)
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) c.text else c.text.copy(alpha = 0f)))
                }
            }
        }
        HairLine()
    }
}

/** 胶囊分段: 页底色圆角 10 的槽, 选中的一格是空轨色实底 (主字), 其余次字; 13sp。 */
@Composable
fun <T> StillSegment(items: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Aioa.colors
    val st = stillInk()
    Row(modifier.clip(RoundedCornerShape(10.dp)).background(c.background).padding(3.dp)) {
        items.forEach { item ->
            val on = item == selected
            val bg by animateColorAsState(if (on) st.track else st.track.copy(alpha = 0f), hxSpec(HxMotion.color()), label = "seg")
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(bg).clickable(remember { MutableInteractionSource() }, null) { onPick(item) }.padding(horizontal = 12.dp, vertical = 7.dp),
            ) { StillText(label(item), if (on) c.text else c.textSecondary, 13f, weight = FontWeight.Medium) }
        }
    }
}

/** 胶囊按钮: 48dp 高, 圆头; primary 是主字色实心 (页底色字), 否则次面底主字; 按下缩放走 [hxPress]。 */
@Composable
fun CapsuleButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val c = Aioa.colors
    val src = remember { MutableInteractionSource() }
    Box(
        modifier.height(48.dp).hxPress(src).clip(RoundedCornerShape(24.dp)).background(if (primary) c.text else c.surfaceAlt)
            .clickable(src, null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { StillText(text, if (primary) c.background else c.text, StillType.TITLE, weight = FontWeight.SemiBold) }
}
