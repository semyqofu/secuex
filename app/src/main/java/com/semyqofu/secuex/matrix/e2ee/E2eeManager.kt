package com.semyqofu.secuex.matrix.e2ee

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.semyqofu.secuex.matrix.MatrixApiClient
import com.semyqofu.secuex.matrix.MatrixSession
import com.semyqofu.secuex.matrix.SessionStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.matrix.rustcomponents.sdk.crypto.DecryptionException
import org.matrix.rustcomponents.sdk.crypto.DeviceLists
import org.matrix.rustcomponents.sdk.crypto.EncryptionSettings
import org.matrix.rustcomponents.sdk.crypto.EventEncryptionAlgorithm
import org.matrix.rustcomponents.sdk.crypto.HistoryVisibility
import org.matrix.rustcomponents.sdk.crypto.OlmMachine
import org.matrix.rustcomponents.sdk.crypto.Request
import org.matrix.rustcomponents.sdk.crypto.RequestType
import uniffi.matrix_sdk_crypto.DecryptionSettings
import uniffi.matrix_sdk_crypto.TrustRequirement
import java.util.concurrent.ConcurrentHashMap

data class MissingRoomKey(
    val roomId: String,
    val eventJson: JsonObject
)

data class E2eeStatusSnapshot(
    val initialized: Boolean = false,
    val fingerprint: String = "",
    val identityKey: String = "",
    val megolmRoomKeyCount: Int = 0,
    val backedUpRoomKeyCount: Int = 0,
    val keysUploaded: Boolean = false
)

/**
 * End-to-end encryption manager backed by matrix-sdk-crypto (vodozemac / OlmMachine).
 * All state lives in an encrypted SQLite store managed by OlmMachine with a Keystore-protected passphrase.
 */
class E2eeManager(
    private val storage: SessionStorage,
    private val api: MatrixApiClient
) {
    private val gson = Gson()
    private val mutex = Mutex()
    private val requestedKeyCooldownMs = ConcurrentHashMap<String, Long>()

    private var activeUserId: String? = null
    private var activeDeviceId: String? = null
    private var machine: OlmMachine? = null

    private val _status = MutableStateFlow(E2eeStatusSnapshot())
    val status: StateFlow<E2eeStatusSnapshot> = _status.asStateFlow()

    // Decryption uses UNTRUSTED so messages from unverified devices can still be read while
    // interactive SAS/QR verification UI is not yet wired up. OlmMachine still enforces all
    // Ed25519/Curve25519 signatures, sender/room binding, replay protection, and blocks
    // automatic key forwarding to unverified devices.
    private val decryptionSettings = DecryptionSettings(TrustRequirement.UNTRUSTED)

    suspend fun onLogout(session: MatrixSession?) {
        mutex.withLock {
            runCatching { machine?.close() }
            machine = null
            activeUserId = null
            activeDeviceId = null
        }
        storage.clearCryptoStore(session?.userId, session?.deviceId)
        requestedKeyCooldownMs.clear()
        _status.value = E2eeStatusSnapshot()
    }

    suspend fun ensureInitializedAndUploadKeys(
        session: MatrixSession,
        refreshTrackedUsers: List<String> = emptyList()
    ): Result<Unit> = runCatching {
        if (session.isDemo) return@runCatching
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val olm = getOrCreateMachineLocked(session)
                if (refreshTrackedUsers.isNotEmpty()) {
                    olm.updateTrackedUsers(refreshTrackedUsers.distinct())
                }
                emitStatusLocked(olm)
            }
            flushOutgoingRequests(session)
        }
    }

    /**
     * Feeds sync E2EE data (to-device events, device lists, OTK counts, fallback keys) into
     * OlmMachine, dispatches generated outgoing requests, and returns true if new room keys arrived.
     */
    suspend fun processSyncChanges(session: MatrixSession, syncJson: JsonObject): Boolean {
        if (session.isDemo) return false
        return withContext(Dispatchers.IO) {
            val toDeviceObj = syncJson.getAsJsonObject("to_device") ?: JsonObject().apply {
                add("events", JsonArray())
            }
            if (!toDeviceObj.has("events") || !toDeviceObj.get("events").isJsonArray) {
                toDeviceObj.add("events", JsonArray())
            }
            val deviceListsObj = syncJson.getAsJsonObject("device_lists")
            val changed = deviceListsObj?.getAsJsonArray("changed")
                ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
                ?: emptyList()
            val left = deviceListsObj?.getAsJsonArray("left")
                ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
                ?: emptyList()
            val otkCounts = mutableMapOf<String, Int>()
            syncJson.getAsJsonObject("device_one_time_keys_count")?.entrySet()?.forEach { (k, v) ->
                if (v.isJsonPrimitive) {
                    runCatching { otkCounts[k] = v.asInt }
                }
            }
            val unusedFallbackKeys = syncJson.getAsJsonArray("device_unused_fallback_key_types")
                ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
            val nextBatch = syncJson.get("next_batch")?.takeIf { it.isJsonPrimitive }?.asString ?: ""

            val addedRoomKeys = mutex.withLock {
                val olm = getOrCreateMachineLocked(session)
                val result = olm.receiveSyncChanges(
                    // Despite the stale KDoc, matrix-sdk-crypto-ffi deserializes `events` as
                    // ruma::api::client::sync::sync_events::v3::ToDevice ({"events":[...]}).
                    events = toDeviceObj.toString(),
                    deviceChanges = DeviceLists(changed = changed, left = left),
                    keyCounts = otkCounts,
                    unusedFallbackKeys = unusedFallbackKeys,
                    nextBatchToken = nextBatch,
                    decryptionSettings = decryptionSettings
                )
                emitStatusLocked(olm)
                result.roomKeyInfos.isNotEmpty()
            }

            flushOutgoingRequests(session)
            addedRoomKeys
        }
    }

    suspend fun updateTrackedUsers(session: MatrixSession, userIds: List<String>) {
        if (session.isDemo || userIds.isEmpty()) return
        withContext(Dispatchers.IO) {
            runCatching {
                mutex.withLock {
                    val olm = getOrCreateMachineLocked(session)
                    olm.updateTrackedUsers(userIds.distinct())
                }
                flushOutgoingRequests(session)
            }.onFailure {
                if (it is CancellationException) throw it
                Log.w(TAG, "updateTrackedUsers failed: ${it.message}")
            }
        }
    }

    suspend fun discardRoomKey(session: MatrixSession, roomId: String) {
        if (session.isDemo) return
        withContext(Dispatchers.IO) {
            runCatching {
                mutex.withLock {
                    val olm = getOrCreateMachineLocked(session)
                    olm.discardRoomKey(roomId)
                    emitStatusLocked(olm)
                }
            }.onFailure {
                Log.w(TAG, "discardRoomKey($roomId) failed: ${it.message}")
            }
        }
    }

    suspend fun requestMissingRoomKeys(session: MatrixSession, requests: List<MissingRoomKey>) {
        if (session.isDemo || requests.isEmpty()) return
        val now = System.currentTimeMillis()
        val pending = requests
            .mapNotNull { req ->
                val content = req.eventJson.getAsJsonObject("content") ?: return@mapNotNull null
                val sessionId = content.get("session_id")?.asString ?: return@mapNotNull null
                val mapKey = "${req.roomId}|$sessionId"
                val prev = requestedKeyCooldownMs[mapKey] ?: 0L
                if (now - prev >= KEY_REQUEST_COOLDOWN_MS) {
                    requestedKeyCooldownMs[mapKey] = now
                    req
                } else {
                    null
                }
            }

        if (pending.isEmpty()) return
        withContext(Dispatchers.IO) {
            for (req in pending) {
                runCatching {
                    val pair = mutex.withLock {
                        val olm = getOrCreateMachineLocked(session)
                        val eventWithRoom = ensureRoomId(req.eventJson, req.roomId)
                        olm.requestRoomKey(eventWithRoom.toString(), req.roomId)
                    }
                    pair.cancellation?.let { dispatchRequest(session, it) }
                    dispatchRequest(session, pair.keyRequest)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "requestRoomKey failed for ${req.roomId}: ${err.message}")
                }
            }
        }
    }

    suspend fun tryDecryptRoomEvent(
        session: MatrixSession,
        roomId: String,
        ev: JsonObject
    ): JsonObject? {
        if (session.isDemo) return null
        val content = ev.getAsJsonObject("content") ?: return null
        val algo = content.get("algorithm")?.asString ?: return null
        if (algo != "m.megolm.v1.aes-sha2") return null

        val eventWithRoom = ensureRoomId(ev, roomId)
        val clearJson = withContext(Dispatchers.IO) {
            mutex.withLock {
                val olm = getOrCreateMachineLocked(session)
                try {
                    olm.decryptRoomEvent(
                        event = eventWithRoom.toString(),
                        roomId = roomId,
                        handleVerificationEvents = false,
                        strictShields = false,
                        decryptionSettings = decryptionSettings
                    ).clearEvent
                } catch (_: DecryptionException.MissingRoomKey) {
                    null
                } catch (e: Exception) {
                    Log.w(TAG, "Failed decrypting room event in $roomId: ${e::class.java.simpleName}: ${e.message}")
                    null
                }
            }
        } ?: return null

        return runCatching {
            mergeDecryptedRoomEvent(ev, clearJson)
        }.getOrNull()
    }

    suspend fun resolveDecryptedImageFileIfEncrypted(
        session: MatrixSession,
        ev: JsonObject
    ): String? {
        val content = ev.getAsJsonObject("content") ?: return null
        val fileObj = content.getAsJsonObject("file") ?: return null
        val mxcUrl = fileObj.get("url")?.asString ?: return null
        val version = fileObj.get("v")?.asString
        val keyObj = fileObj.getAsJsonObject("key") ?: return null
        val keyK = keyObj.get("k")?.asString ?: return null
        val alg = keyObj.get("alg")?.asString
        val kty = keyObj.get("kty")?.asString
        val iv = fileObj.get("iv")?.asString ?: return null
        val sha256 = fileObj.getAsJsonObject("hashes")?.get("sha256")?.asString

        val cacheFile = storage.getDecryptedMediaFile("$mxcUrl|$sha256")
        if (cacheFile.exists() && cacheFile.length() > 0) {
            return cacheFile.absolutePath
        }
        return runCatching {
            val encryptedBytes = api.downloadMxcBytes(session, mxcUrl)
            val decrypted = AttachmentCrypto.decrypt(
                ciphertext = encryptedBytes,
                base64UrlKey = keyK,
                base64Iv = iv,
                expectedSha256Base64 = sha256,
                version = version,
                algorithm = alg,
                keyType = kty
            )
            cacheFile.writeBytes(decrypted)
            cacheFile.absolutePath
        }.onFailure {
            Log.w(TAG, "Failed to decrypt media $mxcUrl: ${it.message}")
        }.getOrNull()
    }

    /**
     * Ensures Olm sessions exist, shares/rotates the Megolm room key via OlmMachine,
     * and returns the serialized JSON content for `m.room.encrypted`.
     */
    suspend fun encryptRoomEventJson(
        session: MatrixSession,
        roomId: String,
        memberUserIds: List<String>,
        innerType: String,
        innerContent: Map<String, Any>
    ): String = withContext(Dispatchers.IO) {
        val recipients = (memberUserIds + session.userId).distinct()

        // 1. Track users and ensure device keys are fetched.
        mutex.withLock {
            val olm = getOrCreateMachineLocked(session)
            olm.updateTrackedUsers(recipients)
        }
        flushOutgoingRequests(session)

        // 2. Claim missing one-time keys to establish 1:1 Olm sessions.
        val claimReq = mutex.withLock {
            val olm = getOrCreateMachineLocked(session)
            olm.getMissingSessions(recipients)
        }
        if (claimReq != null) {
            dispatchRequest(session, claimReq)
        }

        // 3. Share room key (OlmMachine handles rotation periods, membership changes, and device keys).
        val settings = EncryptionSettings(
            algorithm = EventEncryptionAlgorithm.MEGOLM_V1_AES_SHA2,
            rotationPeriod = DEFAULT_ROTATION_PERIOD_SECONDS,
            rotationPeriodMsgs = DEFAULT_ROTATION_PERIOD_MSGS,
            historyVisibility = HistoryVisibility.SHARED,
            onlyAllowTrustedDevices = false,
            errorOnVerifiedUserProblem = false
        )
        val shareRequests = mutex.withLock {
            val olm = getOrCreateMachineLocked(session)
            olm.shareRoomKey(roomId, recipients, settings)
        }
        for (req in shareRequests) {
            dispatchRequest(session, req)
        }

        // 4. Encrypt event content.
        val contentJson = gson.toJson(innerContent)
        mutex.withLock {
            val olm = getOrCreateMachineLocked(session)
            val encrypted = olm.encrypt(roomId, innerType, contentJson)
            emitStatusLocked(olm)
            encrypted
        }
    }

    private suspend fun flushOutgoingRequests(session: MatrixSession) {
        val requests = mutex.withLock {
            val olm = getOrCreateMachineLocked(session)
            olm.outgoingRequests()
        }
        for (req in requests) {
            runCatching {
                dispatchRequest(session, req)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "Outgoing crypto request ${req::class.simpleName} failed: ${err.message}")
            }
        }
        mutex.withLock {
            machine?.let { emitStatusLocked(it) }
        }
    }

    private suspend fun dispatchRequest(session: MatrixSession, req: Request) {
        when (req) {
            is Request.KeysUpload -> {
                val resp = api.uploadKeysRaw(session, req.body)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.KEYS_UPLOAD, resp)
                }
            }
            is Request.KeysQuery -> {
                val resp = api.queryKeysRaw(session, req.users)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.KEYS_QUERY, resp)
                }
            }
            is Request.KeysClaim -> {
                val resp = api.claimKeysRaw(session, req.oneTimeKeys)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.KEYS_CLAIM, resp)
                }
            }
            is Request.ToDevice -> {
                val resp = api.sendToDeviceRaw(session, req.eventType, req.requestId, req.body)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.TO_DEVICE, resp)
                }
            }
            is Request.SignatureUpload -> {
                val resp = api.uploadSignaturesRaw(session, req.body)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.SIGNATURE_UPLOAD, resp)
                }
            }
            is Request.KeysBackup -> {
                val resp = api.backupRoomKeysRaw(session, req.version, req.rooms)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.KEYS_BACKUP, resp)
                }
            }
            is Request.RoomMessage -> {
                val resp = api.sendRoomEventRaw(session, req.roomId, req.eventType, req.requestId, req.content)
                mutex.withLock {
                    machine?.markRequestAsSent(req.requestId, RequestType.ROOM_MESSAGE, resp)
                }
            }
        }
    }

    private fun getOrCreateMachineLocked(session: MatrixSession): OlmMachine {
        val existing = machine
        if (existing != null && activeUserId == session.userId && activeDeviceId == session.deviceId) {
            return existing
        }
        runCatching { existing?.close() }
        val storeDir = storage.getCryptoStoreDir(session.userId, session.deviceId)
        val passphrase = storage.getOrCreateCryptoStorePassphrase(session.userId, session.deviceId)
        val created = OlmMachine(
            userId = session.userId,
            deviceId = session.deviceId,
            path = storeDir.absolutePath,
            passphrase = passphrase
        )
        machine = created
        activeUserId = session.userId
        activeDeviceId = session.deviceId
        emitStatusLocked(created)
        return created
    }

    private fun emitStatusLocked(olm: OlmMachine) {
        val keys = olm.identityKeys()
        val ed25519 = keys["ed25519"].orEmpty()
        val curve25519 = keys["curve25519"].orEmpty()
        val counts = olm.roomKeyCounts()
        _status.value = E2eeStatusSnapshot(
            initialized = true,
            fingerprint = ed25519.chunked(4).joinToString(" "),
            identityKey = curve25519,
            megolmRoomKeyCount = counts.total.toInt(),
            backedUpRoomKeyCount = counts.backedUp.toInt(),
            keysUploaded = ed25519.isNotBlank()
        )
    }

    private fun ensureRoomId(ev: JsonObject, roomId: String): JsonObject {
        if (ev.has("room_id")) return ev
        return ev.deepCopy().apply { addProperty("room_id", roomId) }
    }

    companion object {
        private const val TAG = "SecuexE2EE"
        private const val KEY_REQUEST_COOLDOWN_MS = 60_000L
        private const val DEFAULT_ROTATION_PERIOD_SECONDS = 604_800UL // 7 days
        private const val DEFAULT_ROTATION_PERIOD_MSGS = 100UL

        /**
         * matrix-sdk-crypto-ffi's `DecryptedEvent.clearEvent` intentionally contains only
         * `{"type": ..., "content": ...}` (it strips envelope metadata). Merge it back onto the
         * authenticated room event envelope so MatrixSyncParser can display it properly.
         */
        internal fun mergeDecryptedRoomEvent(envelope: JsonObject, clearJson: String): JsonObject {
            val inner = JsonParser.parseString(clearJson).asJsonObject
            return JsonObject().apply {
                envelope.get("event_id")?.let { add("event_id", it) }
                envelope.get("sender")?.let { add("sender", it) }
                envelope.get("origin_server_ts")?.let { add("origin_server_ts", it) }
                envelope.get("unsigned")?.let { add("unsigned", it) }
                envelope.get("room_id")?.let { add("room_id", it) }
                inner.get("type")?.let { add("type", it) }
                inner.get("content")?.let { add("content", it) }
                addProperty("e2ee_decrypted", true)
            }
        }
    }
}
