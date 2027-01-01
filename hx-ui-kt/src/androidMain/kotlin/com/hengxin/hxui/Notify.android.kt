package com.hengxin.hxui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.atomic.AtomicInteger

/** 启动页从通知点进来时带的 route (见 [HxNotice.route]); 不是从通知来的返回 null。 */
fun Intent.hxNotifyRoute(): String? = getStringExtra(HxNotify.EXTRA_ROUTE) ?: data?.takeIf { hasExtra(HxNotify.EXTRA_ROUTE + ".uri") }?.toString()

/** 服务, 广播, Worker 里拿 notifier (没有界面, request 只能进设置)。 */
fun HxNotify.of(context: Context): HxNotifier = AndroidNotifier(context.applicationContext)

/**
 * 小图标: 状态栏里那颗单色图标。默认是库自己画的铃铛; 应用有自己的单色图标就在 Application.onCreate 里设成资源 id。
 */
var HxNotify.smallIcon: Int
    get() = AndroidNotifier.iconRes
    set(v) { AndroidNotifier.iconRes = v }

internal class AndroidNotifier(private val ctx: Context) : HxNotifier {
    private val nm = ctx.getSystemService(NotificationManager::class.java)
    private val compat = NotificationManagerCompat.from(ctx)
    private var state by mutableStateOf(compute(null))
    /** 界面版本塞进来的: 通知的运行时权限 (库的权限管理, 自己判断弹窗还是进设置) 和当前 Activity。 */
    internal var permission: HxPermissionState? = null
    internal var activity: Activity? = null

    override val status get() = state

    override fun status(channel: String): HxNotifyStatus {
        val app = compute(null)
        if (app != HxNotifyStatus.Ready) return app
        val ch = nm.getNotificationChannel(channel) ?: return HxNotifyStatus.Ready
        if (ch.importance == NotificationManager.IMPORTANCE_NONE) return HxNotifyStatus.ChannelBlocked
        if (Build.VERSION.SDK_INT >= 28) ch.group?.let { g -> if (nm.getNotificationChannelGroup(g)?.isBlocked == true) return HxNotifyStatus.ChannelBlocked }
        return HxNotifyStatus.Ready
    }

    private fun compute(@Suppress("UNUSED_PARAMETER") x: Unit?): HxNotifyStatus {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return HxNotifyStatus.NeedsPermission
        }
        return if (compat.areNotificationsEnabled()) HxNotifyStatus.Ready else HxNotifyStatus.AppBlocked
    }

    override fun refresh() { state = compute(null) }

    override fun channels(vararg channels: HxChannel) {
        channels.mapNotNull { it.group }.distinct().forEach { g ->
            val name = channels.firstOrNull { it.group == g && it.groupName != null }?.groupName ?: g
            nm.createNotificationChannelGroup(NotificationChannelGroup(g, name))
        }
        channels.forEach { c ->
            nm.createNotificationChannel(
                NotificationChannel(c.id, c.name, c.importance.android()).apply {
                    description = c.description
                    group = c.group
                    setShowBadge(c.badge)
                    enableVibration(c.vibrate)
                },
            )
        }
    }

    override fun channelList(): List<HxChannel> {
        val groups = nm.notificationChannelGroups.associate { it.id to it.name.toString() }
        return nm.notificationChannels.map { c ->
            HxChannel(c.id, c.name.toString(), c.importance.hx(), c.description.orEmpty(), c.group, c.group?.let(groups::get), c.canShowBadge(), c.shouldVibrate())
        }
    }

    override fun deleteChannel(id: String) = nm.deleteNotificationChannel(id)

    @SuppressLint("MissingPermission")
    override fun post(notice: HxNotice): Int {
        if (nm.getNotificationChannel(notice.channel) == null) {
            val name = if (notice.channel == HxNotify.DEFAULT_CHANNEL) HxNotify.DEFAULT_CHANNEL_NAME else notice.channel
            channels(HxChannel(notice.channel, name))
        }
        if (status(notice.channel) != HxNotifyStatus.Ready) return -1
        val id = if (notice.id != 0) notice.id else nextId.getAndIncrement()
        val b = NotificationCompat.Builder(ctx, notice.channel)
            .setSmallIcon(icon(ctx))
            .setContentTitle(notice.title)
            .setContentText(notice.text)
            .setAutoCancel(notice.autoCancel)
            .setOnlyAlertOnce(notice.style is HxNoticeStyle.Progress)
            .setSilent(notice.silent)
            .setContentIntent(tap(notice.route, id * 8))
        notice.sub?.let(b::setSubText)
        notice.color?.let { b.setColor(it.toArgb()) }
        notice.group?.let(b::setGroup)
        when (val s = notice.style) {
            HxNoticeStyle.Plain -> Unit
            is HxNoticeStyle.BigText -> b.setStyle(NotificationCompat.BigTextStyle().bigText(s.text))
            is HxNoticeStyle.BigPicture -> {
                val bmp = s.image.asAndroidBitmap()
                b.setLargeIcon(bmp).setStyle(NotificationCompat.BigPictureStyle().bigPicture(bmp).bigLargeIcon(null as Bitmap?))
            }
            is HxNoticeStyle.Progress -> {
                val v = s.value
                if (v == null) b.setProgress(0, 0, true).setOngoing(true)
                else if (v < 1f) b.setProgress(100, (v * 100).toInt().coerceIn(0, 100), false).setOngoing(true)
                else b.setProgress(0, 0, false).setOngoing(false)
            }
        }
        notice.actions.take(3).forEachIndexed { i, a -> b.addAction(0, a.label, tap(a.route, id * 8 + 1 + i)) }
        nm.notify(id, b.build())
        sent(id, notice.group, "${notice.title}  ${notice.text}")
        notice.group?.let { summary(it, notice.channel) }
        return id
    }

    /**
     * 同组两条及以上补一条摘要 (安卓 7+ 靠它把一组收成一叠), 少于两条撤掉摘要。
     * 组员 = 系统列表里的 + 本进程刚发, 系统还没排进列表的 ([inFlight]); [gone] 是刚撤掉, 列表里可能还在的那条。
     */
    @SuppressLint("MissingPermission")
    private fun summary(group: String, channel: String, gone: Int? = null) {
        val sid = summaryId(group)
        val lines = LinkedHashMap<Int, String>()
        nm.activeNotifications.filter { it.notification.group == group && it.id != sid && it.id != gone }.forEach { sbn ->
            val ex = sbn.notification.extras
            lines[sbn.id] = "${ex.getCharSequence(NotificationCompat.EXTRA_TITLE) ?: ""}  ${ex.getCharSequence(NotificationCompat.EXTRA_TEXT) ?: ""}"
        }
        synchronized(inFlight) {
            val mine = inFlight[group]
            if (mine != null) {
                val now = SystemClock.elapsedRealtime()
                // 系统列表里已经有了 (以列表为准), 或发出太久还没出现 (被系统丢了或用户已划掉) 的不再替它算
                mine.entries.removeAll { (id, s) -> id in lines || now - s.at > IN_FLIGHT_MS }
                mine.forEach { (id, s) -> if (id != gone) lines[id] = s.line }
                if (mine.isEmpty()) inFlight.remove(group)
            }
        }
        if (lines.size < 2) { nm.cancel(sid); return }
        val inbox = NotificationCompat.InboxStyle().setSummaryText("${lines.size} 条")
        lines.values.take(5).forEach { inbox.addLine(it) }
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(icon(ctx))
            .setContentTitle("${lines.size} 条新通知")
            .setStyle(inbox)
            .setGroup(group)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setAutoCancel(true)
            .setContentIntent(tap(null, summaryId(group)))
            .build()
        nm.notify(summaryId(group), n)
    }

    private fun summaryId(group: String) = 0x48580000 or (group.hashCode() and 0xFFFF)

    private fun tap(route: String?, req: Int): PendingIntent {
        val i = if (route != null && route.contains("://")) {
            Intent(Intent.ACTION_VIEW, Uri.parse(route)).setPackage(ctx.packageName).putExtra(HxNotify.EXTRA_ROUTE + ".uri", true)
                .takeIf { it.resolveActivity(ctx.packageManager) != null } ?: launchIntent().putExtra(HxNotify.EXTRA_ROUTE, route)
        } else {
            launchIntent().also { if (route != null) it.putExtra(HxNotify.EXTRA_ROUTE, route) }
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun launchIntent(): Intent =
        ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.setPackage(ctx.packageName) ?: Intent().setPackage(ctx.packageName)

    override fun cancel(id: Int) {
        val g = nm.activeNotifications.firstOrNull { it.id == id }?.notification?.group
            ?: synchronized(inFlight) { inFlight.entries.firstOrNull { id in it.value }?.key }
        nm.cancel(id)
        sent(id, null, "")
        g?.let { summary(it, nm.activeNotifications.firstOrNull { s -> s.notification.group == it && s.id != id }?.notification?.channelId ?: HxNotify.DEFAULT_CHANNEL, gone = id) }
    }

    override fun cancelGroup(group: String) {
        val ids = nm.activeNotifications.filter { it.notification.group == group }.map { it.id }.toMutableSet()
        synchronized(inFlight) { inFlight.remove(group)?.keys?.let { ids.addAll(it) } }
        ids.add(summaryId(group))
        ids.forEach { nm.cancel(it) }
    }

    override fun cancelAll() {
        synchronized(inFlight) { inFlight.clear() }
        nm.cancelAll()
    }

    override fun activeCount() = nm.activeNotifications.count { it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY == 0 }

    override fun request(channel: String?) {
        refresh()
        val s = if (channel != null) status(channel) else state
        when (s) {
            // 交给权限管理 (HxPermission.Notifications): 还能弹系统窗就弹, 拒过两次后进设置; 没有界面时直接进设置
            HxNotifyStatus.NeedsPermission -> permission?.request() ?: openSettings(null)
            HxNotifyStatus.AppBlocked -> openSettings(null)
            HxNotifyStatus.ChannelBlocked -> openSettings(channel)
            else -> Unit
        }
    }

    override fun openSettings(channel: String?) {
        val i = if (channel == null) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        } else {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).putExtra(Settings.EXTRA_CHANNEL_ID, channel)
        }
        val host = activity
        if (host != null) host.startActivity(i) else ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        private val nextId = AtomicInteger(1000)
        internal var iconRes = 0
        private var bell: IconCompat? = null

        fun icon(ctx: Context): IconCompat =
            if (iconRes != 0) IconCompat.createWithResource(ctx, iconRes) else bell ?: IconCompat.createWithBitmap(bellBitmap(ctx)).also { bell = it }

        /** 库自带的单色铃铛 (24dp, 白色, 系统按 alpha 着色)。 */
        private fun bellBitmap(ctx: Context): Bitmap {
            val px = (24 * ctx.resources.displayMetrics.density).toInt().coerceAtLeast(24)
            val s = px / 24f
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL }
            val body = Path().apply {
                moveTo(12f * s, 3f * s)
                cubicTo(8.5f * s, 3f * s, 6f * s, 5.6f * s, 6f * s, 9f * s)
                lineTo(6f * s, 14f * s)
                lineTo(4f * s, 17f * s)
                lineTo(20f * s, 17f * s)
                lineTo(18f * s, 14f * s)
                lineTo(18f * s, 9f * s)
                cubicTo(18f * s, 5.6f * s, 15.5f * s, 3f * s, 12f * s, 3f * s)
                close()
            }
            c.drawPath(body, p)
            c.drawCircle(12f * s, 19.5f * s, 2f * s, p)
            return bmp
        }
    }
}

/**
 * 刚交给系统, 还没出现在 activeNotifications 里的组员: 组 -> (id -> 摘要里那一行, 发出时刻)。
 * nm.notify 只是把通知排进系统服务的队列, 紧接着读 activeNotifications 常常还没有它 (连发一组时尤其如此),
 * 只按列表数组员会少算, 该补的摘要没补 (CI 模拟器上偶发)。按进程记, 同一应用的各个 notifier 共用。
 */
private class Sent(val line: String, val at: Long)
private val inFlight = HashMap<String, LinkedHashMap<Int, Sent>>()
private const val IN_FLIGHT_MS = 5_000L

/** 记下刚发的 [id] 属于哪个组 (group 为 null 就从各组里去掉它, 撤掉或改成不分组时用)。 */
private fun sent(id: Int, group: String?, line: String) {
    synchronized(inFlight) {
        inFlight.values.forEach { it.remove(id) }
        inFlight.values.removeAll { it.isEmpty() }
        if (group != null) inFlight.getOrPut(group) { LinkedHashMap() }.put(id, Sent(line, SystemClock.elapsedRealtime()))
    }
}

private fun HxImportance.android() = when (this) {
    HxImportance.Min -> NotificationManager.IMPORTANCE_MIN
    HxImportance.Low -> NotificationManager.IMPORTANCE_LOW
    HxImportance.Default -> NotificationManager.IMPORTANCE_DEFAULT
    HxImportance.High -> NotificationManager.IMPORTANCE_HIGH
}

private fun Int.hx() = when {
    this >= NotificationManager.IMPORTANCE_HIGH -> HxImportance.High
    this == NotificationManager.IMPORTANCE_DEFAULT -> HxImportance.Default
    this == NotificationManager.IMPORTANCE_LOW -> HxImportance.Low
    else -> HxImportance.Min
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun rememberHxNotifier(): HxNotifier {
    val ctx = LocalContext.current
    val n = remember { AndroidNotifier(ctx.applicationContext) }
    val perm = rememberHxPermission(HxPermission.Notifications) { n.refresh() }
    val act = ctx.findActivity()
    n.activity = act
    n.permission = perm
    // 从系统设置回来 (ON_RESUME) 重新读状态, 提示卡自己消失
    val owner = act as? LifecycleOwner
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) n.refresh() }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs); n.activity = null; n.permission = null }
    }
    return n
}
