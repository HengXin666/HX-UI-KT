// HX-UI: Dialog / Sheet。弹窗与抽屉唯一入口 (#535 #536, docs/design/ui-spec/patterns/overlay-nav.md), 与 Web KitOverlay 同义。
package com.hengxin.hxui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * 居中对话框, 底部弹层, 或升起的弹层; Web 的 drawer 在手机上就是底部弹层。
 * Sheet 是琉璃抽屉 (材质面, 胶囊把手); Rise 是聊天新稿 (v5) 的弹层: 实底面色, 顶角 36 底角 46, 遮罩盖满整窗含状态栏, 画法同 [HxRiseSheet]。
 */
enum class KitOverlayKind { Dialog, Sheet, Rise }

/**
 * 叠加层: 返回键, 点遮罩, 下滑 (弹层) 都关, 关闭先放退场动画再调 onClose。
 * xOnly 只给误触代价高的流程 (#534 接入 Agent): 返回键与遮罩都不关 (Rise 也不能下拉关), 只能点内容里的关闭。
 * skin 给出时整层 (面, 遮罩, 内容) 换成这套皮, 如静皮 [HxStillSkin]; 不给就用调用处的主题。
 *
 * 以下只对 Rise 起作用:
 * - top: 弹层顶边在状态栏下多远, 默认 [SheetMetrics.THREAD_TOP] (线程弹层); null 时按内容高贴底 (在干活)
 * - anchor: 触发它的行或岛挂了 [riseFrom] 时从那块长出来, 否则从下升起
 * - handle: 画抓手 (新稿的 36x4 填充色短条)
 */
@Composable
fun KitOverlay(
    onClose: () -> Unit,
    kind: KitOverlayKind = KitOverlayKind.Dialog,
    modifier: Modifier = Modifier,
    xOnly: Boolean = false,
    skin: HxSkin? = null,
    top: Dp? = SheetMetrics.THREAD_TOP,
    anchor: HxRiseAnchor? = null,
    handle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        when (kind) {
            KitOverlayKind.Dialog -> GlassDialog(onClose, modifier, dismissible = !xOnly, content = content)
            KitOverlayKind.Sheet -> Sheet(onClose, modifier, content = content)
            KitOverlayKind.Rise -> RiseOverlay(onClose, modifier, xOnly, top, anchor, handle, content)
        }
    }
    if (skin != null) HxSkinScope(skin, body) else body()
}

/** 这一块改用另一套皮 (亮暗跟当前主题): 令牌的色换成 skin 的那一面, 其余 (圆角, 字号, 材质) 不变 */
@Composable
fun HxSkinScope(skin: HxSkin, content: @Composable () -> Unit) {
    val t = Aioa.tokens
    val tokens = remember(t, skin) { t.copy(colors = if (t.dark) skin.dark else skin.light) }
    CompositionLocalProvider(LocalSkin provides skin, LocalTokens provides tokens, content = content)
}

/** Rise 的窗口: 铺满整屏 (安卓 edge-to-edge, 遮罩盖住状态栏), 里面是 [HxRiseSheet] 那一层; 关时先收起, 放完再调 onClose */
@Composable
private fun RiseOverlay(
    onClose: () -> Unit,
    modifier: Modifier,
    xOnly: Boolean,
    top: Dp?,
    anchor: HxRiseAnchor?,
    handle: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by remember { mutableStateOf(true) }
    val dismiss: () -> Unit = { open = false }
    Dialog({ if (!xOnly) dismiss() }, riseWindowProperties(dismissible = !xOnly)) {
        RiseWindowSetup()
        val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        OverlayContent {
            RiseSheetLayer(open, dismiss, onClose, modifier, anchor, top?.let { bar + it }, HANDOFF_RADIUS, handle, dismissible = !xOnly, content = content)
        }
    }
}

/** Rise 窗口的属性: 不用平台默认宽, 不让平台留系统栏, 没有平台遮罩 (遮罩由层自己画) */
internal expect fun riseWindowProperties(dismissible: Boolean): DialogProperties

/** 在 Rise 窗口里调一次: 安卓把窗口摆到状态栏与刘海下面, 去掉系统的暗化; 桌面什么都不做 */
@Composable
internal expect fun RiseWindowSetup()
