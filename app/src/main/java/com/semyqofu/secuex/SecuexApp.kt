package com.semyqofu.secuex

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.semyqofu.secuex.asr.TinyAsrEngine
import com.semyqofu.secuex.asr.TinyAsrModelManager
import com.semyqofu.secuex.asr.VoiceTranscriptStore
import com.semyqofu.secuex.matrix.IncomingNotificationEvent
import com.semyqofu.secuex.matrix.MatrixRepository
import com.semyqofu.secuex.matrix.SessionStorage
import com.semyqofu.secuex.service.MatrixSyncService
import com.semyqofu.secuex.service.SecuexNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

class SecuexApp : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var storage: SessionStorage
        private set

    lateinit var repository: MatrixRepository
        private set

    lateinit var asrModelManager: TinyAsrModelManager
        private set

    lateinit var asrEngine: TinyAsrEngine
        private set

    lateinit var transcriptStore: VoiceTranscriptStore
        private set

    override fun onCreate() {
        super.onCreate()
        storage = SessionStorage(this)
        repository = MatrixRepository(storage)
        asrModelManager = TinyAsrModelManager(this)
        asrEngine = TinyAsrEngine(asrModelManager)
        asrModelManager.onModelsChanged = { changedId ->
            asrEngine.invalidateIfChanged(changedId)
        }
        transcriptStore = VoiceTranscriptStore(this)
        SecuexNotificationHelper.ensureChannels(this, repository.preferences.value.languageTag)
        observeNotificationsAndService()
    }

    private fun observeNotificationsAndService() {
        appScope.launch {
            repository.incomingEvents.collect { event ->
                val prefs = repository.preferences.value
                if (!prefs.notificationsEnabled) return@collect
                val roomId = when (event) {
                    is IncomingNotificationEvent.NewMessage -> event.roomId
                    is IncomingNotificationEvent.RoomInvite -> event.roomId
                }
                if (repository.isRoomVisibleToUser(roomId)) return@collect
                SecuexNotificationHelper.showIncomingEventNotification(
                    context = this@SecuexApp,
                    event = event,
                    languageTag = prefs.languageTag
                )
            }
        }

        appScope.launch {
            combine(repository.session, repository.preferences) { session, prefs ->
                Triple(
                    session?.userId,
                    session?.isDemo == true,
                    prefs.keepOnlineInBackground
                )
            }.distinctUntilChanged().collect {
                MatrixSyncService.syncServiceState(
                    context = this@SecuexApp,
                    session = repository.session.value,
                    prefs = repository.preferences.value
                )
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val mediaClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val currentSession = repository.session.value
                val targetHost = currentSession?.homeserverUrl?.toHttpUrlOrNull()?.host
                val requestHost = request.url.host
                val newReq = if (
                    currentSession != null &&
                    !currentSession.isDemo &&
                    targetHost != null &&
                    requestHost == targetHost &&
                    request.url.encodedPath.contains("/_matrix/")
                ) {
                    request.newBuilder()
                        .header("Authorization", "Bearer ${currentSession.accessToken}")
                        .build()
                } else {
                    request
                }
                chain.proceed(newReq)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(mediaClient)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }
}
