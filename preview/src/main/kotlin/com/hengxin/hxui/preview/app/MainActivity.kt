package com.hengxin.hxui.preview.app

import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.hengxin.hxui.preview.Look
import com.hengxin.hxui.preview.PreviewApp
import com.hengxin.hxui.preview.PreviewState
import com.hengxin.hxui.preview.Route

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 系统关了动画 (开发者选项把动画时长设为 0) 时, 预览端也落到终态
        val systemStill = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        setContent {
            // 实测脚本用 --es open permissions 直接进权限页
            val start = if (intent.getStringExtra("open") == "permissions") listOf(Route.Home, Route.Permissions) else listOf(Route.Home)
            val state = remember { PreviewState(start).also { it.still = systemStill } }
            BackHandler(enabled = state.canPop) { state.pop() }
            LaunchedEffect(state.look) {
                val style = if (state.look == Look.Light) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(style, style)
            }
            PreviewApp(state)
        }
    }
}
