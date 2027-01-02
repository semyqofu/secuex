package com.semyqofu.secuex.matrix.e2ee

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class AttachmentCryptoTest {

    @Test
    fun base64RoundTripHandlesStandardAndUrlSafe() {
        val bytes = byteArrayOf(0xFB.toByte(), 0xFF.toByte(), 0xFE.toByte(), 0x01, 0x02)
        assertArrayEquals(bytes, MatrixBase64.decode(MatrixBase64.encode(bytes)))
        assertArrayEquals(bytes, MatrixBase64.decode(MatrixBase64.encodeUrl(bytes)))
    }

    @Test
    fun encryptAndDecryptAttachmentRoundTrip() {
        val fileBytes = "arbitrary-binary-document-payload".toByteArray()
        val encrypted = AttachmentCrypto.encrypt(fileBytes)
        @Suppress("UNCHECKED_CAST")
        val keyMap = encrypted.fileFieldsWithoutUrl["key"] as Map<String, Any>
        @Suppress("UNCHECKED_CAST")
        val hashesMap = encrypted.fileFieldsWithoutUrl["hashes"] as Map<String, Any>

        val decrypted = AttachmentCrypto.decrypt(
            ciphertext = encrypted.ciphertext,
            base64UrlKey = keyMap["k"] as String,
            base64Iv = encrypted.fileFieldsWithoutUrl["iv"] as String,
            expectedSha256Base64 = hashesMap["sha256"] as String,
            version = encrypted.fileFieldsWithoutUrl["v"] as String,
            algorithm = keyMap["alg"] as String,
            keyType = keyMap["kty"] as String
        )
        assertArrayEquals(fileBytes, decrypted)
    }

    @Test
    fun decryptAcceptsValidExternalMatrixV2Payload() {
        val raw = "fake-png-binary-payload-0123456789".toByteArray()
        val keyBytes = ByteArray(32) { (it * 7).toByte() }
        val ivBytes = ByteArray(16) { if (it < 8) (it + 1).toByte() else 0 }

        val cipher = Cipher.getInstance("AES/CTR/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        }
        val ciphertext = cipher.doFinal(raw)
        assertNotEquals(raw.toList(), ciphertext.toList())

        val shaB64 = MatrixBase64.encode(MessageDigest.getInstance("SHA-256").digest(ciphertext))
        val kB64 = MatrixBase64.encodeUrl(keyBytes)
        val ivB64 = MatrixBase64.encode(ivBytes)

        assertArrayEquals(raw, AttachmentCrypto.decrypt(ciphertext, kB64, ivB64, shaB64))
    }

    @Test
    fun decryptRejectsMissingOrTamperedHashAndInvalidMetadata() {
        val encrypted = AttachmentCrypto.encrypt("secret attachment".toByteArray())
        @Suppress("UNCHECKED_CAST")
        val keyMap = encrypted.fileFieldsWithoutUrl["key"] as Map<String, Any>
        @Suppress("UNCHECKED_CAST")
        val hashesMap = encrypted.fileFieldsWithoutUrl["hashes"] as Map<String, Any>
        val k = keyMap["k"] as String
        val iv = encrypted.fileFieldsWithoutUrl["iv"] as String
        val sha = hashesMap["sha256"] as String

        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, iv, null)
        }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, iv, "")
        }

        val tampered = encrypted.ciphertext.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(tampered, k, iv, sha)
        }

        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, iv, sha, version = "v1")
        }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, iv, sha, algorithm = "A128CTR")
        }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, iv, sha, keyType = "RSA")
        }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, MatrixBase64.encodeUrl(ByteArray(16)), iv, sha)
        }
        assertThrows(SecurityException::class.java) {
            AttachmentCrypto.decrypt(encrypted.ciphertext, k, MatrixBase64.encode(ByteArray(12)), sha)
        }
        assertEquals("v2", encrypted.fileFieldsWithoutUrl["v"])
    }

    @Test
    fun mergeDecryptedRoomEventPreservesEnvelopeMetadata() {
        val envelope = com.google.gson.JsonParser.parseString(
            """{"event_id":"${'$'}ev1","sender":"@bob:example.org","origin_server_ts":1700000000000,"room_id":"!r:example.org","unsigned":{"transaction_id":"txn1"},"type":"m.room.encrypted","content":{"algorithm":"m.megolm.v1.aes-sha2"}}"""
        ).asJsonObject
        val clearJson = """{"type":"m.room.message","content":{"msgtype":"m.text","body":"Hello!"}}"""

        val merged = E2eeManager.mergeDecryptedRoomEvent(envelope, clearJson)
        assertEquals("${'$'}ev1", merged.get("event_id").asString)
        assertEquals("@bob:example.org", merged.get("sender").asString)
        assertEquals(1700000000000L, merged.get("origin_server_ts").asLong)
        assertEquals("!r:example.org", merged.get("room_id").asString)
        assertEquals("txn1", merged.getAsJsonObject("unsigned").get("transaction_id").asString)
        assertEquals("m.room.message", merged.get("type").asString)
        assertEquals("Hello!", merged.getAsJsonObject("content").get("body").asString)
        assertEquals(true, merged.get("e2ee_decrypted").asBoolean)
    }
}
