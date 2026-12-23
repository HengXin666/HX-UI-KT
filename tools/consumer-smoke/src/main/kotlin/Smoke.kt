import androidx.compose.runtime.Composable
import com.hengxin.hxui.Appearance
import com.hengxin.hxui.HxButton
import com.hengxin.hxui.HxTheme

@Composable
fun Smoke() = HxTheme(Appearance(dark = true)) { HxButton("OK", onClick = {}) }

fun main() = println("hx-ui-kt resolved")
