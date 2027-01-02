package com.semyqofu.secuex.matrix.e2ee

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object MatrixBase64 {
    fun encode(bytes: ByteArray): String =
        Base64.getEncoder().withoutPadding().encodeToString(bytes)

    fun encodeUrl(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    fun decode(value: String): ByteArray {
        val clean = value.trim()
        return if (clean.contains('-') || clean.contains('_')) {
            Base64.getUrlDecoder().decode(clean)
        } else {
            Base64.getDecoder().decode(clean)
        }
    }
}

data class EncryptedAttachment(
    val ciphertext: ByteArray,
    val fileFieldsWithoutUrl: Map<String, Any>
)

/**
 * Matrix encrypted attachment helper (v2, AES-256-CTR + mandatory SHA-256).
 * Uses only standard JDK JCA APIs (no BouncyCastle dependency).
 */
object AttachmentCrypto {
    private val random = SecureRandom()

    fun encrypt(plaintext: ByteArray): EncryptedAttachment {
        val keyBytes = ByteArray(32).also { random.nextBytes(it) }
        val ivBytes = ByteArray(16).apply {
            val prefix = ByteArray(8).also { random.nextBytes(it) }
            System.arraycopy(prefix, 0, this, 0, 8)
            // Bytes 8..15 stay 0 per Matrix AES-CTR counter spec.
        }
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        val ciphertext = cipher.doFinal(plaintext)
        val sha256B64 = MatrixBase64.encode(MessageDigest.getInstance("SHA-256").digest(ciphertext))
        val fileFields = mapOf(
            "v" to "v2",
            "key" to mapOf(
                "kty" to "oct",
                "key_ops" to listOf("encrypt", "decrypt"),
                "alg" to "A256CTR",
                "k" to MatrixBase64.encodeUrl(keyBytes),
                "ext" to true
            ),
            "iv" to MatrixBase64.encode(ivBytes),
            "hashes" to mapOf("sha256" to sha256B64)
        )
        return EncryptedAttachment(ciphertext = ciphertext, fileFieldsWithoutUrl = fileFields)
    }

    fun decrypt(
        ciphertext: ByteArray,
        base64UrlKey: String,
        base64Iv: String,
        expectedSha256Base64: String?,
        version: String? = "v2",
        algorithm: String? = "A256CTR",
        keyType: String? = "oct"
    ): ByteArray {
        if (version != "v2") {
            throw SecurityException("Unsupported encrypted attachment version: $version")
        }
        if (algorithm != "A256CTR") {
            throw SecurityException("Unsupported encrypted attachment algorithm: $algorithm")
        }
        if (keyType != "oct") {
            throw SecurityException("Unsupported encrypted attachment key type: $keyType")
        }
        if (expectedSha256Base64.isNullOrBlank()) {
            throw SecurityException("Missing SHA-256 hash for encrypted attachment")
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(ciphertext)
        val expectedBytes = runCatching { MatrixBase64.decode(expectedSha256Base64) }
            .getOrElse { throw SecurityException("Malformed SHA-256 hash for encrypted attachment", it) }
        if (expectedBytes.size != 32 || !MessageDigest.isEqual(digest, expectedBytes)) {
            throw SecurityException("Encrypted attachment SHA-256 mismatch")
        }

        val keyBytes = runCatching { MatrixBase64.decode(base64UrlKey) }
            .getOrElse { throw SecurityException("Malformed attachment key", it) }
        if (keyBytes.size != 32) {
            throw SecurityException("Invalid attachment key length: ${keyBytes.size}")
        }
        val ivBytes = runCatching { MatrixBase64.decode(base64Iv) }
            .getOrElse { throw SecurityException("Malformed attachment IV", it) }
        if (ivBytes.size != 16) {
            throw SecurityException("Invalid attachment IV length: ${ivBytes.size}")
        }

        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        return cipher.doFinal(ciphertext)
    }
}
