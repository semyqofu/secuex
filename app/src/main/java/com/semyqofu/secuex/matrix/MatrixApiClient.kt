package com.semyqofu.secuex.matrix

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MatrixApiException(
    val statusCode: Int,
    val errcode: String?,
    override val message: String
) : IOException(message)

class MatrixApiClient(
    private val httpClient: OkHttpClient = defaultClient(),
    private val syncClient: OkHttpClient = httpClient.newBuilder()
        .readTimeout(45, TimeUnit.SECONDS)
        .build(),
    private val quickLookupClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build(),
    private val gson: Gson = Gson()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    suspend fun resolveHomeserverBaseUrl(serverInput: String): String = withContext(Dispatchers.IO) {
        val normalized = normalizeServerUrl(serverInput)
        val discovered = lookupWellKnownBaseUrl(normalized)
        if (!discovered.isNullOrBlank() && discovered != normalized) {
            if (isHomeserverReachable(discovered)) {
                return@withContext discovered
            }
            Log.w(
                "SecuexMatrix",
                ".well-known base_url $discovered is unreachable, falling back to $normalized"
            )
        }
        normalized
    }

    private fun lookupWellKnownBaseUrl(normalized: String): String? = runCatching {
        val wkReq = Request.Builder()
            .url("${normalized.trimEnd('/')}/.well-known/matrix/client")
            .get()
            .build()
        quickLookupClient.newCall(wkReq).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body.string()
            val obj = JsonParser.parseString(body).asJsonObject
            obj.getAsJsonObject("m.homeserver")
                ?.get("base_url")
                ?.asString
                ?.trim()
                ?.trimEnd('/')
                ?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()

    private fun isHomeserverReachable(baseUrl: String): Boolean = runCatching {
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/_matrix/client/versions")
            .get()
            .build()
        quickLookupClient.newCall(req).execute().use { resp ->
            resp.isSuccessful
        }
    }.getOrDefault(false)

    suspend fun discoverHomeserver(serverInput: String): HomeserverInfo = withContext(Dispatchers.IO) {
        val normalized = normalizeServerUrl(serverInput)
        val serverName = normalized.removePrefix("https://").removePrefix("http://").substringBefore('/')

        // Try .well-known/matrix/client first (best effort, fast timeout)
        val discovered = lookupWellKnownBaseUrl(normalized)
        val candidates = listOfNotNull(discovered, normalized).distinct()

        var baseUrl = candidates.first()
        val versionsObj = if (candidates.size > 1) {
            val primaryResult = runCatching {
                executeJson(
                    client = quickLookupClient,
                    request = Request.Builder()
                        .url("$baseUrl/_matrix/client/versions")
                        .get()
                        .build()
                )
            }
            if (primaryResult.isSuccess) {
                primaryResult.getOrThrow()
            } else {
                Log.w(
                    "SecuexMatrix",
                    ".well-known base_url $baseUrl failed (${primaryResult.exceptionOrNull()?.message}), falling back to ${candidates[1]}"
                )
                baseUrl = candidates[1]
                executeJson(
                    client = httpClient,
                    request = Request.Builder()
                        .url("$baseUrl/_matrix/client/versions")
                        .get()
                        .build()
                )
            }
        } else {
            executeJson(
                client = httpClient,
                request = Request.Builder()
                    .url("$baseUrl/_matrix/client/versions")
                    .get()
                    .build()
            )
        }
        val versions = versionsObj.getAsJsonArray("versions")
            ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
            ?: emptyList()

        val loginObj = executeJson(
            client = httpClient,
            request = Request.Builder()
                .url("$baseUrl/_matrix/client/v3/login")
                .get()
                .build()
        )
        val flows = loginObj.getAsJsonArray("flows")
            ?.mapNotNull { it.asJsonObject.get("type")?.asString }
            ?: emptyList()

        // Probe registration capabilities via empty UIAA request (best effort)
        val (regSupported, regFlows, regNote) = probeRegistrationFlows(baseUrl)

        HomeserverInfo(
            baseUrl = baseUrl,
            serverName = serverName,
            supportsPassword = "m.login.password" in flows,
            supportsSso = "m.login.sso" in flows,
            versions = versions,
            registrationSupported = regSupported,
            registrationFlows = regFlows,
            registrationNote = regNote
        )
    }

    private fun probeRegistrationFlows(baseUrl: String): Triple<Boolean, List<List<String>>, String?> {
        return runCatching {
            val req = Request.Builder()
                .url("$baseUrl/_matrix/client/v3/register")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body.string()
                Log.d("SecuexMatrix", "POST /register probe -> ${resp.code}")
                if (resp.code == 401) {
                    val obj = JsonParser.parseString(body).asJsonObject
                    val parsedFlows = obj.getAsJsonArray("flows")?.mapNotNull { flowEl ->
                        flowEl.asJsonObject.getAsJsonArray("stages")
                            ?.mapNotNull { stageEl -> if (stageEl.isJsonPrimitive) stageEl.asString else null }
                    } ?: emptyList()
                    Triple(true, parsedFlows, null)
                } else if (resp.isSuccessful) {
                    Triple(true, listOf(emptyList()), null)
                } else {
                    val errMsg = runCatching {
                        JsonParser.parseString(body).asJsonObject.get("error")?.asString
                    }.getOrNull() ?: "HTTP ${resp.code}"
                    Triple(false, emptyList(), errMsg)
                }
            }
        }.getOrElse { err ->
            Log.w("SecuexMatrix", "POST /register probe exception: ${err.message}", err)
            Triple(false, emptyList(), err.message)
        }
    }

    suspend fun registerAccount(
        homeserverUrl: String,
        username: String,
        password: String,
        registrationToken: String? = null
    ): MatrixSession = withContext(Dispatchers.IO) {
        val baseUrl = normalizeServerUrl(homeserverUrl)
        val cleanUser = username.trim().removePrefix("@").substringBefore(':')
        val basePayload = mutableMapOf<String, Any>(
            "username" to cleanUser,
            "password" to password,
            "initial_device_display_name" to "Secuex Android"
        )

        val probeReq = Request.Builder()
            .url("$baseUrl/_matrix/client/v3/register")
            .post(gson.toJson(basePayload).toRequestBody(jsonMediaType))
            .build()

        val initialObj: JsonObject? = httpClient.newCall(probeReq).execute().use { resp ->
            val bodyStr = resp.body.string()
            Log.d("SecuexMatrix", "POST /register initial -> ${resp.code}")
            if (resp.isSuccessful) {
                JsonParser.parseString(bodyStr).asJsonObject
            } else if (resp.code == 401) {
                val uiaa = runCatching { JsonParser.parseString(bodyStr).asJsonObject }.getOrNull()
                val sessionId = uiaa?.get("session")?.asString
                    ?: throw MatrixApiException(401, "M_UNKNOWN", "Missing UIAA session")
                val flows = uiaa.getAsJsonArray("flows")?.mapNotNull { flowEl ->
                    flowEl.asJsonObject.getAsJsonArray("stages")
                        ?.mapNotNull { st -> if (st.isJsonPrimitive) st.asString else null }
                } ?: emptyList()

                val dummyOnly = flows.any { it == listOf("m.login.dummy") }
                val tokenFlow = flows.firstOrNull { stages ->
                    stages.contains("m.login.registration_token") &&
                        stages.all { it == "m.login.registration_token" || it == "m.login.dummy" }
                }

                when {
                    !registrationToken.isNullOrBlank() && tokenFlow != null -> {
                        var resultObj: JsonObject? = null
                        for (stage in tokenFlow) {
                            val authMap = mutableMapOf<String, Any>(
                                "type" to stage,
                                "session" to sessionId
                            )
                            if (stage == "m.login.registration_token") {
                                authMap["token"] = registrationToken.trim()
                            }
                            val stepPayload = basePayload + ("auth" to authMap)
                            val stepReq = Request.Builder()
                                .url("$baseUrl/_matrix/client/v3/register")
                                .post(gson.toJson(stepPayload).toRequestBody(jsonMediaType))
                                .build()
                            httpClient.newCall(stepReq).execute().use { stepResp ->
                                val stepBody = stepResp.body.string()
                                if (stepResp.isSuccessful) {
                                    resultObj = JsonParser.parseString(stepBody).asJsonObject
                                } else if (stepResp.code != 401) {
                                    val errObj = runCatching { JsonParser.parseString(stepBody).asJsonObject }.getOrNull()
                                    throw MatrixApiException(
                                        stepResp.code,
                                        errObj?.get("errcode")?.asString,
                                        errObj?.get("error")?.asString ?: "Registration failed (${stepResp.code})"
                                    )
                                }
                            }
                        }
                        resultObj ?: throw MatrixApiException(401, "M_UNAUTHORIZED", "Registration did not complete")
                    }
                    dummyOnly -> {
                        val stepPayload = basePayload + (
                            "auth" to mapOf(
                                "type" to "m.login.dummy",
                                "session" to sessionId
                            )
                        )
                        executeJson(
                            client = httpClient,
                            request = Request.Builder()
                                .url("$baseUrl/_matrix/client/v3/register")
                                .post(gson.toJson(stepPayload).toRequestBody(jsonMediaType))
                                .build()
                        )
                    }
                    tokenFlow != null && registrationToken.isNullOrBlank() -> {
                        throw MatrixApiException(
                            401,
                            "M_REGISTRATION_TOKEN_REQUIRED",
                            "This homeserver requires a registration token."
                        )
                    }
                    else -> {
                        val stageSummary = flows.firstOrNull()?.joinToString(" + ") ?: "browser verification"
                        throw MatrixApiException(
                            401,
                            "M_UIAA_UNSUPPORTED",
                            "Server requires $stageSummary. Try Browser (SSO) or register on the server website."
                        )
                    }
                }
            } else {
                val errObj = runCatching { JsonParser.parseString(bodyStr).asJsonObject }.getOrNull()
                throw MatrixApiException(
                    resp.code,
                    errObj?.get("errcode")?.asString,
                    errObj?.get("error")?.asString ?: "Registration error HTTP ${resp.code}"
                )
            }
        }

        val obj = initialObj ?: throw MatrixApiException(500, "M_UNKNOWN", "Empty registration response")
        val userId = obj.get("user_id")?.asString
            ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing user_id")
        val accessToken = obj.get("access_token")?.asString
            ?: throw MatrixApiException(500, "M_UNKNOWN", "Registration succeeded but no access_token returned (email confirmation may be required)")
        val deviceId = obj.get("device_id")?.asString ?: "SECUEX_DEVICE"

        MatrixSession(
            homeserverUrl = baseUrl,
            userId = userId,
            accessToken = accessToken,
            deviceId = deviceId
        )
    }

    fun buildSsoRedirectUrl(baseUrl: String, redirectUrl: String = "secuex://auth"): String {
        val cleanBase = normalizeServerUrl(baseUrl)
        return "$cleanBase/_matrix/client/v3/login/sso/redirect?redirectUrl=${encodeSegment(redirectUrl)}"
    }

    suspend fun loginWithToken(
        homeserverUrl: String,
        loginToken: String
    ): MatrixSession = withContext(Dispatchers.IO) {
        val baseUrl = normalizeServerUrl(homeserverUrl)
        val payload = mapOf(
            "type" to "m.login.token",
            "token" to loginToken.trim(),
            "initial_device_display_name" to "Secuex Android"
        )
        val obj = executeJson(
            client = httpClient,
            request = Request.Builder()
                .url("$baseUrl/_matrix/client/v3/login")
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        val userId = obj.get("user_id")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing user_id")
        val accessToken = obj.get("access_token")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing access_token")
        val deviceId = obj.get("device_id")?.asString ?: "SECUEX_DEVICE"

        MatrixSession(
            homeserverUrl = baseUrl,
            userId = userId,
            accessToken = accessToken,
            deviceId = deviceId
        )
    }

    suspend fun loginWithPassword(
        homeserverUrl: String,
        username: String,
        password: String
    ): MatrixSession = withContext(Dispatchers.IO) {
        val baseUrl = homeserverUrl.trimEnd('/')
        val payload = mapOf(
            "type" to "m.login.password",
            "identifier" to mapOf(
                "type" to "m.id.user",
                "user" to username.trim()
            ),
            "password" to password,
            "initial_device_display_name" to "Secuex Android"
        )
        val obj = executeJson(
            client = httpClient,
            request = Request.Builder()
                .url("$baseUrl/_matrix/client/v3/login")
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        val userId = obj.get("user_id")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing user_id")
        val accessToken = obj.get("access_token")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing access_token")
        val deviceId = obj.get("device_id")?.asString ?: "SECUEX_DEVICE"
        val resolvedBase = obj.getAsJsonObject("well_known")
            ?.getAsJsonObject("m.homeserver")
            ?.get("base_url")
            ?.asString
            ?.trimEnd('/') ?: baseUrl

        MatrixSession(
            homeserverUrl = resolvedBase,
            userId = userId,
            accessToken = accessToken,
            deviceId = deviceId
        )
    }

    suspend fun getProfile(session: MatrixSession): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val encodedUser = encodeSegment(session.userId)
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/profile/$encodedUser")
                .get()
                .build()
        )
        val displayName = obj.get("displayname")?.takeIf { !it.isJsonNull }?.asString
        val avatarUrl = obj.get("avatar_url")?.takeIf { !it.isJsonNull }?.asString
        displayName to avatarUrl
    }

    suspend fun setAvatarUrl(session: MatrixSession, mxcUrl: String) = withContext(Dispatchers.IO) {
        val encodedUser = encodeSegment(session.userId)
        val payload = mapOf("avatar_url" to mxcUrl)
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/profile/$encodedUser/avatar_url"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun setDisplayName(session: MatrixSession, displayName: String) = withContext(Dispatchers.IO) {
        val encodedUser = encodeSegment(session.userId)
        val payload = mapOf("displayname" to displayName.trim())
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/profile/$encodedUser/displayname"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun setRoomAvatar(session: MatrixSession, roomId: String, mxcUrl: String) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val payload = mapOf("url" to mxcUrl)
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/state/m.room.avatar"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun setRoomName(session: MatrixSession, roomId: String, name: String) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val payload = mapOf("name" to name)
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/state/m.room.name"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun enableRoomEncryption(session: MatrixSession, roomId: String) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val payload = mapOf("algorithm" to "m.megolm.v1.aes-sha2")
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/state/m.room.encryption"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sync(
        session: MatrixSession,
        since: String?,
        timeoutMs: Long = 30_000L,
        setPresence: String = "online"
    ): JsonObject = withContext(Dispatchers.IO) {
        val baseUrl = "${session.homeserverUrl}/_matrix/client/v3/sync".toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid homeserver URL: ${session.homeserverUrl}")

        val urlBuilder = baseUrl.newBuilder()
            .addQueryParameter("timeout", if (since == null) "0" else timeoutMs.toString())
            .addQueryParameter("set_presence", setPresence)
        if (!since.isNullOrBlank()) {
            urlBuilder.addQueryParameter("since", since)
        } else {
            // Lightweight initial sync filter for fast startup
            val filterJson = """{"room":{"timeline":{"limit":30},"state":{"lazy_load_members":true}}}"""
            urlBuilder.addQueryParameter("filter", filterJson)
        }

        executeJson(
            client = syncClient,
            request = authedRequest(session, urlBuilder.build().toString())
                .get()
                .build()
        )
    }

    suspend fun sendTextMessage(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        body: String,
        replyTo: TimelineMessage? = null
    ): String = withContext(Dispatchers.IO) {
        val payload = if (replyTo != null) {
            val fallbackBody = "> <${replyTo.senderId}> ${replyTo.body.lineSequence().firstOrNull().orEmpty()}\n\n$body"
            mapOf(
                "msgtype" to "m.text",
                "body" to fallbackBody,
                "m.relates_to" to mapOf(
                    "m.in_reply_to" to mapOf("event_id" to replyTo.eventId)
                )
            )
        } else {
            mapOf(
                "msgtype" to "m.text",
                "body" to body
            )
        }

        val encodedRoom = encodeSegment(roomId)
        val encodedTxn = encodeSegment(txnId)
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/send/m.room.message/$encodedTxn"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("event_id")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing event_id")
    }

    suspend fun editTextMessage(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        targetEventId: String,
        newBody: String
    ): String = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "msgtype" to "m.text",
            "body" to "* $newBody",
            "m.new_content" to mapOf(
                "msgtype" to "m.text",
                "body" to newBody
            ),
            "m.relates_to" to mapOf(
                "rel_type" to "m.replace",
                "event_id" to targetEventId
            )
        )
        val encodedRoom = encodeSegment(roomId)
        val encodedTxn = encodeSegment(txnId)
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/send/m.room.message/$encodedTxn"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("event_id")?.asString ?: ""
    }

    suspend fun uploadKeysRaw(
        session: MatrixSession,
        bodyJson: String
    ): String = withContext(Dispatchers.IO) {
        val sanitizedBody = stripNullTopLevelFields(bodyJson)
        executeRawJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/keys/upload")
                .post(sanitizedBody.toRequestBody(jsonMediaType))
                .build()
        )
    }

    internal fun stripNullTopLevelFields(bodyJson: String): String {
        val obj = runCatching { JsonParser.parseString(bodyJson).asJsonObject }.getOrNull()
            ?: return bodyJson
        val nullKeys = obj.entrySet()
            .filter { it.value.isJsonNull }
            .map { it.key }
        nullKeys.forEach { obj.remove(it) }
        return obj.toString()
    }

    suspend fun queryKeysRaw(
        session: MatrixSession,
        userIds: List<String>
    ): String = withContext(Dispatchers.IO) {
        val deviceKeysMap = userIds.distinct().associateWith { emptyList<String>() }
        val payload = mapOf("device_keys" to deviceKeysMap)
        executeRawJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/keys/query")
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun claimKeysRaw(
        session: MatrixSession,
        oneTimeKeys: Map<String, Map<String, String>>
    ): String = withContext(Dispatchers.IO) {
        val payload = mapOf("one_time_keys" to oneTimeKeys)
        executeRawJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/keys/claim")
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sendToDeviceRaw(
        session: MatrixSession,
        eventType: String,
        txnId: String,
        messagesJson: String
    ): String = withContext(Dispatchers.IO) {
        val encodedType = encodeSegment(eventType)
        val encodedTxn = encodeSegment(txnId)
        val body = """{"messages":$messagesJson}"""
        executeRawJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/sendToDevice/$encodedType/$encodedTxn"
            )
                .put(body.toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun uploadSignaturesRaw(
        session: MatrixSession,
        signedKeysJson: String
    ): String = withContext(Dispatchers.IO) {
        executeRawJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/keys/signatures/upload"
            )
                .post(signedKeysJson.toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun backupRoomKeysRaw(
        session: MatrixSession,
        version: String,
        roomsJson: String
    ): String = withContext(Dispatchers.IO) {
        val encodedVersion = encodeSegment(version)
        val body = """{"rooms":$roomsJson}"""
        executeRawJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/room_keys/keys?version=$encodedVersion"
            )
                .put(body.toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sendRoomEventRaw(
        session: MatrixSession,
        roomId: String,
        eventType: String,
        txnId: String,
        contentJson: String
    ): String = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val encodedType = encodeSegment(eventType)
        val encodedTxn = encodeSegment(txnId)
        executeRawJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/send/$encodedType/$encodedTxn"
            )
                .put(contentJson.toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sendEncryptedRoomEventRaw(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        encryptedContentJson: String
    ): String {
        val raw = sendRoomEventRaw(session, roomId, "m.room.encrypted", txnId, encryptedContentJson)
        val obj = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
        return obj?.get("event_id")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing event_id")
    }

    suspend fun downloadMxcBytes(session: MatrixSession, mxcUrl: String): ByteArray = withContext(Dispatchers.IO) {
        val path = mxcUrl.removePrefix("mxc://")
        val slash = path.indexOf('/')
        require(slash > 0 && slash < path.lastIndex) { "Invalid mxc URI" }
        val server = encodeSegment(path.substring(0, slash))
        val mediaId = encodeSegment(path.substring(slash + 1))
        val urls = listOf(
            "${session.homeserverUrl}/_matrix/client/v1/media/download/$server/$mediaId",
            "${session.homeserverUrl}/_matrix/media/v3/download/$server/$mediaId"
        )
        for (url in urls) {
            val req = authedRequest(session, url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    return@withContext resp.body.bytes()
                }
            }
        }
        throw MatrixApiException(404, "M_NOT_FOUND", "Could not download media")
    }

    suspend fun uploadMedia(
        session: MatrixSession,
        bytes: ByteArray,
        mimeType: String,
        filename: String
    ): String = withContext(Dispatchers.IO) {
        val url = "${session.homeserverUrl}/_matrix/media/v3/upload".toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("filename", filename)
            .build()
            .toString()
        val body = bytes.toRequestBody(mimeType.toMediaType())
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(session, url)
                .post(body)
                .build()
        )
        obj.get("content_uri")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing content_uri")
    }

    suspend fun sendMediaMessage(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        msgType: String,
        filename: String,
        mxcUrl: String,
        mimeType: String,
        sizeBytes: Long,
        caption: String? = null,
        infoExtras: Map<String, Any> = emptyMap(),
        extraContent: Map<String, Any> = emptyMap()
    ): String = withContext(Dispatchers.IO) {
        val displayBody = caption?.trim()?.takeIf { it.isNotBlank() } ?: filename
        val infoMap = buildMap<String, Any> {
            put("mimetype", mimeType)
            put("size", sizeBytes)
            putAll(infoExtras)
        }
        val payload = buildMap<String, Any> {
            put("msgtype", msgType)
            put("body", displayBody)
            put("filename", filename)
            put("url", mxcUrl)
            put("info", infoMap)
            putAll(extraContent)
        }
        val encodedRoom = encodeSegment(roomId)
        val encodedTxn = encodeSegment(txnId)
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/send/m.room.message/$encodedTxn"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("event_id")?.asString ?: ""
    }

    suspend fun sendImageMessage(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        filename: String,
        mxcUrl: String,
        mimeType: String,
        sizeBytes: Int,
        caption: String? = null
    ): String = sendMediaMessage(
        session = session,
        roomId = roomId,
        txnId = txnId,
        msgType = "m.image",
        filename = filename,
        mxcUrl = mxcUrl,
        mimeType = mimeType,
        sizeBytes = sizeBytes.toLong(),
        caption = caption
    )

    suspend fun sendReaction(
        session: MatrixSession,
        roomId: String,
        txnId: String,
        targetEventId: String,
        emoji: String
    ): String = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "m.relates_to" to mapOf(
                "rel_type" to "m.annotation",
                "event_id" to targetEventId,
                "key" to emoji
            )
        )
        val encodedRoom = encodeSegment(roomId)
        val encodedTxn = encodeSegment(txnId)
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/send/m.reaction/$encodedTxn"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("event_id")?.asString ?: ""
    }

    suspend fun redactEvent(
        session: MatrixSession,
        roomId: String,
        eventId: String,
        txnId: String
    ) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val encodedEvent = encodeSegment(eventId)
        val encodedTxn = encodeSegment(txnId)
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/redact/$encodedEvent/$encodedTxn"
            )
                .put("{}".toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sendTyping(
        session: MatrixSession,
        roomId: String,
        typing: Boolean,
        timeoutMs: Long = 10_000L
    ) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val encodedUser = encodeSegment(session.userId)
        val payload = if (typing) {
            mapOf("typing" to true, "timeout" to timeoutMs)
        } else {
            mapOf("typing" to false)
        }
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/typing/$encodedUser"
            )
                .put(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun sendReadReceipt(
        session: MatrixSession,
        roomId: String,
        eventId: String
    ) = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val encodedEvent = encodeSegment(eventId)
        executeJson(
            client = httpClient,
            request = authedRequest(
                session,
                "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/receipt/m.read/$encodedEvent"
            )
                .post("{}".toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun joinRoom(
        session: MatrixSession,
        roomIdOrAlias: String
    ): String = withContext(Dispatchers.IO) {
        val encoded = encodeSegment(roomIdOrAlias.trim())
        val obj = executeJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/join/$encoded")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("room_id")?.asString ?: roomIdOrAlias
    }

    suspend fun leaveRoom(
        session: MatrixSession,
        roomId: String
    ) = withContext(Dispatchers.IO) {
        val encoded = encodeSegment(roomId)
        executeJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/rooms/$encoded/leave")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
        )
    }

    suspend fun createRoom(
        session: MatrixSession,
        name: String?,
        topic: String?,
        isDirect: Boolean,
        inviteUserIds: List<String>,
        enableEncryption: Boolean = isDirect
    ): String = withContext(Dispatchers.IO) {
        val payload = mutableMapOf<String, Any>(
            "preset" to if (isDirect) "trusted_private_chat" else "private_chat",
            "is_direct" to isDirect
        )
        if (!name.isNullOrBlank()) payload["name"] = name.trim()
        if (!topic.isNullOrBlank()) payload["topic"] = topic.trim()
        if (inviteUserIds.isNotEmpty()) payload["invite"] = inviteUserIds
        if (enableEncryption) {
            payload["initial_state"] = listOf(
                mapOf(
                    "type" to "m.room.encryption",
                    "state_key" to "",
                    "content" to mapOf("algorithm" to "m.megolm.v1.aes-sha2")
                )
            )
        }

        val obj = executeJson(
            client = httpClient,
            request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/createRoom")
                .post(gson.toJson(payload).toRequestBody(jsonMediaType))
                .build()
        )
        obj.get("room_id")?.asString ?: throw MatrixApiException(500, "M_UNKNOWN", "Missing room_id")
    }

    suspend fun fetchMessagesBackwards(
        session: MatrixSession,
        roomId: String,
        fromToken: String,
        limit: Int = 30
    ): Pair<String?, List<JsonObject>> = withContext(Dispatchers.IO) {
        val encodedRoom = encodeSegment(roomId)
        val url = "${session.homeserverUrl}/_matrix/client/v3/rooms/$encodedRoom/messages".toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("from", fromToken)
            .addQueryParameter("dir", "b")
            .addQueryParameter("limit", limit.toString())
            .build()
            .toString()

        val obj = executeJson(
            client = httpClient,
            request = authedRequest(session, url).get().build()
        )
        val endToken = obj.get("end")?.takeIf { !it.isJsonNull }?.asString
        val chunk = obj.getAsJsonArray("chunk")
            ?.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
            ?: emptyList()
        endToken to chunk
    }

    suspend fun logout(session: MatrixSession) = withContext(Dispatchers.IO) {
        runCatching {
            executeJson(
                client = httpClient,
                request = authedRequest(session, "${session.homeserverUrl}/_matrix/client/v3/logout")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
            )
        }
    }

    private fun authedRequest(session: MatrixSession, url: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Accept", "application/json")
    }

    private fun executeRawJson(client: OkHttpClient, request: Request): String {
        client.newCall(request).execute().use { response ->
            val bodyStr = response.body.string()
            if (!response.isSuccessful) {
                Log.w("SecuexMatrix", "HTTP ${response.code} ${request.method} ${request.url.encodedPath}")
                val errObj = runCatching { JsonParser.parseString(bodyStr).asJsonObject }.getOrNull()
                val errCode = errObj?.get("errcode")?.asString
                val errMsg = errObj?.get("error")?.asString ?: "HTTP ${response.code}"
                throw MatrixApiException(response.code, errCode, errMsg)
            }
            return if (bodyStr.isBlank()) "{}" else bodyStr
        }
    }

    private fun executeJson(client: OkHttpClient, request: Request): JsonObject {
        val bodyStr = executeRawJson(client, request)
        val parsed = JsonParser.parseString(bodyStr)
        return if (parsed.isJsonObject) parsed.asJsonObject else JsonObject()
    }

    private fun normalizeServerUrl(input: String): String {
        val trimmed = input.trim().trimEnd('/')
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = withScheme.toHttpUrlOrNull() ?: return withScheme
        if (parsed.scheme == "http" && !isLoopbackHost(parsed.host)) {
            throw IllegalArgumentException("Insecure HTTP homeserver URLs are not allowed. Use HTTPS.")
        }
        val defaultPort = if (parsed.scheme == "https") 443 else 80
        val portSuffix = if (parsed.port != defaultPort) ":${parsed.port}" else ""
        return "${parsed.scheme}://${parsed.host}$portSuffix"
    }

    private fun isLoopbackHost(host: String): Boolean {
        val normalized = host.lowercase()
        return normalized == "localhost" || normalized == "127.0.0.1" || normalized == "::1" || normalized == "[::1]"
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
