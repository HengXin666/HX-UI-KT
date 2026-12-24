package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 权限说明与引导卡 (#7), 用库里的 [KitNotice] 拼: 未询问给申请前说明 + "去授权"; 被拒给 "再试一次";
 * 永久被拒给 "去系统设置打开" 的引导; 已授权给一条成功提示。rationale 不给时用每项自带的默认说明。
 */
@Composable
fun HxPermissionPrompt(state: HxPermissionState, modifier: Modifier = Modifier, rationale: String? = null) {
    val name = state.permissions.joinToString("、") { it.label }
    val why = rationale ?: state.permissions.joinToString("") { it.rationale }
    val icon = state.permissions.singleOrNull()?.icon
    val status = state.status
    val (title, text, button) = when (status) {
        HxPermissionStatus.NotAsked -> Triple("需要${name}权限", why, "去授权")
        HxPermissionStatus.Denied -> Triple("${name}权限被拒", "$why 可以再申请一次。", "再试一次")
        HxPermissionStatus.PermanentlyDenied -> Triple("${name}权限已关闭", "系统不会再弹出申请, 请到系统设置里打开${name}权限, 回来后自动生效。", "去设置")
        HxPermissionStatus.Granted -> Triple("已获得${name}权限", why, null)
    }
    KitNotice(
        text = text,
        tone = status.tone.takeUnless { it == KitTone.Muted } ?: KitTone.Primary,
        modifier = modifier,
        title = title,
        icon = icon,
        action = button?.let { label ->
            {
                HxButton(
                    label,
                    onClick = if (status == HxPermissionStatus.PermanentlyDenied) state::openSettings else state::request,
                    variant = if (status == HxPermissionStatus.NotAsked) HxButtonVariant.Default else HxButtonVariant.Secondary,
                    size = HxButtonSize.Sm,
                    icon = if (status == HxPermissionStatus.PermanentlyDenied) "settings" else null,
                )
            }
        },
    )
}

/** 有权限才画 content, 否则画 [HxPermissionPrompt]; 授权后 (含从设置回来) 自动切到 content。 */
@Composable
fun HxPermissionGate(
    state: HxPermissionState,
    modifier: Modifier = Modifier,
    rationale: String? = null,
    content: @Composable () -> Unit,
) {
    if (state.status.granted) content() else HxPermissionPrompt(state, modifier, rationale)
}
