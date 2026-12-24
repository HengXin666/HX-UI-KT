// HX-UI-KT 系统通知 (#9): 渠道, 五种常用样式, 重要程度与分组, 点击跳转, 权限前置检查。
// 一处声明渠道, 一行发通知: notifier.post(HxNotice("标题", "正文", channel = "chat"))。
// 安卓走 NotificationManager (minSdk 26, 渠道必有); 桌面没有系统通知, status 恒为 Unsupported, post 返回 -1。
package com.hengxin.hxui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

/** 重要程度, 对应安卓渠道的 IMPORTANCE_*: High 会横幅弹出并响铃, Low 只进通知栏不响, Min 折叠在最底下。 */
enum class HxImportance(val label: String) {
    Min("最低"),
    Low("低"),
    Default("默认"),
    High("高"),
}

/**
 * 一条通知渠道。id 定下就别改 (用户在系统设置里对它的开关按 id 记); name / description 是用户在设置里看到的字。
 * group 给了就挂进同名渠道组 (设置里分节显示), groupName 是组的显示名, 省略时用 group。
 * 渠道创建后重要程度归用户管: 再次 [HxNotifier.channels] 只会更新名字和说明, 想改重要程度只能换 id。
 */
data class HxChannel(
    val id: String,
    val name: String,
    val importance: HxImportance = HxImportance.Default,
    val description: String = "",
    val group: String? = null,
    val groupName: String? = null,
    val badge: Boolean = true,
    val vibrate: Boolean = true,
)

/** 通知的样式。 */
sealed interface HxNoticeStyle {
    /** 普通: 标题 + 一行正文。 */
    data object Plain : HxNoticeStyle

    /** 大文本: 展开后显示全文 (正文仍是折叠时的那一行)。 */
    data class BigText(val text: String) : HxNoticeStyle

    /** 大图: 展开后显示图片, 折叠时右侧带缩略图。 */
    data class BigPicture(val image: ImageBitmap) : HxNoticeStyle

    /** 进度: value 0..1, null 是不确定进度 (来回滚的条)。没到 1 时常驻, 只在第一次响。 */
    data class Progress(val value: Float?) : HxNoticeStyle
}

/** 通知上的按钮 (最多 3 个): 点了按 route 打开应用, 规则同 [HxNotice.route]。 */
data class HxNoticeAction(val label: String, val route: String)

/**
 * 一条通知。
 * route: 点击跳转。带 "://" 的当链接 (只在本应用内解析, 如 "hxui://notify/42"); 其他字符串原样交给应用的启动页,
 *        启动页用 `intent.hxNotifyRoute()` 取出自己导航。null 时点击只打开应用。
 * group: 同组的通知收成一叠, 两条及以上时自动补一条组摘要。
 * id: 0 表示自动分配; 要更新同一条 (进度条往前走) 就把 post 返回的 id 填回来。
 * silent: 这一次不响不振 (渠道是 High 也不弹横幅)。
 */
data class HxNotice(
    val title: String,
    val text: String = "",
    val channel: String = HxNotify.DEFAULT_CHANNEL,
    val style: HxNoticeStyle = HxNoticeStyle.Plain,
    val actions: List<HxNoticeAction> = emptyList(),
    val route: String? = null,
    val group: String? = null,
    val id: Int = 0,
    val sub: String? = null,
    val silent: Boolean = false,
    val autoCancel: Boolean = true,
    val color: Color? = null,
)

/** 能不能发: 只有 Ready 时 post 才真的出现在通知栏。 */
enum class HxNotifyStatus(val title: String, val hint: String, val action: String) {
    Ready("通知已开启", "可以正常收到通知。", ""),
    NeedsPermission("通知权限未开", "安卓 13 起发通知要先授权, 点下面的按钮在系统弹窗里允许。", "允许通知"),
    AppBlocked("通知被关掉了", "应用的通知在系统设置里是关闭的, 去设置里打开 \"允许通知\"。", "打开设置"),
    ChannelBlocked("这类通知被关掉了", "这个渠道在系统设置里被关闭, 去设置里把它打开。", "打开渠道设置"),
    Unsupported("当前平台不支持", "系统通知只在安卓上可用, 桌面端不会弹出。", ""),
}

/**
 * 发通知的入口。Compose 里用 [rememberHxNotifier] 拿 (会在回到前台时自动刷新 [status], 并能弹权限窗);
 * 安卓的服务, 广播, Worker 里用 `HxNotify.of(context)`。
 */
@Stable
interface HxNotifier {
    /** 应用级状态 (不看具体渠道), 是 Compose 状态, 变了会重组。 */
    val status: HxNotifyStatus

    /** 某个渠道能不能发: 应用级不 Ready 时返回应用级状态, 否则看渠道自己有没有被关。 */
    fun status(channel: String): HxNotifyStatus

    /** 声明渠道 (幂等, 启动时调一次即可)。没声明就 post 到某渠道时按默认重要程度自动创建。 */
    fun channels(vararg channels: HxChannel)

    /** 当前已有的渠道, 重要程度是用户改过之后的实际值。 */
    fun channelList(): List<HxChannel>

    /** 删掉渠道 (系统设置里会留一条 "已删除的类别" 计数)。 */
    fun deleteChannel(id: String)

    /** 发出或更新一条通知, 返回它的 id; 没权限或渠道被关时不发, 返回 -1。 */
    fun post(notice: HxNotice): Int

    fun cancel(id: Int)

    /** 取消一组 (连同组摘要)。 */
    fun cancelGroup(group: String)

    fun cancelAll()

    /** 当前通知栏里本应用的通知条数 (不含组摘要)。 */
    fun activeCount(): Int

    /** 按当前状态去开: 能弹授权窗就弹, 弹不了 (拒过两次) 就进应用通知设置; channel 给了且被关就进渠道设置。 */
    fun request(channel: String? = null)

    /** 直接打开系统设置: channel 为 null 是应用通知页, 否则是该渠道页。 */
    fun openSettings(channel: String? = null)

    /** 重新读一次状态 (rememberHxNotifier 回到前台时会自动调)。 */
    fun refresh()
}

object HxNotify {
    /** 没指定渠道时用的默认渠道。 */
    const val DEFAULT_CHANNEL = "hxui.default"
    const val DEFAULT_CHANNEL_NAME = "通知"

    /** 启动页 Intent 里装 route 的 extra 名。 */
    const val EXTRA_ROUTE = "hxui.notify.route"
}

/** 拿一个绑在当前界面上的 [HxNotifier]: 回到前台自动刷新状态, request 能弹系统授权窗。 */
@Composable
expect fun rememberHxNotifier(): HxNotifier
