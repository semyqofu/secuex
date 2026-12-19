package com.semyqofu.secuex.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.semyqofu.secuex.MainActivity
import com.semyqofu.secuex.R
import com.semyqofu.secuex.matrix.IncomingNotificationEvent
import com.semyqofu.secuex.matrix.SyncStatus
import com.semyqofu.secuex.resolveAppLocale
import java.util.concurrent.ConcurrentHashMap

object SecuexNotificationHelper {
    const val CHANNEL_SYNC_STATUS = "secuex_sync_status"
    const val CHANNEL_MESSAGES = "secuex_messages"
    const val CHANNEL_INVITES = "secuex_invites"

    const val SYNC_NOTIFICATION_ID = 1001
    private const val MESSAGE_ID_OFFSET = 10_000
    private const val INVITE_ID_OFFSET = 50_000
    private const val MAX_MESSAGES_PER_ROOM = 6

    const val EXTRA_ROOM_ID = "com.semyqofu.secuex.EXTRA_ROOM_ID"
    const val ACTION_MARK_READ = "com.semyqofu.secuex.ACTION_MARK_READ"

    private data class CachedMessage(
        val senderId: String,
        val senderName: String,
        val text: String,
        val timestamp: Long
    )

    private val messageHistoryByRoom = ConcurrentHashMap<String, MutableList<CachedMessage>>()

    fun localizedContext(context: Context, languageTag: String): Context {
        val locale = resolveAppLocale(languageTag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        return context.createConfigurationContext(config)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun ensureChannels(context: Context, languageTag: String) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val resCtx = localizedContext(context, languageTag)

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC_STATUS,
            resCtx.getString(R.string.notif_channel_sync_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = resCtx.getString(R.string.notif_channel_sync_desc)
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
            setSound(null, null)
        }

        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            resCtx.getString(R.string.notif_channel_messages_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = resCtx.getString(R.string.notif_channel_messages_desc)
            setShowBadge(true)
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val invitesChannel = NotificationChannel(
            CHANNEL_INVITES,
            resCtx.getString(R.string.notif_channel_invites_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = resCtx.getString(R.string.notif_channel_invites_desc)
            setShowBadge(true)
            enableVibration(true)
        }

        mgr.createNotificationChannels(listOf(syncChannel, messagesChannel, invitesChannel))
    }

    fun buildSyncStatusNotification(
        context: Context,
        syncStatus: SyncStatus,
        languageTag: String
    ): Notification {
        ensureChannels(context, languageTag)
        val resCtx = localizedContext(context, languageTag)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            SYNC_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = resCtx.getString(R.string.notif_sync_title)
        val text = when (syncStatus) {
            SyncStatus.Live -> resCtx.getString(R.string.notif_sync_online)
            SyncStatus.Syncing -> resCtx.getString(R.string.notif_sync_connecting)
            SyncStatus.Idle -> resCtx.getString(R.string.notif_sync_idle)
            is SyncStatus.Error -> resCtx.getString(R.string.notif_sync_reconnecting)
        }

        return NotificationCompat.Builder(context, CHANNEL_SYNC_STATUS)
            .setSmallIcon(R.drawable.ic_stat_secuex)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentIntent)
            .build()
    }

    fun showIncomingEventNotification(
        context: Context,
        event: IncomingNotificationEvent,
        languageTag: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context, languageTag)
        when (event) {
            is IncomingNotificationEvent.NewMessage -> showNewMessage(context, event, languageTag)
            is IncomingNotificationEvent.RoomInvite -> showRoomInvite(context, event, languageTag)
        }
    }

    private fun showNewMessage(
        context: Context,
        event: IncomingNotificationEvent.NewMessage,
        languageTag: String
    ) {
        val resCtx = localizedContext(context, languageTag)
        val previewText = formatMessageBody(resCtx, event.msgType, event.body)

        val history = messageHistoryByRoom.getOrPut(event.roomId) { mutableListOf() }
        synchronized(history) {
            history.add(
                CachedMessage(
                    senderId = event.senderId,
                    senderName = event.senderName,
                    text = previewText,
                    timestamp = event.timestamp
                )
            )
            while (history.size > MAX_MESSAGES_PER_ROOM) {
                history.removeAt(0)
            }
        }

        val notificationId = MESSAGE_ID_OFFSET + (event.roomId.hashCode() and 0x7FFF)

        val openRoomIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROOM_ID, event.roomId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openRoomIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markReadIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_ROOM_ID, event.roomId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val selfPerson = Person.Builder()
            .setName(resCtx.getString(R.string.notif_self_name))
            .build()
        val style = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(if (event.isDirect) null else event.roomName)
            .setGroupConversation(!event.isDirect)

        val snapshot = synchronized(history) { history.toList() }
        snapshot.forEach { msg ->
            val sender = Person.Builder()
                .setKey(msg.senderId)
                .setName(msg.senderName)
                .build()
            style.addMessage(msg.text, msg.timestamp, sender)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_secuex)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setWhen(event.timestamp)
            .setShowWhen(true)
            .setContentIntent(openPendingIntent)
            .setGroup("secuex_room_${event.roomId}")
            .addAction(
                R.drawable.ic_stat_secuex,
                resCtx.getString(R.string.notif_action_mark_read),
                markReadPendingIntent
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun showRoomInvite(
        context: Context,
        event: IncomingNotificationEvent.RoomInvite,
        languageTag: String
    ) {
        val resCtx = localizedContext(context, languageTag)
        val notificationId = INVITE_ID_OFFSET + (event.roomId.hashCode() and 0x7FFF)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROOM_ID, event.roomId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (!event.inviterId.isNullOrBlank()) {
            resCtx.getString(R.string.notif_invite_from, event.inviterId)
        } else {
            resCtx.getString(R.string.notif_invite_generic)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_INVITES)
            .setSmallIcon(R.drawable.ic_stat_secuex)
            .setContentTitle(resCtx.getString(R.string.notif_invite_title, event.roomName))
            .setContentText(bodyText)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun cancelRoomNotification(context: Context, roomId: String) {
        messageHistoryByRoom.remove(roomId)
        val mgr = NotificationManagerCompat.from(context)
        mgr.cancel(MESSAGE_ID_OFFSET + (roomId.hashCode() and 0x7FFF))
        mgr.cancel(INVITE_ID_OFFSET + (roomId.hashCode() and 0x7FFF))
    }

    fun clearAllMessageNotifications(context: Context) {
        messageHistoryByRoom.clear()
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.activeNotifications
            .filter { it.id != SYNC_NOTIFICATION_ID }
            .forEach { mgr.cancel(it.id) }
    }

    private fun formatMessageBody(context: Context, msgType: String, body: String): String {
        return when (msgType) {
            "m.encrypted" -> context.getString(R.string.notif_msg_encrypted)
            "m.image" -> context.getString(R.string.notif_msg_photo)
            "m.video" -> context.getString(R.string.notif_msg_video)
            "m.audio" -> context.getString(R.string.notif_msg_audio)
            "m.file" -> if (body.isNotBlank()) {
                context.getString(R.string.notif_msg_file, body)
            } else {
                context.getString(R.string.timeline_file_attachment)
            }
            else -> body.ifBlank { context.getString(R.string.notif_msg_generic) }
        }
    }
}
