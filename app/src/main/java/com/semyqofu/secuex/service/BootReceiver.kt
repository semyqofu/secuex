package com.semyqofu.secuex.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.semyqofu.secuex.SecuexApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val app = context.applicationContext as? SecuexApp ?: return
        MatrixSyncService.syncServiceState(
            context = app,
            session = app.repository.session.value,
            prefs = app.repository.preferences.value
        )
    }
}
