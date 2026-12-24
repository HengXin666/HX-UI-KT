package com.hengxin.hxui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** 本机系统版本下, 一项权限要申请的清单权限; 空表示没有运行时权限 (安卓 13 以下的通知)。 */
internal fun HxPermission.manifestNames(sdk: Int = Build.VERSION.SDK_INT): List<String> = when (this) {
    HxPermission.Notifications -> if (sdk >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()
    HxPermission.Camera -> listOf(Manifest.permission.CAMERA)
    HxPermission.Photos -> when {
        sdk >= 34 -> listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        sdk >= 33 -> listOf(Manifest.permission.READ_MEDIA_IMAGES)
        else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
    HxPermission.Location -> listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    HxPermission.Microphone -> listOf(Manifest.permission.RECORD_AUDIO)
    HxPermission.Contacts -> listOf(Manifest.permission.READ_CONTACTS)
    HxPermission.Calendar -> listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
}

/** 给了其中一个就算有: 定位的粗略, 相册的 "部分照片" (安卓 14) 都算已授权; 其余要全部授予。 */
private fun HxPermission.anyOfIsEnough(): Boolean = this == HxPermission.Location || this == HxPermission.Photos

private const val PREFS = "hx_ui_kt_permissions"

private class AndroidPermissionState(
    private val context: Context,
    override val permissions: List<HxPermission>,
) : HxPermissionState {
    private val activity: Activity? = context.findActivity()
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var launcher: ManagedActivityResultLauncher<Array<String>, Map<String, Boolean>>? = null

    override var status by mutableStateOf(compute())
        private set

    private fun names(): List<String> = permissions.flatMap { it.manifestNames() }.distinct()

    private fun has(name: String) = ContextCompat.checkSelfPermission(context, name) == PackageManager.PERMISSION_GRANTED

    private fun statusOf(p: HxPermission): HxPermissionStatus {
        val names = p.manifestNames()
        val granted = when {
            p == HxPermission.Notifications -> NotificationManagerCompat.from(context).areNotificationsEnabled()
            p.anyOfIsEnough() -> names.any(::has)
            else -> names.all(::has)
        }
        // 安卓 13 以下的通知没有系统弹窗, 被关了只能去设置
        if (names.isEmpty()) return if (granted) HxPermissionStatus.Granted else HxPermissionStatus.PermanentlyDenied
        val asked = names.any { prefs.getBoolean(it, false) }
        val rationale = activity != null && names.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        return hxPermissionStatus(granted, asked, rationale)
    }

    private fun compute(): HxPermissionStatus = permissions.map(::statusOf).combined()

    override fun refresh() { status = compute() }

    override fun request() {
        val pending = names().filterNot(::has)
        when {
            status == HxPermissionStatus.PermanentlyDenied -> openSettings()
            pending.isEmpty() -> if (status.granted) Unit else openSettings()
            else -> launcher?.launch(pending.toTypedArray())
        }
    }

    fun onResult(asked: Collection<String>) {
        prefs.edit().apply { asked.forEach { putBoolean(it, true) } }.apply()
        refresh()
    }

    override fun openSettings() {
        val pkg = context.packageName
        val intent = if (permissions == listOf(HxPermission.Notifications)) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null))
        }
        if (activity == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        (activity ?: context).startActivity(intent)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun rememberHxPermissions(permissions: List<HxPermission>, onResult: (HxPermissionStatus) -> Unit): HxPermissionState {
    val context = LocalContext.current
    val state = remember(context, permissions) { AndroidPermissionState(context, permissions) }
    val callback by rememberUpdatedState(onResult)
    state.launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        state.onResult(result.keys)
        callback(state.status)
    }
    // 回到前台 (含从系统设置回来) 重查, 设置里改的立刻生效
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, state) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) state.refresh() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return state
}
