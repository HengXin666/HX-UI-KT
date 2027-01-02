package com.hengxin.hxui.preview.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import com.hengxin.hxui.HxNotify
import com.hengxin.hxui.hxNotifyRoute
import com.hengxin.hxui.of
import com.hengxin.hxui.preview.Look
import com.hengxin.hxui.preview.NotifyDemo
import com.hengxin.hxui.preview.PreviewApp
import com.hengxin.hxui.preview.PreviewState
import com.hengxin.hxui.preview.Route

class MainActivity : ComponentActivity() {
    private lateinit var state: PreviewState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 实测脚本用 --es open permissions 直接进权限页
        val start = if (intent.getStringExtra("open") == "permissions") listOf(Route.Home, Route.Permissions) else listOf(Route.Home)
        state = PreviewState(start)
        // 系统关了动画 (开发者选项把动画时长设为 0) 时, 预览端也落到终态
        state.still = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        handle(intent)
        setContent {
            BackHandler(enabled = state.canPop) { state.pop() }
            LaunchedEffect(state.look) {
                val style = if (state.look == Look.Light) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(style, style)
            }
            PreviewApp(state)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent) {
        // 点通知回来 (#9): 停在通知页并显示路由
        i.hxNotifyRoute()?.let { state.arrive(it); return }
        // 通知实测用: --es hxui.demo all 一次发出全部样张; plain 只发一条普通通知 (点击跳转实测用); --es hxui.demo page 只打开通知页; stat 打开走势卡纵轴实测页 (HX-AIOA#2642)
        when (i.getStringExtra("hxui.demo")) {
            "all" -> { NotifyDemo.everything(HxNotify.of(this)); if (state.top != Route.Notify) state.push(Route.Notify) }
            "plain" -> { HxNotify.of(this).let { NotifyDemo.setup(it); NotifyDemo.plain(it) }; if (state.top != Route.Notify) state.push(Route.Notify) }
            "page" -> if (state.top != Route.Notify) state.push(Route.Notify)
            "stat" -> if (state.top != Route.StatAxis) state.push(Route.StatAxis)
        }
    }
}
