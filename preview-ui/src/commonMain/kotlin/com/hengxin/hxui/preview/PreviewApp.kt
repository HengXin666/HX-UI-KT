package com.hengxin.hxui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hengxin.hxui.*

/** 预览端能切的外观: HX-UI-KT 两档品牌色 (规范只做深色), HX-UI 本身的暗与亮, HX-UI 2.33 的 seed 皮肤 (默认 seed), 静皮肤的暗与亮, 再加聊天页用的静 (在静皮肤上把标记色换成朱色)。 */
enum class Look(val label: String, val appearance: Appearance, val skin: HxSkin = HxUiSkin) {
    Ink("Ink", Appearance(dark = true, kt = HxKtSkin.Ink)),
    Indigo("Indigo", Appearance(dark = true, kt = HxKtSkin.Indigo)),
    Dark("HX-UI 暗", Appearance(dark = true)),
    Light("HX-UI 亮", Appearance(dark = false)),
    Seed("Seed", Appearance(dark = true, seed = HxSeedTheme.Default)),
    Still("静 暗", Appearance(dark = true), HxStillSkin),
    StillLight("静 亮", Appearance(dark = false), HxStillSkin),
    ChatStill("聊天 静", Appearance(dark = true), ChatBoardSkin),
    ChatStillLight("聊天 静 亮", Appearance(dark = false), ChatBoardSkin),
}

/** 一屏界面。深度决定 KitPages 推入还是返回。 */
sealed class Route(override val depth: Int) : KitDepth {
    data object Home : Route(0)
    data object Components : Route(1)
    data class Category(val group: Group) : Route(2)
    data object Tokens : Route(1)
    data object Motion : Route(1)
    data object Permissions : Route(1)
    data object About : Route(1)
    data object Notify : Route(1)
    data object StatAxis : Route(1)
    data object Settings : Route(1)
    data class Board(val board: StillBoard) : Route(3)
    data object Chat : Route(1)
    data class ChatScene(val scene: Scene) : Route(2)
}

/** 导航栈与外观开关; 安卓壳把系统返回接到 [pop]。 */
class PreviewState(start: List<Route> = listOf(Route.Home), look: Look = Look.Ink, hxLook: HxLook = HxLook()) {
    var stack by mutableStateOf(start)
        private set
    var look by mutableStateOf(look)
    var still by mutableStateOf(false)

    /** 用户外观 (字体, 线条风格, 线条颜色, 数字卡布局), 设置页改它, 整个预览端跟着换。 */
    var hxLook by mutableStateOf(hxLook)
    /** 聊天与协作页自己的外观: 默认新稿 静, null 跟随首页外观。 */
    var chatLook by mutableStateOf<Look?>(Look.ChatStill)
    val top: Route get() = stack.last()
    val canPop: Boolean get() = stack.size > 1
    fun push(r: Route) { stack = stack + r }
    fun pop() { if (canPop) stack = stack.dropLast(1) }

    /** 从系统通知点进来时带的路由 (安卓壳写入), 通知页顶上显示。 */
    var arrived by mutableStateOf<String?>(null)

    /** 通知点击回来: 记下路由并停在通知页。 */
    fun arrive(route: String) {
        arrived = route
        stack = listOf(Route.Home, Route.Notify)
    }
}

@Composable
fun PreviewApp(state: PreviewState = remember { PreviewState() }) {
    HxTheme(state.look.appearance.copy(hxLook = state.hxLook), state.look.skin) {
        CompositionLocalProvider(LocalReduceMotion provides state.still) {
            Box(Modifier.fillMaxSize().background(Aioa.colors.page).windowInsetsPadding(WindowInsets.safeDrawing)) {
                KitPages(state.top, Modifier.fillMaxSize()) { route ->
                    when (route) {
                        Route.Home -> HomePage(state)
                        Route.Components -> ComponentsPage(state)
                        is Route.Category -> CategoryPage(route.group, state::pop) { b -> state.push(Route.Board(b)) }
                        Route.Tokens -> TokensPage(state::pop)
                        Route.Motion -> MotionPage(state::pop)
                        Route.Permissions -> PermissionsPage(state::pop)
                        Route.About -> AboutPage(state::pop)
                        Route.Notify -> NotifyPage(state)
                        Route.StatAxis -> StatAxisPage()
                        Route.Settings -> LookSettingsPage(state)
                        is Route.Board -> StillBoardPage(route.board, state::pop)
                        Route.Chat -> ChatLook(state) { ChatPage(state) }
                        is Route.ChatScene -> ChatLook(state) { ChatScenePage(route.scene, state::pop) }
                    }
                }
                KitToastHost()
            }
        }
    }
}

@Composable
private fun HomePage(state: PreviewState) {
    val c = Aioa.colors
    PageFrame("HX-UI-KT", onBack = null, sub = "v0.5.0 预览", gap = 24.dp) {
        Column(Modifier.hxAppear(0).padding(top = 8.dp)) {
            Text("组件, 令牌, 动效", c.text, 28, weight = FontWeight.SemiBold, maxLines = 2)
            Text("HX-UI 的 Compose 实现, 令牌锁定 HX-UI ${HxUi.VERSION}。点开每一项都能上手摸。", c.textSecondary, 15, maxLines = 3)
            HxButton("开始体验", onClick = { state.push(Route.Components) }, modifier = Modifier.padding(top = 16.dp), icon = "play")
        }
        KitStats(
            listOf(KitStat("${Group.entries.size}", "组件分类"), KitStat("${Group.entries.sumOf { it.count }}", "库件"), KitStat("6", "弹簧档")),
            Modifier.hxAppear(1),
        )
        Column(Modifier.hxAppear(2)) {
            SectionTitle("外观", top = 0.dp)
            Tabs(Look.entries.filter { it.skin == HxUiSkin }.map { TabItem(it.name, it.label) }, state.look.name, { id -> state.look = Look.valueOf(id) }, Modifier.fillMaxWidth())
            KitRowGroup(Modifier.padding(top = 12.dp)) {
                KitRow("减弱动态效果", sub = "打开后所有动效直接落到终态", end = { FlatSwitch(state.still, onChange = { state.still = it }) }, onClick = { state.still = !state.still })
            }
        }
        Column(Modifier.hxAppear(3)) {
            SectionTitle("浏览", top = 0.dp)
            KitRowGroup {
                Entry("puzzle", "组件", "按钮, 表单, 列表, 浮层, 图表 …", "${Group.entries.size} 类") { state.push(Route.Components) }
                Entry("palette", "令牌", "颜色, 圆角, 字号, 间距", null) { state.push(Route.Tokens) }
                Entry("activity", "动效", "六档弹簧, 淡入, 按下, 转场", null) { state.push(Route.Motion) }
                Entry("shield-check", "权限", "申请, 状态, 被拒引导, 跳设置", "${HxPermission.entries.size} 项") { state.push(Route.Permissions) }
                Entry("bell", "通知", "渠道, 五种样式, 分组, 跳转, 权限引导", null) { state.push(Route.Notify) }
                Entry("sliders-horizontal", "外观设置", "字体, 线条风格, 线条颜色, 数字卡布局", state.hxLook.font.label) { state.push(Route.Settings) }
                Entry("messages-square", "聊天与协作", "回答排法, 步骤行, 交接, 证据链, 决策卡, 升起弹层", "${Scene.entries.size} 屏") { state.push(Route.Chat) }
                Entry("file-text", "关于", "引用方式与版本", null) { state.push(Route.About) }
            }
        }
    }
}

@Composable
internal fun Entry(icon: String, title: String, sub: String, value: String?, onClick: () -> Unit) {
    KitRow(title, sub = sub, value = value, lead = { GlassGlyph(icon) }, end = { MetaChevron() }, onClick = onClick)
}

@Composable
private fun ComponentsPage(state: PreviewState) {
    PageFrame("组件", onBack = state::pop, sub = "${Group.entries.sumOf { it.count }} 件, 都能点") {
        KitRowGroup(Modifier.hxAppear(0)) {
            Group.entries.forEach { g -> Entry(g.icon, g.title, g.sub, "${g.count}") { state.push(Route.Category(g)) } }
        }
    }
}

/** 外观设置: 库里现成的 HxLookSettings 一段, 改了整个预览端实时换 (App 的设置页同样直接放它)。 */
@Composable
private fun LookSettingsPage(state: PreviewState) {
    PageFrame("外观设置", onBack = state::pop, sub = "HxLookSettings · 实时生效") {
        HxLookSettings(state.hxLook, { state.hxLook = it }, Modifier.hxAppear(0))
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    val c = Aioa.colors
    PageFrame("关于", onBack = onBack) {
        KitFacts(
            listOf(
                KitFact("库", "io.github.hengxin666:hx-ui-kt:0.5.0"),
                KitFact("令牌", "HX-UI ${HxUi.VERSION} · ${HxUi.SKIN}"),
                KitFact("目标", "Android 8.0+ / 桌面 JVM"),
                KitFact("许可", "Apache-2.0"),
            ),
            Modifier.hxAppear(0),
        )
        SectionTitle("引用")
        CodeBlock(
            """
            // settings.gradle.kts
            maven("https://hengxin666.github.io/HX-UI-KT/maven")

            // build.gradle.kts
            implementation("io.github.hengxin666:hx-ui-kt:0.5.0")

            HxTheme(Appearance(dark = true, kt = HxKtSkin.Ink)) {
                HxButton("OK", onClick = {})
            }
            """.trimIndent(),
            Modifier.hxAppear(1),
            title = "Kotlin",
            language = "kotlin",
        )
        Row(Modifier.hxAppear(2)) { Text("本预览端的页面也只用库里的件拼成。", c.textSecondary, 13, maxLines = 2) }
    }
}
