package com.semyqofu.secuex.matrix

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MatrixApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var api: MatrixApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = MatrixApiClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun discoversHomeserverAndLogsIn() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"m.homeserver":{"base_url":"$baseUrl"}}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"versions":["v1.8","v1.11"]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"flows":[{"type":"m.login.password"},{"type":"m.login.sso"}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"session":"reg_sess","flows":[{"stages":["m.login.dummy"]}]}"""
            )
        )

        val info = api.discoverHomeserver("$baseUrl/news")
        assertEquals(baseUrl, info.baseUrl)
        assertTrue(info.supportsPassword)
        assertTrue(info.supportsSso)
        assertTrue(info.supportsOpenRegistration)
        assertEquals(listOf("v1.8", "v1.11"), info.versions)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"user_id":"@alex:matrix.org","access_token":"tok_123","device_id":"DEV1"}"""
            )
        )
        val session = api.loginWithPassword(baseUrl, "alex", "secret")
        assertEquals("@alex:matrix.org", session.userId)
        assertEquals("tok_123", session.accessToken)
        assertEquals("DEV1", session.deviceId)

        val wkReq = server.takeRequest()
        assertEquals("/.well-known/matrix/client", wkReq.path)
        server.takeRequest() // versions
        server.takeRequest() // login flows
        server.takeRequest() // register probe
        val loginReq = server.takeRequest()
        assertEquals("/_matrix/client/v3/login", loginReq.path)
    }

    @Test
    fun registersWithDummyUiaaAndLogsInWithSsoToken() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')

        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"session":"uiaa_1","flows":[{"stages":["m.login.dummy"]}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"user_id":"@newuser:dagami.best","access_token":"reg_tok","device_id":"DEV2"}"""
            )
        )

        val regSession = api.registerAccount(baseUrl, "newuser", "pw123456")
        assertEquals("@newuser:dagami.best", regSession.userId)
        assertEquals("reg_tok", regSession.accessToken)

        val probeReq = server.takeRequest()
        assertEquals("/_matrix/client/v3/register", probeReq.path)
        val authReq = server.takeRequest()
        assertTrue(authReq.body.readUtf8().contains("m.login.dummy"))

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"user_id":"@sso:dagami.best","access_token":"sso_tok","device_id":"DEV3"}"""
            )
        )
        val ssoSession = api.loginWithToken(baseUrl, "login_tok_xyz")
        assertEquals("@sso:dagami.best", ssoSession.userId)
        val ssoReq = server.takeRequest()
        assertTrue(ssoReq.body.readUtf8().contains("m.login.token"))
    }

    @Test
    fun sendsTextMessageWithBearerToken() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')
        val session = MatrixSession(
            homeserverUrl = baseUrl,
            userId = "@alex:matrix.org",
            accessToken = "secret_token",
            deviceId = "DEV1"
        )

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"event_id":"${'$'}ev_sent"}"""))
        val eventId = api.sendTextMessage(session, "!room:matrix.org", "txn1", "Hello Matrix")
        assertEquals("${'$'}ev_sent", eventId)

        val req = server.takeRequest()
        assertEquals("PUT", req.method)
        assertEquals("Bearer secret_token", req.getHeader("Authorization"))
        assertTrue(req.requestUrl!!.pathSegments.contains("!room:matrix.org"))
        assertTrue(req.path!!.endsWith("/send/m.room.message/txn1"))
    }

    @Test
    fun updatesProfileAndRoomAvatars() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')
        val session = MatrixSession(
            homeserverUrl = baseUrl,
            userId = "@alex:matrix.org",
            accessToken = "tok_avatar",
            deviceId = "DEV1"
        )

        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        api.setAvatarUrl(session, "mxc://matrix.org/avatar1")
        val profileReq = server.takeRequest()
        assertEquals("PUT", profileReq.method)
        assertTrue(profileReq.path!!.endsWith("/avatar_url"))
        assertTrue(profileReq.body.readUtf8().contains("mxc://matrix.org/avatar1"))

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"event_id":"${'$'}st1"}"""))
        api.setRoomAvatar(session, "!room1:matrix.org", "mxc://matrix.org/roomav1")
        val roomReq = server.takeRequest()
        assertEquals("PUT", roomReq.method)
        assertTrue(roomReq.path!!.endsWith("/state/m.room.avatar"))
        assertTrue(roomReq.body.readUtf8().contains("mxc://matrix.org/roomav1"))
    }

    @Test
    fun fallsBackToNormalizedHostWhenWellKnownBaseUrlIsUnreachable() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')
        val deadServer = MockWebServer()
        deadServer.start()
        val deadUrl = deadServer.url("").toString().trimEnd('/')
        deadServer.shutdown()

        // 1. resolveHomeserverBaseUrl falls back to normalized host when .well-known host is dead
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"m.homeserver":{"base_url":"$deadUrl"}}"""
            )
        )
        assertEquals(baseUrl, api.resolveHomeserverBaseUrl(baseUrl))

        // 2. discoverHomeserver also falls back cleanly to normalized host
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"m.homeserver":{"base_url":"$deadUrl"}}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"versions":["v1.11"]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"flows":[{"type":"m.login.password"},{"type":"m.login.sso"}]}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"session":"s1","flows":[{"stages":["m.login.dummy"]}]}"""
            )
        )

        val info = api.discoverHomeserver(baseUrl)
        assertEquals(baseUrl, info.baseUrl)
        assertTrue(info.supportsPassword)
        assertTrue(info.supportsSso)
    }

    @Test
    fun uploadKeysRawStripsNullTopLevelFields() = runTest {
        val baseUrl = server.url("").toString().trimEnd('/')
        val session = MatrixSession(
            homeserverUrl = baseUrl,
            userId = "@alex:matrix.org",
            accessToken = "tok_keys",
            deviceId = "DEV1"
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""{"one_time_key_counts":{"signed_curve25519":50}}""")
        )
        api.uploadKeysRaw(
            session,
            """{"device_keys":null,"one_time_keys":{"signed_curve25519:A":{"key":"k"}},"fallback_keys":null}"""
        )
        val req = server.takeRequest()
        assertEquals("/_matrix/client/v3/keys/upload", req.path)
        assertEquals(
            """{"one_time_keys":{"signed_curve25519:A":{"key":"k"}}}""",
            req.body.readUtf8()
        )
    }
}
