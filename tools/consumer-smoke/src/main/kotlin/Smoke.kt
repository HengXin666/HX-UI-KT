import androidx.compose.runtime.Composable
import com.hengxin.hxui.Appearance
import com.hengxin.hxui.HxButton
import com.hengxin.hxui.HxNotice
import com.hengxin.hxui.HxNotifyGate
import com.hengxin.hxui.HxPermission
import com.hengxin.hxui.HxPermissionGate
import com.hengxin.hxui.HxTheme
import com.hengxin.hxui.KitCrop
import com.hengxin.hxui.KitImageSource
import com.hengxin.hxui.KitPickOptions
import com.hengxin.hxui.postOrAsk
import com.hengxin.hxui.rememberHxNotifier
import com.hengxin.hxui.rememberHxPermission

@Composable
fun Smoke() = HxTheme(Appearance(dark = true)) {
    HxPermissionGate(rememberHxPermission(HxPermission.Camera)) { HxButton("OK", onClick = {}) }
    // 0.3.0 起的系统通知也要能从发布物解析
    val n = rememberHxNotifier()
    HxNotifyGate(n)
    HxButton("发通知", onClick = { n.postOrAsk(HxNotice("smoke")) })
}

// 0.4.0 起的动图头像: 选图选项与平台的逐帧裁 (默认 null) 也要能从发布物解析
val gifAvatar = KitPickOptions(KitCrop.Avatar, animated = true)
fun animatedOf(s: KitImageSource) = s::cropAnimated

fun main() = println("hx-ui-kt resolved")
