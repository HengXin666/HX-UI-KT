// 预览端走势卡纵轴实测页 (HX-AIOA#2642): 静皮肤深浅各两张 (A / B) 累计型走势卡, 形状同 HX-AIOA CF 额度的 D1 行读取 (占全天额度 %),
// CI 的 stat-e2e 在模拟器上 --es hxui.demo stat 打开并截图, 看安卓上刻度字的真字形 (桌面截图测不到安卓画笔的状态)
package com.hengxin.hxui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

// 每小时累计, 占全天额度的 % (7.7k / 5M 行读到现在)
private val D1_READ = listOf(0.015f, 0.03f, 0.045f, 0.06f, 0.075f, 0.09f, 0.105f, 0.125f, 0.145f, 0.155f)

/** 走势卡纵轴实测: 静 深 / 静 浅, 各一张 A 一张 B。 */
@Composable
fun StatAxisPage() = Column(Modifier.fillMaxSize()) {
    for (dark in listOf(true, false)) HxTheme(Appearance(dark = dark), HxStillSkin) {
        Column(Modifier.weight(1f).background(Aioa.colors.background).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTrendCard(D1_READ, "0.2", label = "D1 行读取", unit = "%", layout = StatLayout.Stacked, yAxis = true)
            StatTrendCard(D1_READ, "0.2", label = "D1 行读取", unit = "%", layout = StatLayout.Backdrop, range = "今天", yAxis = true)
        }
    }
}
