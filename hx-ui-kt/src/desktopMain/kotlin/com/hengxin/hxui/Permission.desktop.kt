package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** 桌面端没有运行时权限: 恒为已授权, 申请直接回调已授权, openSettings 不做事。 */
@Composable
actual fun rememberHxPermissions(permissions: List<HxPermission>, onResult: (HxPermissionStatus) -> Unit): HxPermissionState {
    val callback by rememberUpdatedState(onResult)
    return remember(permissions) {
        hxPermissionStateOf(permissions, HxPermissionStatus.Granted, onRequest = { callback(HxPermissionStatus.Granted) })
    }
}
