package com.semyqofu.secuex

import android.content.Intent
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.semyqofu.secuex.matrix.SessionStorage
import com.semyqofu.secuex.service.MatrixSyncService
import com.semyqofu.secuex.service.SecuexNotificationHelper
import com.semyqofu.secuex.ui.SecuexRoot
import java.util.Locale

fun resolveAppLocale(languageTag: String): Locale {
    if (languageTag.isNotBlank()) {
        val cleaned = languageTag.substringBefore(',').trim()
        if (cleaned.isNotEmpty()) return Locale.forLanguageTag(cleaned)
    }
    val systemLocales = Resources.getSystem().configuration.locales
    return if (!systemLocales.isEmpty) systemLocales[0] else Locale.getDefault()
}

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        migrateLegacyAppCompatLocale()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAuthIntent(intent)
        handleNotificationIntent(intent)
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            SecuexRoot(
                viewModel = viewModel,
                windowSizeClass = windowSizeClass
            )
        }
    }

    override fun onStart() {
        super.onStart()
        val app = application as SecuexApp
        app.repository.setAppInForeground(true)
        MatrixSyncService.syncServiceState(
            context = this,
            session = app.repository.session.value,
            prefs = app.repository.preferences.value
        )
    }

    override fun onStop() {
        val app = application as SecuexApp
        app.repository.setAppInForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val roomId = intent?.getStringExtra(SecuexNotificationHelper.EXTRA_ROOM_ID) ?: return
        intent.removeExtra(SecuexNotificationHelper.EXTRA_ROOM_ID)
        viewModel.openRoom(roomId)
    }

    private fun migrateLegacyAppCompatLocale() {
        val legacyLocales = AppCompatDelegate.getApplicationLocales()
        if (!legacyLocales.isEmpty) {
            val storage = SessionStorage(this)
            val current = storage.loadPreferences()
            if (current.languageTag.isBlank()) {
                val tag = legacyLocales.toLanguageTags().substringBefore(',').trim()
                if (tag.isNotEmpty()) {
                    (application as SecuexApp).repository.updatePreferences {
                        it.copy(languageTag = tag)
                    }
                }
            }
        }
    }

    private fun handleAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "secuex" && data.host == "auth") {
            val token = data.getQueryParameter("loginToken")
            if (!token.isNullOrBlank()) {
                viewModel.completeSsoLogin(token)
            }
        }
    }
}
