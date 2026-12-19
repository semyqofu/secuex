package com.semyqofu.secuex.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.semyqofu.secuex.SecuexApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SecuexNotificationHelper.ACTION_MARK_READ) return
        val roomId = intent.getStringExtra(SecuexNotificationHelper.EXTRA_ROOM_ID) ?: return
        val app = context.applicationContext as? SecuexApp ?: return
        SecuexNotificationHelper.cancelRoomNotification(app, roomId)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.repository.markRoomAsRead(roomId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
