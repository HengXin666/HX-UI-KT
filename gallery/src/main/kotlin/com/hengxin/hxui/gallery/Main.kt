package com.hengxin.hxui.gallery

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/** 桌面画廊: 四种主题并排。 */
fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "HX-UI-KT Gallery", state = rememberWindowState(size = DpSize(1680.dp, 960.dp))) {
        Row { for (look in Look.entries) androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { Showcase(look) } }
    }
}
