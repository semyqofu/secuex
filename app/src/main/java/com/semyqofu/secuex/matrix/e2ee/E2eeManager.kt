package com.semyqofu.secuex.matrix.e2ee

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.semyqofu.secuex.matrix.MatrixApiClient
import com.semyqofu.secuex.matrix.MatrixSession
import com.semyqofu.secuex.matrix.SessionStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class MissingRoomKey(
    val roomId: String,
    val sessionId: String,
    val senderKey: String
)

data class E2eeStatusSnapshot(
    val initialized: Boolean = false,
    val fingerprint: String = "",
    val identityKey: String = "",
    val megolmRoomKeyCount: Int = 0,
    val olmSessionCount: Int = 0,
    val keysUploaded: Boolean = false
)

private data class SerializedE2eeStore(
    val userId: String,
    val deviceId: String,
    val identityPrivateB64: String,
    val identityPublicB64: String,
    val signingPrivateB64: String,
    val signingPublicB64: String,
    val oneTimePrivateKeys: MutableMap<String, String> = mutableMapOf(),
    val olmSessions: MutableList<SerializedOlmSession> = mutableListOf(),
    val inboundMegolm: MutableMap<String, SerializedMegolmInbound> = mutableMapOf(),
    val outboundMegolm: MutableMap<String, SerializedMegolmOutbound> = mutableListOf<SerializedMegolmOutbound>().associateBy { it.roomId }.toMutableMap(),
    var nextOtkCounter: Int = 1,
    var deviceKeysUploaded: Boolean = false
)

private data class SerializedOlmSession(
    val sessionId: String,
    val remoteIdentityKey: String,
    val rootKeyB64: String,
    val sendChainKeyB64: String?,
    val sendChainIndex: Int,
    val sendRatchetPrivB64: String?,
    val sendRatchetPubB64: String?,
    val recvChainKeyB64: String?,
    val recvChainIndex: Int,
    val recvRatchetPubB64: String?,
    val skippedMessageKeysB64: Map<String, String> = emptyMap(),
    val pendingPreKeyOtk: String? = null,
    val pendingPreKeyBase: String? = null,
    val needsInitialRatchetSend: Boolean = false
)

internal data class SerializedMegolmInbound(
    val roomId: String,
    val sessionId: String,
    val senderKey: String,
    val signingPublicB64: String,
    val initialIndex: Int,
    val initialPartsB64: List<String>,
    val currentIndex: Int,
    val currentPartsB64: List<String>
) {
    fun resetToInitial(): SerializedMegolmInbound = copy(
        currentIndex = initialIndex,
        currentPartsB64 = initialPartsB64.toList()
    )
}

internal fun mergeMegolmInboundMaps(
    target: MutableMap<String, SerializedMegolmInbound>,
    source: Map<String, SerializedMegolmInbound>
): Boolean {
    var changed = false
    for ((key, incoming) in source) {
        val existing = target[key]
        if (existing == null || incoming.initialIndex < existing.initialIndex) {
            target[key] = incoming.resetToInitial()
            changed = true
        }
    }
    return changed
}

private data class SerializedMegolmOutbound(
    val roomId: String,
    val sessionId: String,
    val signingPrivateB64: String,
    val signingPublicB64: String,
    val currentIndex: Int,
    val currentPartsB64: List<String>,
    val sharedDeviceKeys: MutableList<String> = mutableListOf()
)

class E2eeManager(
    private val storage: SessionStorage,
    private val api: MatrixApiClient
) {
    private val gson = Gson()
    private val mutex = Mutex()
    private val requestedKeyCooldownMs = ConcurrentHashMap<String, Long>()

    private var store: SerializedE2eeStore? = null

    private val _status = MutableStateFlow(E2eeStatusSnapshot())
    val status: StateFlow<E2eeStatusSnapshot> = _status.asStateFlow()

    suspend fun onLogout() {
        mutex.withLock {
            store?.let { active ->
                if (active.inboundMegolm.isNotEmpty()) {
                    saveInboundArchiveLocked(active.userId, active.inboundMegolm)
                }
            }
            store = null
        }
        requestedKeyCooldownMs.clear()
        _status.value = E2eeStatusSnapshot()
    }

    suspend fun ensureInitializedAndUploadKeys(session: MatrixSession, forceUpload: Boolean = false): Result<Unit> =
        runCatching {
            if (session.isDemo) return@runCatching
            val uploadPayload: JsonObject? = mutex.withLock {
                val active = getOrCreateStoreLocked(session)
                if (!active.deviceKeysUploaded || forceUpload) {
                    buildKeyUploadPayloadLocked(active, otkCount = if (active.oneTimePrivateKeys.size < 25) 50 else 0)
                } else {
                    null
                }
            }
            if (uploadPayload != null) {
                api.uploadKeys(session, uploadPayload)
                mutex.withLock {
                    store?.let {
                        it.deviceKeysUploaded = true
                        persistLocked(it)
                    }
                }
            }
        }

    suspend fun replenishOneTimeKeysIfNeeded(session: MatrixSession, syncJson: JsonObject) {
        if (session.isDemo) return
        val otkCount = syncJson.getAsJsonObject("device_one_time_keys_count")
            ?.get("signed_curve25519")
            ?.takeIf { it.isJsonPrimitive }
            ?.asInt ?: return
        if (otkCount >= 25) return

        runCatching {
            val payload = mutex.withLock {
                val active = getOrCreateStoreLocked(session)
                buildKeyUploadPayloadLocked(active, includeDeviceKeys = false, otkCount = (50 - otkCount).coerceIn(10, 50))
            }
            api.uploadKeys(session, payload)
        }.onFailure {
            Log.w("SecuexE2EE", "OTK replenish failed: ${it.message}")
        }
    }

    suspend fun processToDeviceEvents(session: MatrixSession, syncJson: JsonObject): Set<String> {
        if (session.isDemo) return emptySet()
        val events = syncJson.getAsJsonObject("to_device")?.getAsJsonArray("events") ?: return emptySet()
        if (events.size() == 0) return emptySet()

        data class KeyForwardRequest(
            val requestingDeviceId: String,
            val roomId: String,
            val sessionId: String,
            val sessionKeyExport: String,
            val senderKey: String
        )

        val addedRoomSessions = linkedSetOf<String>()
        val forwardsToSend = mutableListOf<KeyForwardRequest>()

        mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            var changed = false
            for (el in events) {
                if (!el.isJsonObject) continue
                val ev = el.asJsonObject
                val type = ev.get("type")?.asString ?: continue
                when (type) {
                    "m.room.encrypted" -> {
                        val content = ev.getAsJsonObject("content") ?: continue
                        val algo = content.get("algorithm")?.asString ?: continue
                        if (algo != "m.olm.v1.curve25519-aes-sha2") continue

                        val senderKey = content.get("sender_key")?.asString ?: continue
                        val ciphertextMap = content.getAsJsonObject("ciphertext") ?: continue
                        val ourMsg = ciphertextMap.getAsJsonObject(active.identityPublicB64) ?: continue
                        val msgType = ourMsg.get("type")?.asInt ?: continue
                        val body = ourMsg.get("body")?.asString ?: continue

                        runCatching {
                            val plaintextBytes = decryptOlmForStoreLocked(active, senderKey, msgType, body)
                            val decryptedObj = JsonParser.parseString(String(plaintextBytes, Charsets.UTF_8)).asJsonObject
                            handleDecryptedToDeviceLocked(active, senderKey, decryptedObj)?.let {
                                addedRoomSessions.add(it)
                            }
                            changed = true
                        }.onFailure { err ->
                            Log.w("SecuexE2EE", "Failed to decrypt to_device Olm from $senderKey: ${err.message}")
                        }
                    }
                    "m.room_key_request" -> {
                        val sender = ev.get("sender")?.asString ?: continue
                        if (sender != session.userId) continue
                        val content = ev.getAsJsonObject("content") ?: continue
                        if (content.get("action")?.asString != "request") continue
                        val reqDeviceId = content.get("requesting_device_id")?.asString ?: continue
                        if (reqDeviceId.isBlank() || reqDeviceId == session.deviceId) continue
                        val bodyObj = content.getAsJsonObject("body") ?: continue
                        if (bodyObj.get("algorithm")?.asString != "m.megolm.v1.aes-sha2") continue
                        val roomId = bodyObj.get("room_id")?.asString ?: continue
                        val sessionId = bodyObj.get("session_id")?.asString ?: continue

                        val inbound = active.inboundMegolm["$roomId|$sessionId"]?.toRuntime() ?: continue
                        val exportedKey = OlmCrypto.exportMegolmInboundSessionKey(inbound)
                        forwardsToSend.add(
                            KeyForwardRequest(
                                requestingDeviceId = reqDeviceId,
                                roomId = roomId,
                                sessionId = sessionId,
                                sessionKeyExport = exportedKey,
                                senderKey = inbound.senderKey
                            )
                        )
                    }
                }
            }
            if (changed) {
                persistLocked(active, archiveMegolm = addedRoomSessions.isNotEmpty())
            }
        }

        if (forwardsToSend.isNotEmpty()) {
            runCatching {
                val keysResp = api.queryKeys(session, listOf(session.userId))
                val ourDevices = keysResp.getAsJsonObject("device_keys")?.getAsJsonObject(session.userId)
                val (ourIdentityB64, ourSigningB64) = mutex.withLock {
                    val active = getOrCreateStoreLocked(session)
                    active.identityPublicB64 to active.signingPublicB64
                }
                if (ourDevices != null) {
                    val payloads = forwardsToSend.mapNotNull { req ->
                        val devObj = ourDevices.getAsJsonObject(req.requestingDeviceId) ?: return@mapNotNull null
                        val keysObj = devObj.getAsJsonObject("keys") ?: return@mapNotNull null
                        val curveKey = keysObj.get("curve25519:${req.requestingDeviceId}")?.asString ?: return@mapNotNull null
                        val edKey = keysObj.get("ed25519:${req.requestingDeviceId}")?.asString ?: ""
                        TargetDevicePayload(
                            userId = session.userId,
                            deviceId = req.requestingDeviceId,
                            curveKey = curveKey,
                            edKey = edKey,
                            innerEvent = mapOf(
                                "type" to "m.forwarded_room_key",
                                "content" to mapOf(
                                    "algorithm" to "m.megolm.v1.aes-sha2",
                                    "room_id" to req.roomId,
                                    "sender_key" to req.senderKey,
                                    "session_id" to req.sessionId,
                                    "session_key" to req.sessionKeyExport,
                                    "sender_claimed_ed25519_key" to ourSigningB64,
                                    "forwarding_curve25519_key_chain" to emptyList<String>()
                                ),
                                "sender" to session.userId,
                                "keys" to mapOf("ed25519" to ourSigningB64)
                            )
                        )
                    }
                    sendOlmEncryptedToDevices(session, payloads, ourIdentityB64, forceNewOlm = true)
                }
            }.onFailure { err ->
                Log.w("SecuexE2EE", "Failed forwarding room keys: ${err.message}")
            }
        }

        return addedRoomSessions
    }

    suspend fun requestMissingRoomKeys(session: MatrixSession, requests: List<MissingRoomKey>) {
        if (session.isDemo || requests.isEmpty()) return
        val now = System.currentTimeMillis()
        val uniquePending = requests
            .distinctBy { "${it.roomId}|${it.sessionId}" }
            .filter { req ->
                val mapKey = "${req.roomId}|${req.sessionId}"
                val prev = requestedKeyCooldownMs[mapKey] ?: 0L
                if (now - prev >= 60_000L) {
                    requestedKeyCooldownMs[mapKey] = now
                    true
                } else {
                    false
                }
            }
        for (req in uniquePending) {
            runCatching {
                val requestId = "secuex_req_${UUID.randomUUID()}"
                val payload = mapOf(
                    "action" to "request",
                    "request_id" to requestId,
                    "requesting_device_id" to session.deviceId,
                    "body" to mapOf(
                        "algorithm" to "m.megolm.v1.aes-sha2",
                        "room_id" to req.roomId,
                        "sender_key" to req.senderKey,
                        "session_id" to req.sessionId
                    )
                )
                api.sendToDeviceEvent(
                    session = session,
                    eventType = "m.room_key_request",
                    txnId = requestId,
                    messages = mapOf(session.userId to mapOf("*" to payload))
                )
            }.onFailure { err ->
                Log.w("SecuexE2EE", "Failed requesting room key ${req.sessionId}: ${err.message}")
            }
        }
    }

    suspend fun tryDecryptRoomEvent(session: MatrixSession, roomId: String, ev: JsonObject): JsonObject? {
        if (session.isDemo) return null
        val content = ev.getAsJsonObject("content") ?: return null
        val algo = content.get("algorithm")?.asString ?: return null
        if (algo != "m.megolm.v1.aes-sha2") return null

        val sessionId = content.get("session_id")?.asString ?: return null
        val ciphertext = content.get("ciphertext")?.asString ?: return null

        val plaintextBytes = mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            val key = "$roomId|$sessionId"
            val serialized = active.inboundMegolm[key] ?: return null
            val inbound = serialized.toRuntime()
            val result = runCatching { OlmCrypto.decryptMegolm(inbound, ciphertext) }.getOrNull() ?: return null
            active.inboundMegolm[key] = inbound.toSerialized()
            persistLocked(active)
            result.second
        }

        return runCatching {
            val inner = JsonParser.parseString(String(plaintextBytes, Charsets.UTF_8)).asJsonObject
            val synthetic = JsonObject()
            ev.get("event_id")?.let { synthetic.add("event_id", it) }
            ev.get("sender")?.let { synthetic.add("sender", it) }
            ev.get("origin_server_ts")?.let { synthetic.add("origin_server_ts", it) }
            ev.get("unsigned")?.let { synthetic.add("unsigned", it) }
            inner.get("type")?.let { synthetic.add("type", it) }
            inner.get("content")?.let { synthetic.add("content", it) }
            synthetic.addProperty("e2ee_decrypted", true)
            synthetic
        }.getOrNull()
    }

    suspend fun resolveDecryptedImageFileIfEncrypted(
        session: MatrixSession,
        ev: JsonObject
    ): String? {
        val content = ev.getAsJsonObject("content") ?: return null
        val fileObj = content.getAsJsonObject("file") ?: return null
        val mxcUrl = fileObj.get("url")?.asString ?: return null
        val keyObj = fileObj.getAsJsonObject("key") ?: return null
        val keyK = keyObj.get("k")?.asString ?: return null
        val iv = fileObj.get("iv")?.asString ?: return null
        val sha256 = fileObj.getAsJsonObject("hashes")?.get("sha256")?.asString

        val cacheFile = storage.getDecryptedMediaFile("$mxcUrl|$sha256")
        if (cacheFile.exists() && cacheFile.length() > 0) {
            return cacheFile.absolutePath
        }
        return runCatching {
            val encryptedBytes = api.downloadMxcBytes(session, mxcUrl)
            val decrypted = OlmCrypto.decryptEncryptedAttachment(encryptedBytes, keyK, iv, sha256)
            cacheFile.writeBytes(decrypted)
            cacheFile.absolutePath
        }.onFailure {
            Log.w("SecuexE2EE", "Failed to decrypt media $mxcUrl: ${it.message}")
        }.getOrNull()
    }

    suspend fun encryptRoomEvent(
        session: MatrixSession,
        roomId: String,
        memberUserIds: List<String>,
        innerType: String,
        innerContent: Map<String, Any>
    ): Map<String, Any> {
        val (outboundSession, alreadySharedKeys, ourIdentityB64, ourSigningB64) = mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            val existing = active.outboundMegolm[roomId]?.toRuntime()
                ?: OlmCrypto.createOutboundMegolmSession(roomId).also { created ->
                    active.outboundMegolm[roomId] = created.toSerialized()
                    // Also store as inbound so we can immediately decrypt our own synced echoes
                    active.inboundMegolm["$roomId|${created.sessionId}"] = MegolmInboundSession(
                        roomId = roomId,
                        sessionId = created.sessionId,
                        senderKey = active.identityPublicB64,
                        signingPublicKey = created.signingPublicKey,
                        initialIndex = created.currentIndex,
                        initialParts = created.currentParts.map { it.copyOf() },
                        currentIndex = created.currentIndex,
                        currentParts = Array(4) { i -> created.currentParts[i].copyOf() }
                    ).toSerialized()
                    persistLocked(active, archiveMegolm = true)
                }
            Quad(existing, existing.sharedDeviceKeys.toSet(), active.identityPublicB64, active.signingPublicB64)
        }

        // Share Megolm session key via Olm to any member devices that don't have it yet
        shareMegolmSessionToMembers(
            session = session,
            roomId = roomId,
            memberUserIds = (memberUserIds + session.userId).distinct(),
            outbound = outboundSession,
            alreadySharedDeviceKeys = alreadySharedKeys,
            ourIdentityB64 = ourIdentityB64,
            ourSigningB64 = ourSigningB64
        )

        val innerPayload = mapOf(
            "type" to innerType,
            "content" to innerContent,
            "room_id" to roomId
        )
        val plaintextBytes = gson.toJson(innerPayload).toByteArray(Charsets.UTF_8)

        val (ciphertext, sessionId) = mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            val currentOutbound = active.outboundMegolm[roomId]?.toRuntime() ?: outboundSession
            val encrypted = OlmCrypto.encryptMegolm(currentOutbound, plaintextBytes)
            active.outboundMegolm[roomId] = currentOutbound.toSerialized()
            persistLocked(active)
            encrypted to currentOutbound.sessionId
        }

        return mapOf(
            "algorithm" to "m.megolm.v1.aes-sha2",
            "sender_key" to ourIdentityB64,
            "ciphertext" to ciphertext,
            "session_id" to sessionId,
            "device_id" to session.deviceId
        )
    }

    private data class TargetDevicePayload(
        val userId: String,
        val deviceId: String,
        val curveKey: String,
        val edKey: String,
        val innerEvent: Map<String, Any>
    )

    private suspend fun shareMegolmSessionToMembers(
        session: MatrixSession,
        roomId: String,
        memberUserIds: List<String>,
        outbound: MegolmOutboundSession,
        alreadySharedDeviceKeys: Set<String>,
        ourIdentityB64: String,
        ourSigningB64: String
    ) {
        if (memberUserIds.isEmpty()) return
        val keysResp = runCatching { api.queryKeys(session, memberUserIds) }.getOrNull() ?: return
        val deviceKeysRoot = keysResp.getAsJsonObject("device_keys") ?: return

        val sessionKeyExport = OlmCrypto.exportMegolmSessionKey(outbound)
        val roomKeyEventBase = mapOf(
            "type" to "m.room_key",
            "content" to mapOf(
                "algorithm" to "m.megolm.v1.aes-sha2",
                "room_id" to roomId,
                "session_id" to outbound.sessionId,
                "session_key" to sessionKeyExport
            ),
            "sender" to session.userId,
            "keys" to mapOf("ed25519" to ourSigningB64)
        )

        val targets = mutableListOf<TargetDevicePayload>()
        for (uid in memberUserIds) {
            val userDevices = deviceKeysRoot.getAsJsonObject(uid) ?: continue
            for ((devId, devEl) in userDevices.entrySet()) {
                if (uid == session.userId && devId == session.deviceId) continue
                val devObj = devEl.asJsonObject
                val keysObj = devObj.getAsJsonObject("keys") ?: continue
                val curveKey = keysObj.get("curve25519:$devId")?.asString ?: continue
                val edKey = keysObj.get("ed25519:$devId")?.asString ?: ""
                if (curveKey in alreadySharedDeviceKeys) continue
                targets.add(TargetDevicePayload(uid, devId, curveKey, edKey, roomKeyEventBase))
            }
        }
        val sentCurveKeys = sendOlmEncryptedToDevices(session, targets, ourIdentityB64)
        if (sentCurveKeys.isNotEmpty()) {
            mutex.withLock {
                val active = store ?: return@withLock
                val ob = active.outboundMegolm[roomId] ?: return@withLock
                ob.sharedDeviceKeys.addAll(sentCurveKeys)
                persistLocked(active)
            }
        }
    }

    private suspend fun sendOlmEncryptedToDevices(
        session: MatrixSession,
        targets: List<TargetDevicePayload>,
        ourIdentityB64: String,
        forceNewOlm: Boolean = false
    ): Set<String> {
        if (targets.isEmpty()) return emptySet()

        val claimRequest = mutableMapOf<String, MutableMap<String, String>>()
        mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            for (t in targets) {
                val hasOlm = !forceNewOlm && active.olmSessions.any { it.remoteIdentityKey == t.curveKey }
                if (!hasOlm) {
                    claimRequest.getOrPut(t.userId) { mutableMapOf() }[t.deviceId] = "signed_curve25519"
                }
            }
        }

        val claimedOtks = if (claimRequest.isNotEmpty()) {
            runCatching { api.claimKeys(session, claimRequest) }.getOrNull()
                ?.getAsJsonObject("one_time_keys")
        } else null

        val toDeviceMessages = mutableMapOf<String, MutableMap<String, Any>>()
        val attemptedCurveKeys = linkedSetOf<String>()

        mutex.withLock {
            val active = getOrCreateStoreLocked(session)
            val ourIdentity = Curve25519KeyPair(
                MatrixBase64.decode(active.identityPrivateB64),
                MatrixBase64.decode(active.identityPublicB64)
            )
            for (t in targets) {
                val otkMap = claimedOtks?.getAsJsonObject(t.userId)?.getAsJsonObject(t.deviceId)
                val freshOtkB64 = otkMap?.entrySet()?.firstOrNull()?.value?.asJsonObject?.get("key")?.asString
                var olmIndex = if (forceNewOlm && freshOtkB64 != null) {
                    val createdOlm = OlmCrypto.createOutboundOlmSession(ourIdentity, t.curveKey, freshOtkB64)
                    active.olmSessions.add(0, createdOlm.toSerialized())
                    0
                } else {
                    active.olmSessions.indexOfFirst { it.remoteIdentityKey == t.curveKey }
                }
                if (olmIndex < 0) {
                    val otkB64 = freshOtkB64 ?: continue
                    val createdOlm = OlmCrypto.createOutboundOlmSession(ourIdentity, t.curveKey, otkB64)
                    active.olmSessions.add(0, createdOlm.toSerialized())
                    olmIndex = 0
                }

                val runtimeOlm = active.olmSessions[olmIndex].toRuntime()
                val fullPayload = t.innerEvent + mapOf(
                    "recipient" to t.userId,
                    "recipient_keys" to mapOf("ed25519" to t.edKey)
                )
                val (msgType, cipherBody) = OlmCrypto.encryptOlmMessage(
                    ourIdentity = ourIdentity,
                    session = runtimeOlm,
                    plaintext = gson.toJson(fullPayload).toByteArray(Charsets.UTF_8)
                )
                active.olmSessions[olmIndex] = runtimeOlm.toSerialized()

                val encryptedPayload = mapOf(
                    "algorithm" to "m.olm.v1.curve25519-aes-sha2",
                    "sender_key" to ourIdentityB64,
                    "ciphertext" to mapOf(
                        t.curveKey to mapOf(
                            "type" to msgType,
                            "body" to cipherBody
                        )
                    )
                )
                toDeviceMessages.getOrPut(t.userId) { mutableMapOf() }[t.deviceId] = encryptedPayload
                attemptedCurveKeys.add(t.curveKey)
            }
            persistLocked(active)
        }

        if (toDeviceMessages.isEmpty()) return emptySet()
        return runCatching {
            api.sendToDeviceEncrypted(session, "secuex_td_${UUID.randomUUID()}", toDeviceMessages)
            attemptedCurveKeys
        }.onFailure {
            Log.w("SecuexE2EE", "Failed to sendToDevice encrypted events: ${it.message}")
        }.getOrDefault(emptySet())
    }

    private fun decryptOlmForStoreLocked(
        active: SerializedE2eeStore,
        senderKey: String,
        msgType: Int,
        body: String
    ): ByteArray {
        val ourIdentity = Curve25519KeyPair(
            MatrixBase64.decode(active.identityPrivateB64),
            MatrixBase64.decode(active.identityPublicB64)
        )
        return if (msgType == 0) {
            // Matrix Olm spec: sender keeps using PreKey until receiver replies.
            // Check existing sessions from the same baseKey / senderKey before consuming an OTK!
            val (baseKeyB64, innerBytes) = OlmCrypto.extractPreKeyInfo(body)
            val existingCandidates = active.olmSessions.indices
                .filter { active.olmSessions[it].remoteIdentityKey == senderKey }
                .sortedByDescending { active.olmSessions[it].sessionId == baseKeyB64 }
            for (idx in existingCandidates) {
                val runtime = active.olmSessions[idx].toRuntime()
                val attempt = runCatching { OlmCrypto.decryptNormalOlmBytes(runtime, innerBytes) }
                if (attempt.isSuccess) {
                    active.olmSessions[idx] = runtime.toSerialized()
                    return attempt.getOrThrow()
                }
            }

            var usedOtkPub: String? = null
            val (newSession, plaintext) = OlmCrypto.decryptInboundPreKeyOlmMessage(
                ourIdentity = ourIdentity,
                ourOneTimePrivateKeyLookup = { pubB64 ->
                    active.oneTimePrivateKeys[pubB64]?.let {
                        usedOtkPub = pubB64
                        MatrixBase64.decode(it)
                    }
                },
                senderIdentityKeyBase64 = senderKey,
                bodyBase64 = body
            )
            usedOtkPub?.let { active.oneTimePrivateKeys.remove(it) }
            active.olmSessions.add(0, newSession.toSerialized())
            plaintext
        } else {
            val matching = active.olmSessions.indices.filter {
                active.olmSessions[it].remoteIdentityKey == senderKey
            }
            var lastErr: Throwable? = null
            for (idx in matching) {
                val runtime = active.olmSessions[idx].toRuntime()
                val attempt = runCatching { OlmCrypto.decryptOlmNormalMessage(runtime, body) }
                if (attempt.isSuccess) {
                    active.olmSessions[idx] = runtime.toSerialized()
                    return attempt.getOrThrow()
                }
                lastErr = attempt.exceptionOrNull()
            }
            throw lastErr ?: IllegalStateException("No matching Olm session for $senderKey")
        }
    }

    private fun handleDecryptedToDeviceLocked(
        active: SerializedE2eeStore,
        senderKey: String,
        ev: JsonObject
    ): String? {
        val type = ev.get("type")?.asString ?: return null
        val content = ev.getAsJsonObject("content") ?: return null
        if (type == "m.room_key" || type == "m.forwarded_room_key") {
            val algo = content.get("algorithm")?.asString ?: return null
            if (algo != "m.megolm.v1.aes-sha2") return null
            val roomId = content.get("room_id")?.asString ?: return null
            val sessionId = content.get("session_id")?.asString ?: return null
            val sessionKey = content.get("session_key")?.asString ?: return null
            val effectiveSenderKey = content.get("sender_key")?.asString ?: senderKey

            val mapKey = "$roomId|$sessionId"
            val parsed = OlmCrypto.parseMegolmInboundSession(roomId, sessionId, effectiveSenderKey, sessionKey)
            val existing = active.inboundMegolm[mapKey]
            // Only replace if we have no session or the incoming session starts earlier
            if (existing == null || parsed.initialIndex < existing.initialIndex) {
                active.inboundMegolm[mapKey] = parsed.toSerialized()
                return mapKey
            }
        }
        return null
    }

    private fun getOrCreateStoreLocked(session: MatrixSession): SerializedE2eeStore {
        store?.let {
            if (it.userId == session.userId && it.deviceId == session.deviceId) return it
        }
        val savedJson = storage.loadE2eeStoreJson()
        val parsed = if (!savedJson.isNullOrBlank()) {
            runCatching { gson.fromJson(savedJson, SerializedE2eeStore::class.java) }.getOrNull()
        } else null

        if (parsed != null && parsed.userId == session.userId && parsed.deviceId == session.deviceId) {
            val archived = loadInboundArchiveLocked(session.userId)
            val mergedFromArchive = mergeMegolmInboundMaps(parsed.inboundMegolm, archived)
            if (parsed.inboundMegolm.isNotEmpty()) {
                saveInboundArchiveLocked(session.userId, parsed.inboundMegolm)
            }
            store = parsed
            if (mergedFromArchive) {
                persistLocked(parsed, archiveMegolm = false)
            } else {
                emitStatusLocked(parsed)
            }
            return parsed
        }

        // Preserve any inbound Megolm keys from a previous device store of the same user before rotating device identity
        if (parsed != null && parsed.userId == session.userId && parsed.inboundMegolm.isNotEmpty()) {
            saveInboundArchiveLocked(session.userId, parsed.inboundMegolm)
        }

        val idPair = OlmCrypto.generateCurve25519KeyPair()
        val signPair = OlmCrypto.generateEd25519KeyPair()
        val restoredInbound = mutableMapOf<String, SerializedMegolmInbound>()
        val archived = loadInboundArchiveLocked(session.userId)
        mergeMegolmInboundMaps(restoredInbound, archived)
        if (restoredInbound.isNotEmpty()) {
            Log.i("SecuexE2EE", "Restored ${restoredInbound.size} archived Megolm room keys for ${session.userId}")
        }
        val created = SerializedE2eeStore(
            userId = session.userId,
            deviceId = session.deviceId,
            identityPrivateB64 = MatrixBase64.encode(idPair.privateKey),
            identityPublicB64 = idPair.publicBase64,
            signingPrivateB64 = MatrixBase64.encode(signPair.privateKey),
            signingPublicB64 = signPair.publicBase64,
            inboundMegolm = restoredInbound
        )
        store = created
        persistLocked(created, archiveMegolm = false)
        return created
    }

    private fun loadInboundArchiveLocked(userId: String): Map<String, SerializedMegolmInbound> {
        val raw = storage.loadMegolmArchiveJson(userId) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, SerializedMegolmInbound>>() {}.type
            gson.fromJson<Map<String, SerializedMegolmInbound>>(raw, type) ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun saveInboundArchiveLocked(
        userId: String,
        inboundMegolm: Map<String, SerializedMegolmInbound>
    ) {
        if (inboundMegolm.isEmpty()) return
        val merged = loadInboundArchiveLocked(userId).toMutableMap()
        val changed = mergeMegolmInboundMaps(merged, inboundMegolm)
        if (changed) {
            storage.saveMegolmArchiveJson(userId, gson.toJson(merged))
        }
    }

    private fun buildKeyUploadPayloadLocked(
        active: SerializedE2eeStore,
        includeDeviceKeys: Boolean = true,
        otkCount: Int = 50
    ): JsonObject {
        val signingPriv = MatrixBase64.decode(active.signingPrivateB64)
        val root = JsonObject()

        if (includeDeviceKeys) {
            val deviceKeys = mapOf(
                "user_id" to active.userId,
                "device_id" to active.deviceId,
                "algorithms" to listOf("m.olm.v1.curve25519-aes-sha2", "m.megolm.v1.aes-sha2"),
                "keys" to mapOf(
                    "curve25519:${active.deviceId}" to active.identityPublicB64,
                    "ed25519:${active.deviceId}" to active.signingPublicB64
                )
            )
            val canonical = MatrixCanonicalJson.encode(gson.toJson(deviceKeys))
            val sig = MatrixBase64.encode(OlmCrypto.signEd25519(signingPriv, canonical.toByteArray(Charsets.UTF_8)))
            val deviceKeysJson = JsonParser.parseString(gson.toJson(deviceKeys)).asJsonObject
            val sigs = JsonObject().apply {
                add(active.userId, JsonObject().apply {
                    addProperty("ed25519:${active.deviceId}", sig)
                })
            }
            deviceKeysJson.add("signatures", sigs)
            root.add("device_keys", deviceKeysJson)
        }

        if (otkCount > 0) {
            val otkObj = JsonObject()
            repeat(otkCount) {
                val kp = OlmCrypto.generateCurve25519KeyPair()
                val keyId = "AAAA" + active.nextOtkCounter.toString().padStart(4, '0')
                active.nextOtkCounter++
                active.oneTimePrivateKeys[kp.publicBase64] = MatrixBase64.encode(kp.privateKey)

                val canonicalOtk = MatrixCanonicalJson.encode("""{"key":"${kp.publicBase64}"}""")
                val sig = MatrixBase64.encode(
                    OlmCrypto.signEd25519(signingPriv, canonicalOtk.toByteArray(Charsets.UTF_8))
                )
                val entry = JsonObject().apply {
                    addProperty("key", kp.publicBase64)
                    add("signatures", JsonObject().apply {
                        add(active.userId, JsonObject().apply {
                            addProperty("ed25519:${active.deviceId}", sig)
                        })
                    })
                }
                otkObj.add("signed_curve25519:$keyId", entry)
            }
            root.add("one_time_keys", otkObj)
            persistLocked(active)
        }
        return root
    }

    private fun persistLocked(active: SerializedE2eeStore, archiveMegolm: Boolean = false) {
        storage.saveE2eeStoreJson(gson.toJson(active))
        if (archiveMegolm) {
            saveInboundArchiveLocked(active.userId, active.inboundMegolm)
        }
        emitStatusLocked(active)
    }

    private fun emitStatusLocked(active: SerializedE2eeStore) {
        _status.value = E2eeStatusSnapshot(
            initialized = true,
            fingerprint = active.signingPublicB64.chunked(4).joinToString(" "),
            identityKey = active.identityPublicB64,
            megolmRoomKeyCount = active.inboundMegolm.size,
            olmSessionCount = active.olmSessions.size,
            keysUploaded = active.deviceKeysUploaded
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun OlmSessionState.toSerialized() = SerializedOlmSession(
        sessionId = sessionId,
        remoteIdentityKey = remoteIdentityKey,
        rootKeyB64 = MatrixBase64.encode(rootKey),
        sendChainKeyB64 = sendChainKey?.let { MatrixBase64.encode(it) },
        sendChainIndex = sendChainIndex,
        sendRatchetPrivB64 = sendRatchetPrivate?.let { MatrixBase64.encode(it) },
        sendRatchetPubB64 = sendRatchetPublic?.let { MatrixBase64.encode(it) },
        recvChainKeyB64 = recvChainKey?.let { MatrixBase64.encode(it) },
        recvChainIndex = recvChainIndex,
        recvRatchetPubB64 = recvRatchetPublic?.let { MatrixBase64.encode(it) },
        skippedMessageKeysB64 = skippedMessageKeys.mapValues { MatrixBase64.encode(it.value) },
        pendingPreKeyOtk = pendingPreKeyOneTimeKey,
        pendingPreKeyBase = pendingPreKeyBaseKey,
        needsInitialRatchetSend = needsInitialRatchetSend
    )

    private fun SerializedOlmSession.toRuntime() = OlmSessionState(
        sessionId = sessionId,
        remoteIdentityKey = remoteIdentityKey,
        rootKey = MatrixBase64.decode(rootKeyB64),
        sendChainKey = sendChainKeyB64?.let { MatrixBase64.decode(it) },
        sendChainIndex = sendChainIndex,
        sendRatchetPrivate = sendRatchetPrivB64?.let { MatrixBase64.decode(it) },
        sendRatchetPublic = sendRatchetPubB64?.let { MatrixBase64.decode(it) },
        recvChainKey = recvChainKeyB64?.let { MatrixBase64.decode(it) },
        recvChainIndex = recvChainIndex,
        recvRatchetPublic = recvRatchetPubB64?.let { MatrixBase64.decode(it) },
        skippedMessageKeys = skippedMessageKeysB64.mapValues { MatrixBase64.decode(it.value) }.toMutableMap(),
        pendingPreKeyOneTimeKey = pendingPreKeyOtk,
        pendingPreKeyBaseKey = pendingPreKeyBase,
        needsInitialRatchetSend = needsInitialRatchetSend
    )

    private fun MegolmInboundSession.toSerialized() = SerializedMegolmInbound(
        roomId = roomId,
        sessionId = sessionId,
        senderKey = senderKey,
        signingPublicB64 = MatrixBase64.encode(signingPublicKey),
        initialIndex = initialIndex,
        initialPartsB64 = initialParts.map { MatrixBase64.encode(it) },
        currentIndex = currentIndex,
        currentPartsB64 = currentParts.map { MatrixBase64.encode(it) }
    )

    private fun SerializedMegolmInbound.toRuntime() = MegolmInboundSession(
        roomId = roomId,
        sessionId = sessionId,
        senderKey = senderKey,
        signingPublicKey = MatrixBase64.decode(signingPublicB64),
        initialIndex = initialIndex,
        initialParts = initialPartsB64.map { MatrixBase64.decode(it) },
        currentIndex = currentIndex,
        currentParts = Array(4) { i -> MatrixBase64.decode(currentPartsB64[i]) }
    )

    private fun MegolmOutboundSession.toSerialized() = SerializedMegolmOutbound(
        roomId = roomId,
        sessionId = sessionId,
        signingPrivateB64 = MatrixBase64.encode(signingPrivateKey),
        signingPublicB64 = MatrixBase64.encode(signingPublicKey),
        currentIndex = currentIndex,
        currentPartsB64 = currentParts.map { MatrixBase64.encode(it) },
        sharedDeviceKeys = sharedDeviceKeys.toMutableList()
    )

    private fun SerializedMegolmOutbound.toRuntime() = MegolmOutboundSession(
        roomId = roomId,
        sessionId = sessionId,
        signingPrivateKey = MatrixBase64.decode(signingPrivateB64),
        signingPublicKey = MatrixBase64.decode(signingPublicB64),
        currentIndex = currentIndex,
        currentParts = Array(4) { i -> MatrixBase64.decode(currentPartsB64[i]) },
        sharedDeviceKeys = sharedDeviceKeys.toMutableSet()
    )
}
