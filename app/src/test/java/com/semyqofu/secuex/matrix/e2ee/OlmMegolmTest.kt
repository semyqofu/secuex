package com.semyqofu.secuex.matrix.e2ee

import com.google.gson.JsonParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class OlmMegolmTest {

    @Test
    fun canonicalJsonOrdersKeysWithoutWhitespace() {
        val obj = JsonParser.parseString("""{"b": 2, "a": {"d": 4, "c": 3}}""").asJsonObject
        assertEquals("""{"a":{"c":3,"d":4},"b":2}""", MatrixCanonicalJson.encode(obj))
    }

    @Test
    fun olmHandshakeAndBidirectionalRatchetRoundTrip() {
        val alice = OlmCrypto.generateCurve25519KeyPair()
        val bob = OlmCrypto.generateCurve25519KeyPair()
        val bobOtk = OlmCrypto.generateCurve25519KeyPair()

        val aliceSession = OlmCrypto.createOutboundOlmSession(
            ourIdentity = alice,
            theirIdentityKeyBase64 = bob.publicBase64,
            theirOneTimeKeyBase64 = bobOtk.publicBase64
        )

        val firstPlain = """{"type":"m.room_key","content":{"room_id":"!r:ex"}}"""
        val (type0, body0) = OlmCrypto.encryptOlmMessage(
            ourIdentity = alice,
            session = aliceSession,
            plaintext = firstPlain.toByteArray()
        )
        assertEquals(0, type0)

        val (bobSession, bobDecrypted0) = OlmCrypto.decryptInboundPreKeyOlmMessage(
            ourIdentity = bob,
            ourOneTimePrivateKeyLookup = { pub -> if (pub == bobOtk.publicBase64) bobOtk.privateKey else null },
            senderIdentityKeyBase64 = alice.publicBase64,
            bodyBase64 = body0
        )
        assertEquals(firstPlain, String(bobDecrypted0))

        // Second PreKey message before Bob replies must decrypt with existing session without reusing spent OTK
        val (type0b, body0b) = OlmCrypto.encryptOlmMessage(
            ourIdentity = alice,
            session = aliceSession,
            plaintext = "second prekey".toByteArray()
        )
        assertEquals(0, type0b)
        val (baseKeyB64, inner0b) = OlmCrypto.extractPreKeyInfo(body0b)
        assertEquals(bobSession.sessionId, baseKeyB64)
        assertEquals("second prekey", String(OlmCrypto.decryptNormalOlmBytes(bobSession, inner0b)))

        // Reply back from Bob to Alice advances ratchet and clears PreKey pending state on Alice
        val (replyType, replyBody) = OlmCrypto.encryptOlmMessage(
            ourIdentity = bob,
            session = bobSession,
            plaintext = "bob reply".toByteArray()
        )
        assertEquals(1, replyType)
        val aliceGotReply = OlmCrypto.decryptOlmNormalMessage(aliceSession, replyBody)
        assertEquals("bob reply", String(aliceGotReply))

        // Alice's next message is now Normal (type == 1) and ratchets forward
        val (type1, body1) = OlmCrypto.encryptOlmMessage(
            ourIdentity = alice,
            session = aliceSession,
            plaintext = "after reply".toByteArray()
        )
        assertEquals(1, type1)
        assertEquals("after reply", String(OlmCrypto.decryptOlmNormalMessage(bobSession, body1)))
    }

    @Test
    fun megolmEncryptDecryptAndExportImportRoundTrip() {
        val outbound = OlmCrypto.createOutboundMegolmSession("!room:example.org")
        val exported = OlmCrypto.exportMegolmSessionKey(outbound)
        val inbound = OlmCrypto.parseMegolmInboundSession(
            roomId = "!room:example.org",
            sessionId = outbound.sessionId,
            senderKey = "senderCurveKey",
            sessionKeyBase64 = exported
        )

        val p1 = """{"type":"m.room.message","content":{"msgtype":"m.text","body":"hello megolm"}}"""
        val ct1 = OlmCrypto.encryptMegolm(outbound, p1.toByteArray())
        val (idx1, dec1) = OlmCrypto.decryptMegolm(inbound, ct1)
        assertEquals(0, idx1)
        assertEquals(p1, String(dec1))

        // Out-of-order decryption resets from initialParts cleanly
        val p2 = """{"type":"m.room.message","content":{"msgtype":"m.text","body":"message 2"}}"""
        val p3 = """{"type":"m.room.message","content":{"msgtype":"m.text","body":"message 3"}}"""
        val ct2 = OlmCrypto.encryptMegolm(outbound, p2.toByteArray())
        val ct3 = OlmCrypto.encryptMegolm(outbound, p3.toByteArray())

        val (idx3, dec3) = OlmCrypto.decryptMegolm(inbound, ct3)
        assertEquals(2, idx3)
        assertEquals(p3, String(dec3))

        val (idx2, dec2) = OlmCrypto.decryptMegolm(inbound, ct2)
        assertEquals(1, idx2)
        assertEquals(p2, String(dec2))

        // Key forwarding from initialIndex (0x01 un-signed export) allows another device to decrypt historical index 0
        val forwardedExport = OlmCrypto.exportMegolmInboundSessionKey(inbound)
        val forwardedInbound = OlmCrypto.parseMegolmInboundSession(
            roomId = "!room:example.org",
            sessionId = outbound.sessionId,
            senderKey = "senderCurveKey",
            sessionKeyBase64 = forwardedExport
        )
        val (fIdx1, fDec1) = OlmCrypto.decryptMegolm(forwardedInbound, ct1)
        assertEquals(0, fIdx1)
        assertEquals(p1, String(fDec1))
    }

    @Test
    fun encryptedAttachmentAesCtrRoundTrip() {
        val raw = "fake-png-binary-payload-0123456789".toByteArray()
        val keyBytes = ByteArray(32) { (it * 7).toByte() }
        val ivBytes = ByteArray(16) { if (it < 8) (it + 1).toByte() else 0 }

        val cipher = Cipher.getInstance("AES/CTR/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        }
        val ciphertext = cipher.doFinal(raw)
        assertNotEquals(raw.toList(), ciphertext.toList())

        val shaB64 = MatrixBase64.encode(MessageDigest.getInstance("SHA-256").digest(ciphertext))
        val kB64 = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(keyBytes)
        val ivB64 = MatrixBase64.encode(ivBytes)

        val decrypted = OlmCrypto.decryptEncryptedAttachment(
            ciphertext = ciphertext,
            base64UrlKey = kB64,
            base64Iv = ivB64,
            expectedSha256Base64 = shaB64
        )
        assertArrayEquals(raw, decrypted)

        // Also verify our own encryptEncryptedAttachment -> decryptEncryptedAttachment round-trip
        val fileBytes = "arbitrary-binary-document-payload".toByteArray()
        val encrypted = OlmCrypto.encryptEncryptedAttachment(fileBytes)
        @Suppress("UNCHECKED_CAST")
        val keyMap = encrypted.fileFieldsWithoutUrl["key"] as Map<String, Any>
        @Suppress("UNCHECKED_CAST")
        val hashesMap = encrypted.fileFieldsWithoutUrl["hashes"] as Map<String, Any>
        val dec2 = OlmCrypto.decryptEncryptedAttachment(
            ciphertext = encrypted.ciphertext,
            base64UrlKey = keyMap["k"] as String,
            base64Iv = encrypted.fileFieldsWithoutUrl["iv"] as String,
            expectedSha256Base64 = hashesMap["sha256"] as String
        )
        assertArrayEquals(fileBytes, dec2)
    }

    @Test
    fun mergeMegolmInboundMapsKeepsEarliestIndexAndResetsToInitial() {
        val parts0 = listOf("p0", "p1", "p2", "p3")
        val parts5 = listOf("q0", "q1", "q2", "q3")
        val key = "!r:ex|sess1"

        val archive = mutableMapOf<String, SerializedMegolmInbound>()
        val laterRatcheted = SerializedMegolmInbound(
            roomId = "!r:ex",
            sessionId = "sess1",
            senderKey = "sk",
            signingPublicB64 = "ed",
            initialIndex = 5,
            initialPartsB64 = parts5,
            currentIndex = 9,
            currentPartsB64 = listOf("r0", "r1", "r2", "r3")
        )
        // First insert resets currentIndex -> initialIndex (5)
        assertEquals(true, mergeMegolmInboundMaps(archive, mapOf(key to laterRatcheted)))
        assertEquals(5, archive[key]!!.initialIndex)
        assertEquals(5, archive[key]!!.currentIndex)
        assertEquals(parts5, archive[key]!!.currentPartsB64)

        // Incoming session with earlier initialIndex (0) replaces and resets to 0
        val earlierRatcheted = SerializedMegolmInbound(
            roomId = "!r:ex",
            sessionId = "sess1",
            senderKey = "sk",
            signingPublicB64 = "ed",
            initialIndex = 0,
            initialPartsB64 = parts0,
            currentIndex = 12,
            currentPartsB64 = listOf("x0", "x1", "x2", "x3")
        )
        assertEquals(true, mergeMegolmInboundMaps(archive, mapOf(key to earlierRatcheted)))
        assertEquals(0, archive[key]!!.initialIndex)
        assertEquals(0, archive[key]!!.currentIndex)
        assertEquals(parts0, archive[key]!!.currentPartsB64)

        // Re-merging a later session (5) does NOT overwrite the earlier (0) session
        assertEquals(false, mergeMegolmInboundMaps(archive, mapOf(key to laterRatcheted)))
        assertEquals(0, archive[key]!!.initialIndex)
        assertEquals(0, archive[key]!!.currentIndex)
    }
}
