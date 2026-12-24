// 通知权限的前置检查与引导: 没开时一张提示卡说清原因, 一个按钮去开; 开了就什么都不画。
package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 通知前置检查。放在要发通知的页面顶上: Ready 时不占位, 否则画一张提示条 (原因 + 去开启)。
 * channel 给了就连那个渠道一起查 (渠道被关时按钮直达渠道设置)。Unsupported 时 showUnsupported 为真才画。
 */
@Composable
fun HxNotifyGate(
    notifier: HxNotifier,
    modifier: Modifier = Modifier,
    channel: String? = null,
    showUnsupported: Boolean = false,
) {
    val s = if (channel == null) notifier.status else notifier.status(channel).also { notifier.status }
    if (s == HxNotifyStatus.Ready) return
    if (s == HxNotifyStatus.Unsupported && !showUnsupported) return
    val tone = if (s == HxNotifyStatus.Unsupported) KitTone.Muted else KitTone.Warning
    KitNotice(
        s.hint,
        tone,
        modifier,
        title = s.title,
        icon = "bell-off",
        action = s.action.takeIf { it.isNotEmpty() }?.let { label ->
            { HxButton(label, onClick = { notifier.request(channel) }, size = HxButtonSize.Sm, icon = "bell") }
        },
    )
}

/** 发之前先查: Ready 就发并返回 id; 不 Ready 就去开 (弹窗或进设置), 返回 -1。适合按钮点击里直接用。 */
fun HxNotifier.postOrAsk(notice: HxNotice): Int {
    if (status(notice.channel) == HxNotifyStatus.Ready) return post(notice)
    if (status(notice.channel) != HxNotifyStatus.Unsupported) request(notice.channel)
    return -1
}
