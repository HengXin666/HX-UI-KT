package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** 桌面没有系统通知: 渠道照记 (方便同一份代码两端跑), 发送一律返回 -1。 */
internal class DesktopNotifier : HxNotifier {
    private val chans = linkedMapOf<String, HxChannel>()
    override val status get() = HxNotifyStatus.Unsupported
    override fun status(channel: String) = HxNotifyStatus.Unsupported
    override fun channels(vararg channels: HxChannel) { channels.forEach { chans[it.id] = it } }
    override fun channelList() = chans.values.toList()
    override fun deleteChannel(id: String) { chans.remove(id) }
    override fun post(notice: HxNotice) = -1
    override fun cancel(id: Int) {}
    override fun cancelGroup(group: String) {}
    override fun cancelAll() {}
    override fun activeCount() = 0
    override fun request(channel: String?) {}
    override fun openSettings(channel: String?) {}
    override fun refresh() {}
}

@Composable
actual fun rememberHxNotifier(): HxNotifier = remember { DesktopNotifier() }
