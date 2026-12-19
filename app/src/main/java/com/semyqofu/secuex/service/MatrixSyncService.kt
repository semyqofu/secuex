package com.semyqofu.secuex.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.semyqofu.secuex.SecuexApp
import com.semyqofu.secuex.matrix.AppPreferences
import com.semyqofu.secuex.matrix.MatrixSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MatrixSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var isStartedInForeground = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        observeRepositoryState()
        registerNetworkCallback()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        val app = application as SecuexApp
        val session = app.repository.session.value
        val prefs = app.repository.preferences.value

        if (!shouldRun(session, prefs)) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        promoteToForeground(prefs.languageTag)
        app.repository.ensureSyncRunning()
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopForegroundAndSelf()
    }

    override fun onDestroy() {
        unregisterNetworkCallback()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(languageTag: String) {
        val app = application as SecuexApp
        val notification = SecuexNotificationHelper.buildSyncStatusNotification(
            context = this,
            syncStatus = app.repository.syncStatus.value,
            languageTag = languageTag
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    SecuexNotificationHelper.SYNC_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
                )
            } else {
                startForeground(SecuexNotificationHelper.SYNC_NOTIFICATION_ID, notification)
            }
            isStartedInForeground = true
        }.onFailure {
            stopSelf()
        }
    }

    private fun observeRepositoryState() {
        val app = application as SecuexApp
        serviceScope.launch {
            combine(
                app.repository.session,
                app.repository.preferences,
                app.repository.syncStatus
            ) { session, prefs, syncStatus ->
                Triple(session, prefs, syncStatus)
            }.collect { (session, prefs, syncStatus) ->
                if (!shouldRun(session, prefs)) {
                    stopForegroundAndSelf()
                    return@collect
                }
                if (isStartedInForeground) {
                    val notification = SecuexNotificationHelper.buildSyncStatusNotification(
                        context = this@MatrixSyncService,
                        syncStatus = syncStatus,
                        languageTag = prefs.languageTag
                    )
                    val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                    mgr?.notify(SecuexNotificationHelper.SYNC_NOTIFICATION_ID, notification)
                }
            }
        }
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val app = application as SecuexApp
                app.repository.nudgeSyncOnNetworkAvailable()
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }
    }

    private fun unregisterNetworkCallback() {
        val cb = networkCallback ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
        networkCallback = null
    }

    private fun stopForegroundAndSelf() {
        isStartedInForeground = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    companion object {
        const val ACTION_START = "com.semyqofu.secuex.action.SYNC_START"
        const val ACTION_STOP = "com.semyqofu.secuex.action.SYNC_STOP"

        fun shouldRun(session: MatrixSession?, prefs: AppPreferences): Boolean {
            return session != null && !session.isDemo && prefs.keepOnlineInBackground
        }

        fun syncServiceState(
            context: Context,
            session: MatrixSession?,
            prefs: AppPreferences
        ) {
            val appContext = context.applicationContext
            if (shouldRun(session, prefs)) {
                val intent = Intent(appContext, MatrixSyncService::class.java).apply {
                    action = ACTION_START
                }
                runCatching {
                    ContextCompat.startForegroundService(appContext, intent)
                }
            } else {
                val intent = Intent(appContext, MatrixSyncService::class.java).apply {
                    action = ACTION_STOP
                }
                runCatching {
                    appContext.startService(intent)
                }
            }
        }
    }
}
