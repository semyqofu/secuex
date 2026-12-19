package com.semyqofu.secuex.matrix.e2ee

import org.bouncycastle.crypto.agreement.X25519Agreement
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.macs.HMac
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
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

data class Curve25519KeyPair(
    val privateKey: ByteArray,
    val publicKey: ByteArray
) {
    val publicBase64: String get() = MatrixBase64.encode(publicKey)
}

data class Ed25519KeyPair(
    val privateKey: ByteArray,
    val publicKey: ByteArray
) {
    val publicBase64: String get() = MatrixBase64.encode(publicKey)

    val formattedFingerprint: String
        get() = publicBase64.chunked(4).joinToString(" ")
}

data class OlmSessionState(
    val sessionId: String,
    val remoteIdentityKey: String,
    var rootKey: ByteArray,
    var sendChainKey: ByteArray?,
    var sendChainIndex: Int,
    var sendRatchetPrivate: ByteArray?,
    var sendRatchetPublic: ByteArray?,
    var recvChainKey: ByteArray?,
    var recvChainIndex: Int,
    var recvRatchetPublic: ByteArray?,
    var skippedMessageKeys: MutableMap<String, ByteArray> = mutableMapOf(),
    var pendingPreKeyOneTimeKey: String? = null,
    var pendingPreKeyBaseKey: String? = null,
    var needsInitialRatchetSend: Boolean = false
)

data class MegolmInboundSession(
    val roomId: String,
    val sessionId: String,
    val senderKey: String,
    val signingPublicKey: ByteArray,
    val initialIndex: Int,
    val initialParts: List<ByteArray>,
    var currentIndex: Int,
    var currentParts: Array<ByteArray>
) {
    fun cloneAtInitial(): Pair<Int, Array<ByteArray>> =
        initialIndex to Array(4) { i -> initialParts[i].copyOf() }
}

data class MegolmOutboundSession(
    val roomId: String,
    val sessionId: String,
    val signingPrivateKey: ByteArray,
    val signingPublicKey: ByteArray,
    var currentIndex: Int,
    var currentParts: Array<ByteArray>,
    val sharedDeviceKeys: MutableSet<String> = mutableSetOf()
)

object OlmCrypto {
    private val random = SecureRandom()

    fun generateCurve25519KeyPair(): Curve25519KeyPair {
        val priv = X25519PrivateKeyParameters(random)
        val pub = priv.generatePublicKey()
        return Curve25519KeyPair(priv.encoded, pub.encoded)
    }

    fun generateEd25519KeyPair(): Ed25519KeyPair {
        val priv = Ed25519PrivateKeyParameters(random)
        val pub = priv.generatePublicKey()
        return Ed25519KeyPair(priv.encoded, pub.encoded)
    }

    fun signEd25519(privateKeyBytes: ByteArray, message: ByteArray): ByteArray {
        val priv = Ed25519PrivateKeyParameters(privateKeyBytes, 0)
        val signer = Ed25519Signer()
        signer.init(true, priv)
        signer.update(message, 0, message.size)
        return signer.generateSignature()
    }

    fun verifyEd25519(publicKeyBytes: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
        val pub = Ed25519PublicKeyParameters(publicKeyBytes, 0)
        val verifier = Ed25519Signer()
        verifier.init(false, pub)
        verifier.update(message, 0, message.size)
        return verifier.verifySignature(signature)
    }

    fun ecdh(privateKeyBytes: ByteArray, publicKeyBytes: ByteArray): ByteArray {
        val priv = X25519PrivateKeyParameters(privateKeyBytes, 0)
        val pub = X25519PublicKeyParameters(publicKeyBytes, 0)
        val agreement = X25519Agreement()
        agreement.init(priv)
        val secret = ByteArray(agreement.agreementSize)
        agreement.calculateAgreement(pub, secret, 0)
        return secret
    }

    fun hkdfSha256(salt: ByteArray, ikm: ByteArray, info: String, outputLen: Int): ByteArray {
        val gen = HKDFBytesGenerator(SHA256Digest())
        gen.init(HKDFParameters(ikm, salt, info.toByteArray(Charsets.UTF_8)))
        val out = ByteArray(outputLen)
        gen.generateBytes(out, 0, outputLen)
        return out
    }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val hmac = HMac(SHA256Digest())
        hmac.init(KeyParameter(key))
        hmac.update(data, 0, data.size)
        val out = ByteArray(hmac.macSize)
        hmac.doFinal(out, 0)
        return out
    }

    private fun aesCbcEncrypt(key: ByteArray, iv: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(plaintext)
    }

    private fun aesCbcDecrypt(key: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(ciphertext)
    }

    fun decryptEncryptedAttachment(
        ciphertext: ByteArray,
        base64UrlKey: String,
        base64Iv: String,
        expectedSha256Base64: String?
    ): ByteArray {
        if (!expectedSha256Base64.isNullOrBlank()) {
            val digest = MessageDigest.getInstance("SHA-256").digest(ciphertext)
            val actualB64 = MatrixBase64.encode(digest)
            val expectedBytes = MatrixBase64.decode(expectedSha256Base64)
            if (!MessageDigest.isEqual(digest, expectedBytes)) {
                throw SecurityException("Encrypted attachment SHA-256 mismatch ($actualB64)")
            }
        }
        val keyBytes = MatrixBase64.decode(base64UrlKey)
        val ivBytes = MatrixBase64.decode(base64Iv)
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        return cipher.doFinal(ciphertext)
    }

    data class EncryptedAttachment(
        val ciphertext: ByteArray,
        val fileFieldsWithoutUrl: Map<String, Any>
    )

    fun encryptEncryptedAttachment(plaintext: ByteArray): EncryptedAttachment {
        val keyBytes = ByteArray(32).also { random.nextBytes(it) }
        val ivBytes = ByteArray(16).apply {
            val prefix = ByteArray(8).also { random.nextBytes(it) }
            System.arraycopy(prefix, 0, this, 0, 8)
            // Bytes 8..15 stay 0 for Matrix AES-CTR counter compatibility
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

    // --- OLM (1:1 device messaging) ---

    fun createOutboundOlmSession(
        ourIdentity: Curve25519KeyPair,
        theirIdentityKeyBase64: String,
        theirOneTimeKeyBase64: String
    ): OlmSessionState {
        val theirIdentity = MatrixBase64.decode(theirIdentityKeyBase64)
        val theirOneTime = MatrixBase64.decode(theirOneTimeKeyBase64)
        val ourBase = generateCurve25519KeyPair()
        val ourRatchet = generateCurve25519KeyPair()

        val shared = ByteArrayOutputStream().apply {
            write(ecdh(ourIdentity.privateKey, theirOneTime))
            write(ecdh(ourBase.privateKey, theirIdentity))
            write(ecdh(ourBase.privateKey, theirOneTime))
        }.toByteArray()

        val derivedRoot = hkdfSha256(ByteArray(32), shared, "OLM_ROOT", 64)
        val rootKey = derivedRoot.copyOfRange(0, 32)
        val initialChain = derivedRoot.copyOfRange(32, 64)

        // Advance root ratchet once with our initial ratchet key vs their one-time key
        val ratchetShared = ecdh(ourRatchet.privateKey, theirOneTime)
        val nextRatchet = hkdfSha256(rootKey, ratchetShared, "OLM_RATCHET", 64)

        return OlmSessionState(
            sessionId = MatrixBase64.encode(ourBase.publicKey),
            remoteIdentityKey = theirIdentityKeyBase64,
            rootKey = nextRatchet.copyOfRange(0, 32),
            sendChainKey = nextRatchet.copyOfRange(32, 64),
            sendChainIndex = 0,
            sendRatchetPrivate = ourRatchet.privateKey,
            sendRatchetPublic = ourRatchet.publicKey,
            recvChainKey = initialChain,
            recvChainIndex = 0,
            recvRatchetPublic = theirOneTime,
            pendingPreKeyOneTimeKey = theirOneTimeKeyBase64,
            pendingPreKeyBaseKey = ourBase.publicBase64
        )
    }

    fun decryptInboundPreKeyOlmMessage(
        ourIdentity: Curve25519KeyPair,
        ourOneTimePrivateKeyLookup: (String) -> ByteArray?,
        senderIdentityKeyBase64: String,
        bodyBase64: String
    ): Pair<OlmSessionState, ByteArray> {
        val raw = MatrixBase64.decode(bodyBase64)
        val preKeyParsed = parsePreKeyMessage(raw)
        val otkPubBase64 = MatrixBase64.encode(preKeyParsed.oneTimeKey)
        val otkPriv = ourOneTimePrivateKeyLookup(otkPubBase64)
            ?: throw IllegalStateException("Unknown one-time key: $otkPubBase64")

        val theirIdentity = preKeyParsed.identityKey ?: MatrixBase64.decode(senderIdentityKeyBase64)
        val theirBase = preKeyParsed.baseKey

        val shared = ByteArrayOutputStream().apply {
            write(ecdh(otkPriv, theirIdentity))
            write(ecdh(ourIdentity.privateKey, theirBase))
            write(ecdh(otkPriv, theirBase))
        }.toByteArray()

        val derivedRoot = hkdfSha256(ByteArray(32), shared, "OLM_ROOT", 64)
        val session = OlmSessionState(
            sessionId = MatrixBase64.encode(theirBase),
            remoteIdentityKey = senderIdentityKeyBase64,
            rootKey = derivedRoot.copyOfRange(0, 32),
            sendChainKey = null,
            sendChainIndex = 0,
            sendRatchetPrivate = otkPriv,
            sendRatchetPublic = preKeyParsed.oneTimeKey,
            recvChainKey = derivedRoot.copyOfRange(32, 64),
            recvChainIndex = 0,
            recvRatchetPublic = preKeyParsed.oneTimeKey,
            needsInitialRatchetSend = true
        )

        val plaintext = decryptNormalOlmBytes(session, preKeyParsed.innerMessage)
        return session to plaintext
    }

    fun decryptOlmNormalMessage(session: OlmSessionState, bodyBase64: String): ByteArray {
        val raw = MatrixBase64.decode(bodyBase64)
        return decryptNormalOlmBytes(session, raw)
    }

    fun extractPreKeyInfo(bodyBase64: String): Pair<String, ByteArray> {
        val parsed = parsePreKeyMessage(MatrixBase64.decode(bodyBase64))
        return MatrixBase64.encode(parsed.baseKey) to parsed.innerMessage
    }

    fun decryptNormalOlmBytes(session: OlmSessionState, raw: ByteArray): ByteArray {
        if (raw.size < 10 || raw[0] != 0x03.toByte()) {
            throw IllegalArgumentException("Unsupported Olm message version")
        }
        val macOffset = raw.size - 8
        val bodyWithoutMac = raw.copyOfRange(0, macOffset)
        val receivedMac = raw.copyOfRange(macOffset, raw.size)

        val parsed = parseNormalMessage(bodyWithoutMac)
        val ratchetB64 = MatrixBase64.encode(parsed.ratchetKey)

        // Check if we already skipped this message key
        val skippedKeyId = "$ratchetB64:${parsed.chainIndex}"
        val precomputedMsgKey = session.skippedMessageKeys.remove(skippedKeyId)
        val messageKey = if (precomputedMsgKey != null) {
            precomputedMsgKey
        } else {
            val currentRecvRatchet = session.recvRatchetPublic
            if (currentRecvRatchet == null || !currentRecvRatchet.contentEquals(parsed.ratchetKey)) {
                // Ratchet forward to new remote ratchet key
                val sendPriv = session.sendRatchetPrivate
                    ?: throw IllegalStateException("Missing local ratchet key")
                val ratchetShared = ecdh(sendPriv, parsed.ratchetKey)
                val derived = hkdfSha256(session.rootKey, ratchetShared, "OLM_RATCHET", 64)
                session.rootKey = derived.copyOfRange(0, 32)
                session.recvChainKey = derived.copyOfRange(32, 64)
                session.recvChainIndex = 0
                session.recvRatchetPublic = parsed.ratchetKey
                session.needsInitialRatchetSend = true
            }

            var chainKey = session.recvChainKey
                ?: throw IllegalStateException("Missing Olm receiving chain key")
            var idx = session.recvChainIndex
            if (parsed.chainIndex < idx) {
                throw IllegalStateException("Olm message index ${parsed.chainIndex} already consumed ($idx)")
            }
            if (parsed.chainIndex - idx > 200) {
                throw IllegalStateException("Olm chain gap too large (${parsed.chainIndex - idx})")
            }
            while (idx < parsed.chainIndex) {
                val skipped = hmacSha256(chainKey, byteArrayOf(0x01))
                session.skippedMessageKeys["$ratchetB64:$idx"] = skipped
                chainKey = hmacSha256(chainKey, byteArrayOf(0x02))
                idx++
            }
            val msgKey = hmacSha256(chainKey, byteArrayOf(0x01))
            session.recvChainKey = hmacSha256(chainKey, byteArrayOf(0x02))
            session.recvChainIndex = idx + 1
            msgKey
        }

        val keys = hkdfSha256(ByteArray(32), messageKey, "OLM_KEYS", 80)
        val aesKey = keys.copyOfRange(0, 32)
        val macKey = keys.copyOfRange(32, 64)
        val iv = keys.copyOfRange(64, 80)

        val expectedMac = hmacSha256(macKey, bodyWithoutMac).copyOfRange(0, 8)
        if (!MessageDigest.isEqual(expectedMac, receivedMac)) {
            throw SecurityException("Olm HMAC verification failed")
        }
        session.pendingPreKeyOneTimeKey = null
        session.pendingPreKeyBaseKey = null
        return aesCbcDecrypt(aesKey, iv, parsed.ciphertext)
    }

    fun encryptOlmMessage(
        ourIdentity: Curve25519KeyPair,
        session: OlmSessionState,
        plaintext: ByteArray
    ): Pair<Int, String> {
        if (session.sendChainKey == null || session.needsInitialRatchetSend) {
            val remoteRatchet = session.recvRatchetPublic
                ?: throw IllegalStateException("Cannot ratchet Olm session without remote ratchet key")
            val newRatchet = generateCurve25519KeyPair()
            val ratchetShared = ecdh(newRatchet.privateKey, remoteRatchet)
            val derived = hkdfSha256(session.rootKey, ratchetShared, "OLM_RATCHET", 64)
            session.rootKey = derived.copyOfRange(0, 32)
            session.sendChainKey = derived.copyOfRange(32, 64)
            session.sendChainIndex = 0
            session.sendRatchetPrivate = newRatchet.privateKey
            session.sendRatchetPublic = newRatchet.publicKey
            session.needsInitialRatchetSend = false
        }

        val chainKey = session.sendChainKey!!
        val msgKey = hmacSha256(chainKey, byteArrayOf(0x01))
        session.sendChainKey = hmacSha256(chainKey, byteArrayOf(0x02))
        val msgIndex = session.sendChainIndex
        session.sendChainIndex = msgIndex + 1

        val keys = hkdfSha256(ByteArray(32), msgKey, "OLM_KEYS", 80)
        val aesKey = keys.copyOfRange(0, 32)
        val macKey = keys.copyOfRange(32, 64)
        val iv = keys.copyOfRange(64, 80)
        val ciphertext = aesCbcEncrypt(aesKey, iv, plaintext)

        val normalBody = ByteArrayOutputStream().apply {
            write(0x03)
            writeBytesField(0x0A, session.sendRatchetPublic!!)
            writeVarintField(0x10, msgIndex)
            writeBytesField(0x22, ciphertext)
        }.toByteArray()
        val mac = hmacSha256(macKey, normalBody).copyOfRange(0, 8)
        val normalPacket = normalBody + mac

        val preKeyOtk = session.pendingPreKeyOneTimeKey
        val preKeyBase = session.pendingPreKeyBaseKey
        return if (preKeyOtk != null && preKeyBase != null) {
            val preKeyPacket = ByteArrayOutputStream().apply {
                write(0x03)
                writeBytesField(0x0A, MatrixBase64.decode(preKeyOtk))
                writeBytesField(0x12, MatrixBase64.decode(preKeyBase))
                writeBytesField(0x1A, ourIdentity.publicKey)
                writeBytesField(0x22, normalPacket)
            }.toByteArray()
            0 to MatrixBase64.encode(preKeyPacket)
        } else {
            1 to MatrixBase64.encode(normalPacket)
        }
    }

    // --- MEGOLM (Group E2EE) ---

    fun createOutboundMegolmSession(roomId: String): MegolmOutboundSession {
        val signing = generateEd25519KeyPair()
        val parts = Array(4) { ByteArray(32).also { random.nextBytes(it) } }
        return MegolmOutboundSession(
            roomId = roomId,
            sessionId = signing.publicBase64,
            signingPrivateKey = signing.privateKey,
            signingPublicKey = signing.publicKey,
            currentIndex = 0,
            currentParts = parts
        )
    }

    fun exportMegolmSessionKey(session: MegolmOutboundSession): String {
        val body = ByteArrayOutputStream().apply {
            write(0x02)
            write(ByteBuffer.allocate(4).putInt(session.currentIndex).array())
            for (part in session.currentParts) write(part)
            write(session.signingPublicKey)
        }.toByteArray()
        val signature = signEd25519(session.signingPrivateKey, body)
        return MatrixBase64.encode(body + signature)
    }

    fun exportMegolmInboundSessionKey(session: MegolmInboundSession): String {
        val body = ByteArrayOutputStream().apply {
            write(0x01)
            write(ByteBuffer.allocate(4).putInt(session.initialIndex).array())
            for (part in session.initialParts) write(part)
            write(session.signingPublicKey)
        }.toByteArray()
        return MatrixBase64.encode(body)
    }

    fun parseMegolmInboundSession(
        roomId: String,
        sessionId: String,
        senderKey: String,
        sessionKeyBase64: String
    ): MegolmInboundSession {
        val raw = MatrixBase64.decode(sessionKeyBase64)
        // Megolm v1 session key: 0x01 (without sig, 165B) or 0x02 (with sig, 229B)
        if (raw.size < 165 || (raw[0] != 0x02.toByte() && raw[0] != 0x01.toByte())) {
            throw IllegalArgumentException("Unsupported Megolm session key format (${raw.size} bytes)")
        }
        val index = ByteBuffer.wrap(raw, 1, 4).int
        val parts = Array(4) { i ->
            val start = 5 + i * 32
            raw.copyOfRange(start, start + 32)
        }
        val signingPub = raw.copyOfRange(133, 165)
        if (raw[0] == 0x02.toByte() && raw.size >= 229) {
            val signedBody = raw.copyOfRange(0, 165)
            val sig = raw.copyOfRange(165, 229)
            if (!verifyEd25519(signingPub, signedBody, sig)) {
                throw SecurityException("Megolm session key signature invalid")
            }
        }
        return MegolmInboundSession(
            roomId = roomId,
            sessionId = sessionId.ifBlank { MatrixBase64.encode(signingPub) },
            senderKey = senderKey,
            signingPublicKey = signingPub,
            initialIndex = index,
            initialParts = parts.map { it.copyOf() },
            currentIndex = index,
            currentParts = parts
        )
    }

    fun encryptMegolm(session: MegolmOutboundSession, plaintext: ByteArray): String {
        val keys = deriveMegolmKeys(session.currentParts)
        val aesKey = keys.copyOfRange(0, 32)
        val macKey = keys.copyOfRange(32, 64)
        val iv = keys.copyOfRange(64, 80)

        val ciphertext = aesCbcEncrypt(aesKey, iv, plaintext)
        val body = ByteArrayOutputStream().apply {
            write(0x03)
            writeVarintField(0x08, session.currentIndex)
            writeBytesField(0x12, ciphertext)
        }.toByteArray()
        val mac = hmacSha256(macKey, body).copyOfRange(0, 8)
        val withMac = body + mac
        val sig = signEd25519(session.signingPrivateKey, withMac)

        advanceMegolmRatchet(session.currentParts, session.currentIndex + 1)
        session.currentIndex += 1

        return MatrixBase64.encode(withMac + sig)
    }

    fun decryptMegolm(session: MegolmInboundSession, ciphertextBase64: String): Pair<Int, ByteArray> {
        val raw = MatrixBase64.decode(ciphertextBase64)
        if (raw.size < 74 || raw[0] != 0x03.toByte()) {
            throw IllegalArgumentException("Invalid Megolm ciphertext")
        }
        val sigStart = raw.size - 64
        val macStart = sigStart - 8
        val bodyWithMac = raw.copyOfRange(0, sigStart)
        val bodyWithoutMac = raw.copyOfRange(0, macStart)
        val receivedMac = raw.copyOfRange(macStart, sigStart)
        val signature = raw.copyOfRange(sigStart, raw.size)

        if (!verifyEd25519(session.signingPublicKey, bodyWithMac, signature)) {
            throw SecurityException("Megolm message signature invalid")
        }

        val parsed = parseMegolmBody(bodyWithoutMac)
        if (parsed.index < session.initialIndex) {
            throw IllegalStateException("Megolm message index ${parsed.index} < initial ${session.initialIndex}")
        }

        // Ratchet from current state or initial state if requesting an earlier index >= initialIndex
        var (idx, parts) = if (parsed.index >= session.currentIndex) {
            session.currentIndex to session.currentParts
        } else {
            session.cloneAtInitial()
        }

        if (parsed.index - idx > 50_000) {
            throw IllegalStateException("Megolm index jump too large (${parsed.index - idx})")
        }
        while (idx < parsed.index) {
            advanceMegolmRatchet(parts, idx + 1)
            idx++
        }

        val keys = deriveMegolmKeys(parts)
        val aesKey = keys.copyOfRange(0, 32)
        val macKey = keys.copyOfRange(32, 64)
        val iv = keys.copyOfRange(64, 80)

        val expectedMac = hmacSha256(macKey, bodyWithoutMac).copyOfRange(0, 8)
        if (!MessageDigest.isEqual(expectedMac, receivedMac)) {
            throw SecurityException("Megolm HMAC verification failed")
        }

        // Persist forward progress if we advanced past currentIndex
        if (parsed.index >= session.currentIndex) {
            session.currentIndex = idx
            session.currentParts = parts
        }

        val plaintext = aesCbcDecrypt(aesKey, iv, parsed.ciphertext)
        return parsed.index to plaintext
    }

    private fun deriveMegolmKeys(parts: Array<ByteArray>): ByteArray {
        val ikm = ByteArray(128)
        for (i in 0..3) {
            System.arraycopy(parts[i], 0, ikm, i * 32, 32)
        }
        return hkdfSha256(ByteArray(32), ikm, "MEGOLM_KEYS", 80)
    }

    private fun advanceMegolmRatchet(parts: Array<ByteArray>, newIndex: Int) {
        val rekeyFrom = when {
            (newIndex and 0x00FFFFFF) == 0 -> 0
            (newIndex and 0x0000FFFF) == 0 -> 1
            (newIndex and 0x000000FF) == 0 -> 2
            else -> 3
        }
        val parent = parts[rekeyFrom].copyOf()
        for (k in rekeyFrom..3) {
            parts[k] = hmacSha256(parent, byteArrayOf(k.toByte()))
        }
    }

    // --- Minimal protobuf-style wire helpers ---

    private data class ParsedPreKey(
        val oneTimeKey: ByteArray,
        val baseKey: ByteArray,
        val identityKey: ByteArray?,
        val innerMessage: ByteArray
    )

    private data class ParsedNormalOlm(
        val ratchetKey: ByteArray,
        val chainIndex: Int,
        val ciphertext: ByteArray
    )

    private data class ParsedMegolm(
        val index: Int,
        val ciphertext: ByteArray
    )

    private fun parsePreKeyMessage(raw: ByteArray): ParsedPreKey {
        if (raw.isEmpty() || raw[0] != 0x03.toByte()) {
            throw IllegalArgumentException("Invalid PreKey version")
        }
        var pos = 1
        var otk: ByteArray? = null
        var base: ByteArray? = null
        var idKey: ByteArray? = null
        var inner: ByteArray? = null
        while (pos < raw.size) {
            val (tag, nextPos) = readVarint(raw, pos)
            pos = nextPos
            when (tag) {
                0x0A -> { val (b, p) = readBytes(raw, pos); otk = b; pos = p }
                0x12 -> { val (b, p) = readBytes(raw, pos); base = b; pos = p }
                0x1A -> { val (b, p) = readBytes(raw, pos); idKey = b; pos = p }
                0x22 -> { val (b, p) = readBytes(raw, pos); inner = b; pos = p }
                else -> pos = skipField(raw, pos, tag and 0x07)
            }
        }
        return ParsedPreKey(
            oneTimeKey = otk ?: throw IllegalArgumentException("Missing OTK"),
            baseKey = base ?: throw IllegalArgumentException("Missing base key"),
            identityKey = idKey,
            innerMessage = inner ?: throw IllegalArgumentException("Missing inner message")
        )
    }

    private fun parseNormalMessage(raw: ByteArray): ParsedNormalOlm {
        var pos = 1
        var ratchet: ByteArray? = null
        var index = 0
        var cipher: ByteArray? = null
        while (pos < raw.size) {
            val (tag, nextPos) = readVarint(raw, pos)
            pos = nextPos
            when (tag) {
                0x0A -> { val (b, p) = readBytes(raw, pos); ratchet = b; pos = p }
                0x10 -> { val (v, p) = readVarint(raw, pos); index = v; pos = p }
                0x22 -> { val (b, p) = readBytes(raw, pos); cipher = b; pos = p }
                else -> pos = skipField(raw, pos, tag and 0x07)
            }
        }
        return ParsedNormalOlm(
            ratchetKey = ratchet ?: throw IllegalArgumentException("Missing ratchet key"),
            chainIndex = index,
            ciphertext = cipher ?: throw IllegalArgumentException("Missing ciphertext")
        )
    }

    private fun parseMegolmBody(raw: ByteArray): ParsedMegolm {
        var pos = 1
        var index = 0
        var cipher: ByteArray? = null
        while (pos < raw.size) {
            val (tag, nextPos) = readVarint(raw, pos)
            pos = nextPos
            when (tag) {
                0x08 -> { val (v, p) = readVarint(raw, pos); index = v; pos = p }
                0x12 -> { val (b, p) = readBytes(raw, pos); cipher = b; pos = p }
                else -> pos = skipField(raw, pos, tag and 0x07)
            }
        }
        return ParsedMegolm(
            index = index,
            ciphertext = cipher ?: throw IllegalArgumentException("Missing Megolm ciphertext")
        )
    }

    private fun readVarint(buf: ByteArray, start: Int): Pair<Int, Int> {
        var result = 0
        var shift = 0
        var pos = start
        while (pos < buf.size) {
            val b = buf[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        throw IllegalArgumentException("Truncated varint")
    }

    private fun readBytes(buf: ByteArray, start: Int): Pair<ByteArray, Int> {
        val (len, pos) = readVarint(buf, start)
        return buf.copyOfRange(pos, pos + len) to (pos + len)
    }

    private fun skipField(buf: ByteArray, start: Int, wireType: Int): Int {
        return when (wireType) {
            0 -> readVarint(buf, start).second
            2 -> readBytes(buf, start).second
            else -> throw IllegalArgumentException("Unsupported wire type $wireType")
        }
    }

    private fun ByteArrayOutputStream.writeVarint(value: Int) {
        var v = value
        while ((v and 0x7F.inv()) != 0) {
            write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        write(v and 0x7F)
    }

    private fun ByteArrayOutputStream.writeVarintField(tag: Int, value: Int) {
        write(tag)
        writeVarint(value)
    }

    private fun ByteArrayOutputStream.writeBytesField(tag: Int, data: ByteArray) {
        write(tag)
        writeVarint(data.size)
        write(data)
    }
}
