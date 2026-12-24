package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * 常用运行时权限 (#7)。每项自带中文名, 图标与默认说明; 安卓上对应哪几个清单权限由库按系统版本决定,
 * 使用方只在自己的清单里声明, 库的清单不声明任何权限。
 */
enum class HxPermission(val label: String, val icon: String, val rationale: String) {
    Notifications("通知", "bell", "打开通知才能及时收到消息和提醒。"),
    Camera("相机", "camera", "拍照, 扫码和视频通话需要用到相机。"),
    Photos("相册", "image", "选择和发送图片需要读取相册。"),
    Location("定位", "compass", "附近内容和位置分享需要知道你的位置。"),
    Microphone("麦克风", "mic", "语音输入, 录音和通话需要用到麦克风。"),
    Contacts("通讯录", "users", "查找认识的人需要读取通讯录。"),
    Calendar("日历", "calendar-days", "把日程写进日历需要日历权限。"),
}

/**
 * 一项 (或一组) 权限的状态。
 * NotAsked: 还没申请过; Denied: 被拒, 还能再弹系统窗; PermanentlyDenied: 系统不再弹窗, 只能去设置里打开。
 */
enum class HxPermissionStatus {
    NotAsked, Granted, Denied, PermanentlyDenied;

    val granted: Boolean get() = this == Granted
}

/**
 * 单个清单权限的判定, 两端共用的纯逻辑: 授予了就是已授权; 没问过是未询问;
 * 问过且系统仍建议说明 (shouldShowRequestPermissionRationale) 是被拒; 问过且不再建议说明是永久被拒。
 */
fun hxPermissionStatus(granted: Boolean, asked: Boolean, rationale: Boolean): HxPermissionStatus = when {
    granted -> HxPermissionStatus.Granted
    !asked -> HxPermissionStatus.NotAsked
    rationale -> HxPermissionStatus.Denied
    else -> HxPermissionStatus.PermanentlyDenied
}

/** 一组权限合成一个状态: 全部授权才算已授权, 否则取最需要处理的那项 (永久被拒 > 被拒 > 未询问)。 */
fun Iterable<HxPermissionStatus>.combined(): HxPermissionStatus = when {
    all { it.granted } -> HxPermissionStatus.Granted
    any { it == HxPermissionStatus.PermanentlyDenied } -> HxPermissionStatus.PermanentlyDenied
    any { it == HxPermissionStatus.Denied } -> HxPermissionStatus.Denied
    else -> HxPermissionStatus.NotAsked
}

/**
 * [rememberHxPermission] 返回的状态对象。status 可观察, 回到前台 (含从系统设置回来) 自动重查。
 * request 弹系统申请窗; 永久被拒时系统不再弹窗, 改调 openSettings 打开本应用设置 (通知打开通知设置)。
 */
@Stable
interface HxPermissionState {
    val permissions: List<HxPermission>
    val status: HxPermissionStatus
    fun request()
    fun refresh()
    fun openSettings()
}

/** 多项一组申请, 一次弹系统窗; onResult 在系统窗关掉后拿到合成后的状态。桌面端恒为已授权。 */
@Composable
expect fun rememberHxPermissions(permissions: List<HxPermission>, onResult: (HxPermissionStatus) -> Unit = {}): HxPermissionState

@Composable
fun rememberHxPermission(permission: HxPermission, onResult: (HxPermissionStatus) -> Unit = {}): HxPermissionState =
    rememberHxPermissions(listOf(permission), onResult)

/** 固定状态, 给预览, 截图和测试用; request / openSettings 走传入的回调。 */
fun hxPermissionStateOf(
    permissions: List<HxPermission>,
    status: HxPermissionStatus,
    onRequest: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
): HxPermissionState = object : HxPermissionState {
    override val permissions = permissions
    override val status = status
    override fun request() = onRequest()
    override fun refresh() = Unit
    override fun openSettings() = onOpenSettings()
}

/** 状态的中文短名, 行尾和标签用。 */
val HxPermissionStatus.label: String
    get() = when (this) {
        HxPermissionStatus.NotAsked -> "未询问"
        HxPermissionStatus.Granted -> "已授权"
        HxPermissionStatus.Denied -> "被拒"
        HxPermissionStatus.PermanentlyDenied -> "永久被拒"
    }

/** 状态对应的语气色: 已授权成功色, 被拒警告色, 永久被拒危险色, 未询问中性。 */
val HxPermissionStatus.tone: KitTone
    get() = when (this) {
        HxPermissionStatus.NotAsked -> KitTone.Muted
        HxPermissionStatus.Granted -> KitTone.Success
        HxPermissionStatus.Denied -> KitTone.Warning
        HxPermissionStatus.PermanentlyDenied -> KitTone.Danger
    }
