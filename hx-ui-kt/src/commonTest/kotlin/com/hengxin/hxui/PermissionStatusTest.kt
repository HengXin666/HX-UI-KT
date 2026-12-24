package com.hengxin.hxui

import com.hengxin.hxui.HxPermissionStatus.Denied
import com.hengxin.hxui.HxPermissionStatus.Granted
import com.hengxin.hxui.HxPermissionStatus.NotAsked
import com.hengxin.hxui.HxPermissionStatus.PermanentlyDenied
import kotlin.test.Test
import kotlin.test.assertEquals

class PermissionStatusTest {
    @Test
    fun singlePermission() {
        // 授予了就是已授权, 不看问没问过
        assertEquals(Granted, hxPermissionStatus(granted = true, asked = false, rationale = false))
        assertEquals(Granted, hxPermissionStatus(granted = true, asked = true, rationale = true))
        // 没问过: 未询问 (首次申请前系统也不建议说明)
        assertEquals(NotAsked, hxPermissionStatus(granted = false, asked = false, rationale = false))
        // 拒过一次: 系统建议说明, 还能再弹
        assertEquals(Denied, hxPermissionStatus(granted = false, asked = true, rationale = true))
        // 拒过且系统不再建议说明: 永久被拒, 只能去设置
        assertEquals(PermanentlyDenied, hxPermissionStatus(granted = false, asked = true, rationale = false))
    }

    @Test
    fun groupTakesTheMostUrgent() {
        assertEquals(Granted, listOf(Granted, Granted).combined())
        assertEquals(NotAsked, listOf(Granted, NotAsked).combined())
        assertEquals(Denied, listOf(NotAsked, Denied, Granted).combined())
        assertEquals(PermanentlyDenied, listOf(Denied, PermanentlyDenied, NotAsked).combined())
    }

    @Test
    fun fixedStateCallsBack() {
        var asked = 0
        var settings = 0
        val s = hxPermissionStateOf(listOf(HxPermission.Camera), PermanentlyDenied, onRequest = { asked++ }, onOpenSettings = { settings++ })
        s.request()
        s.openSettings()
        assertEquals(1 to 1, asked to settings)
        assertEquals(PermanentlyDenied, s.status)
    }
}
