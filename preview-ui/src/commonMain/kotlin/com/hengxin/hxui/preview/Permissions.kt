package com.hengxin.hxui.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/**
 * 权限页 (#7): 每项一行, 行尾是实时状态, 点了真的弹系统申请窗; 永久被拒的行点了去系统设置。
 * 顶上是相机的门 (HxPermissionGate), 底下是四种状态的说明卡; 桌面没有运行时权限, 实时状态恒为已授权。
 */
@Composable
internal fun PermissionsPage(onBack: () -> Unit) {
    val toast = rememberKitToast()
    PageFrame("权限", onBack = onBack, sub = "点一行就真的申请") {
        Column(Modifier.hxAppear(0)) {
            SectionTitle("相机的门", top = 0.dp)
            val camera = rememberHxPermission(HxPermission.Camera)
            HxPermissionGate(camera) {
                KitNotice("相机已可用, 这里就是授权后才出现的内容。", KitTone.Success, title = "扫码", icon = "scan-line")
            }
        }
        Column(Modifier.hxAppear(1)) {
            SectionTitle("常用权限", top = 0.dp)
            KitRowGroup {
                HxPermission.entries.forEach { p ->
                    val state = rememberHxPermission(p) { s -> toast.show("${p.label}: ${s.label}") }
                    KitRow(
                        p.label,
                        sub = p.rationale,
                        value = state.status.label,
                        valueTone = state.status.tone,
                        lead = { GlassGlyph(p.icon) },
                        onClick = {
                            when (state.status) {
                                HxPermissionStatus.Granted -> toast.show("${p.label}已授权, 可在系统设置里收回")
                                HxPermissionStatus.PermanentlyDenied -> state.openSettings()
                                else -> state.request()
                            }
                        },
                    )
                }
            }
        }
        Column(Modifier.hxAppear(2)) {
            SectionTitle("四种状态", top = 0.dp)
            Column {
                listOf(HxPermissionStatus.NotAsked, HxPermissionStatus.Denied, HxPermissionStatus.PermanentlyDenied, HxPermissionStatus.Granted).forEachIndexed { i, s ->
                    HxPermissionPrompt(
                        hxPermissionStateOf(listOf(HxPermission.Microphone), s),
                        Modifier.padding(top = if (i == 0) 0.dp else 12.dp),
                    )
                }
            }
        }
    }
}
