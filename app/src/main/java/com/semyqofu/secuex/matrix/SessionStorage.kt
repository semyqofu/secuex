package com.semyqofu.secuex.matrix

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.semyqofu.secuex.matrix.e2ee.MatrixBase64
import com.semyqofu.secuex.ui.haptics.HapticStrength
import com.semyqofu.secuex.ui.theme.AccentPreset
import com.semyqofu.secuex.ui.theme.ThemeMode
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom

val DEFAULT_QUICK_REACTIONS = listOf("👍", "❤️", "🔥", "😂", "🎉", "👀")
const val DEFAULT_DOUBLE_TAP_REACTION = "❤️"
const val MIN_SCROLL_HAPTIC_STEP_DP = 48
const val MAX_SCROLL_HAPTIC_STEP_DP = 240
const val DEFAULT_SCROLL_HAPTIC_STEP_DP = 112

data class CustomChatFolder(
    val id: String,
    val name: String,
    val iconKey: String = "folder",
    val roomIds: List<String> = emptyList()
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.MATRIX_MINT,
    val languageTag: String = "",
    val quickReactions: List<String> = DEFAULT_QUICK_REACTIONS,
    val doubleTapReaction: String = DEFAULT_DOUBLE_TAP_REACTION,
    val hiddenFilters: Set<String> = emptySet(),
    val customFolders: List<CustomChatFolder> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val keepOnlineInBackground: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val scrollHapticsEnabled: Boolean = true,
    val scrollHapticStepDp: Int = DEFAULT_SCROLL_HAPTIC_STEP_DP,
    val hapticStrength: HapticStrength = HapticStrength.BALANCED,
    val asrPreferredLanguage: String = "",
    val asrAutoDetect: Boolean = true,
    val asrParagraphFormatting: Boolean = true,
    val asrBeamSize: Int = 4
)

class SessionStorage(context: Context) {
    private val appContext = context.applicationContext
    private val gson = Gson()

    private val prefs: SharedPreferences by lazy {
        createEncryptedPrefsOrReset()
    }

    private fun createEncryptedPrefsOrReset(): SharedPreferences {
        // Never fall back to plaintext SharedPreferences.
        return try {
            openEncryptedPrefs()
        } catch (firstError: Exception) {
            // If Android Keystore key was lost (e.g. after device/data restore), clear the
            // unreadable encrypted prefs file and recreate a fresh encrypted store once.
            runCatching { appContext.deleteSharedPreferences(SECURE_PREFS_NAME) }
            runCatching {
                val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                if (ks.containsAlias(MasterKey.DEFAULT_MASTER_KEY_ALIAS)) {
                    ks.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                }
            }
            try {
                openEncryptedPrefs()
            } catch (secondError: Exception) {
                throw IllegalStateException(
                    "Unable to initialize encrypted storage (refusing plaintext fallback)",
                    secondError
                ).apply { addSuppressed(firstError) }
            }
        }
    }

    private fun openEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val cacheFile: File
        get() = File(appContext.filesDir, "matrix_store_cache.json")

    fun saveSession(session: MatrixSession?) {
        prefs.edit().apply {
            if (session == null) {
                remove(KEY_SESSION)
            } else {
                putString(KEY_SESSION, gson.toJson(session))
            }
        }.apply()
    }

    fun loadSession(): MatrixSession? {
        val raw = prefs.getString(KEY_SESSION, null) ?: return null
        return runCatching { gson.fromJson(raw, MatrixSession::class.java) }.getOrNull()
    }

    fun savePreferences(appPreferences: AppPreferences) {
        prefs.edit()
            .putString(KEY_PREFS, gson.toJson(appPreferences))
            .apply()
    }

    @Suppress("UNNECESSARY_SAFE_CALL", "USELESS_ELVIS")
    fun loadPreferences(): AppPreferences {
        val raw = prefs.getString(KEY_PREFS, null) ?: return AppPreferences()
        val parsed = runCatching { gson.fromJson(raw, AppPreferences::class.java) }.getOrNull()
            ?: return AppPreferences()
        val rawObj = runCatching { JsonParser.parseString(raw).asJsonObject }.getOrNull()
        val safeNotificationsEnabled = if (rawObj != null && rawObj.has("notificationsEnabled")) {
            parsed.notificationsEnabled
        } else {
            true
        }
        val safeKeepOnline = if (rawObj != null && rawObj.has("keepOnlineInBackground")) {
            parsed.keepOnlineInBackground
        } else {
            true
        }
        val safeHapticsEnabled = if (rawObj != null && rawObj.has("hapticsEnabled")) {
            parsed.hapticsEnabled
        } else {
            true
        }
        val safeScrollHapticsEnabled = if (rawObj != null && rawObj.has("scrollHapticsEnabled")) {
            parsed.scrollHapticsEnabled
        } else {
            true
        }
        val safeScrollHapticStepDp = if (rawObj != null && rawObj.has("scrollHapticStepDp")) {
            parsed.scrollHapticStepDp.coerceIn(MIN_SCROLL_HAPTIC_STEP_DP, MAX_SCROLL_HAPTIC_STEP_DP)
        } else {
            DEFAULT_SCROLL_HAPTIC_STEP_DP
        }
        val safeAsrAutoDetect = if (rawObj != null && rawObj.has("asrAutoDetect")) {
            parsed.asrAutoDetect
        } else {
            true
        }
        val safeAsrParagraphs = if (rawObj != null && rawObj.has("asrParagraphFormatting")) {
            parsed.asrParagraphFormatting
        } else {
            true
        }
        val safeAsrBeam = if (rawObj != null && rawObj.has("asrBeamSize")) {
            parsed.asrBeamSize.coerceIn(1, 8)
        } else {
            4
        }
        val safeReactions = parsed.quickReactions
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_QUICK_REACTIONS
        val safeDoubleTapReaction = parsed.doubleTapReaction
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_DOUBLE_TAP_REACTION
        val safeHidden = parsed.hiddenFilters?.toSet().orEmpty()
        val safeFolders = parsed.customFolders
            ?.mapNotNull { folder ->
                val safeId = folder?.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val safeName = folder.name?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                CustomChatFolder(
                    id = safeId,
                    name = safeName,
                    iconKey = folder.iconKey?.takeIf { it.isNotBlank() } ?: "folder",
                    roomIds = folder.roomIds?.distinct().orEmpty()
                )
            }
            .orEmpty()
        return AppPreferences(
            themeMode = parsed.themeMode ?: ThemeMode.SYSTEM,
            dynamicColor = parsed.dynamicColor,
            accentPreset = parsed.accentPreset ?: AccentPreset.MATRIX_MINT,
            languageTag = parsed.languageTag ?: "",
            quickReactions = safeReactions,
            doubleTapReaction = safeDoubleTapReaction,
            hiddenFilters = safeHidden,
            customFolders = safeFolders,
            notificationsEnabled = safeNotificationsEnabled,
            keepOnlineInBackground = safeKeepOnline,
            hapticsEnabled = safeHapticsEnabled,
            scrollHapticsEnabled = safeScrollHapticsEnabled,
            scrollHapticStepDp = safeScrollHapticStepDp,
            hapticStrength = parsed.hapticStrength ?: HapticStrength.BALANCED,
            asrPreferredLanguage = parsed.asrPreferredLanguage ?: "",
            asrAutoDetect = safeAsrAutoDetect,
            asrParagraphFormatting = safeAsrParagraphs,
            asrBeamSize = safeAsrBeam
        )
    }

    fun saveStoreSnapshot(state: MatrixStoreState) {
        runCatching {
            cacheFile.writeText(gson.toJson(state))
        }
    }

    fun loadStoreSnapshot(): MatrixStoreState? {
        if (!cacheFile.exists()) return null
        return runCatching {
            gson.fromJson(cacheFile.readText(), MatrixStoreState::class.java)
        }.getOrNull()
    }

    fun savePendingSsoServer(url: String?) {
        prefs.edit().apply {
            if (url == null) remove(KEY_PENDING_SSO_SERVER)
            else putString(KEY_PENDING_SSO_SERVER, url)
        }.apply()
    }

    fun consumePendingSsoServer(): String? {
        val url = prefs.getString(KEY_PENDING_SSO_SERVER, null)
        if (url != null) {
            prefs.edit().remove(KEY_PENDING_SSO_SERVER).apply()
        }
        return url
    }

    fun saveLocalAvatarBytes(key: String, bytes: ByteArray): String {
        val dir = File(appContext.filesDir, "local_avatars").apply { mkdirs() }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
        val file = File(dir, "avatar_${hash}_${System.currentTimeMillis()}.jpg")
        // Remove previous files for the same key hash
        dir.listFiles()?.filter { it.name.startsWith("avatar_${hash}_") }?.forEach { it.delete() }
        file.writeBytes(bytes)
        return file.absolutePath
    }

    fun saveLocalAvatarsMap(map: Map<String, String>) = saveStringMap(KEY_LOCAL_AVATARS, map)

    fun loadLocalAvatarsMap(): Map<String, String> = loadStringMap(KEY_LOCAL_AVATARS)

    fun saveLocalRoomNamesMap(map: Map<String, String>) = saveStringMap(KEY_LOCAL_ROOM_NAMES, map)

    fun loadLocalRoomNamesMap(): Map<String, String> = loadStringMap(KEY_LOCAL_ROOM_NAMES)

    fun saveRoomDraftsMap(map: Map<String, String>) = saveStringMap(KEY_ROOM_DRAFTS, map)

    fun loadRoomDraftsMap(): Map<String, String> = loadStringMap(KEY_ROOM_DRAFTS)

    fun saveDownloadedFilesMap(map: Map<String, String>) = saveStringMap(KEY_DOWNLOADED_FILES, map)

    fun loadDownloadedFilesMap(): Map<String, String> = loadStringMap(KEY_DOWNLOADED_FILES)

    private fun saveStringMap(key: String, map: Map<String, String>) {
        prefs.edit().putString(key, gson.toJson(map)).apply()
    }

    private fun loadStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(raw, type) ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    fun getCryptoStoreDir(userId: String, deviceId: String): File {
        val root = File(appContext.filesDir, "crypto_store")
        val dir = File(root, cryptoStoreId(userId, deviceId))
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getOrCreateCryptoStorePassphrase(userId: String, deviceId: String): String {
        val key = "$KEY_CRYPTO_STORE_PASSPHRASE_PREFIX${cryptoStoreId(userId, deviceId)}"
        val existing = prefs.getString(key, null)
        if (!existing.isNullOrBlank()) return existing
        val randomBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val passphrase = MatrixBase64.encode(randomBytes)
        prefs.edit().putString(key, passphrase).apply()
        return passphrase
    }

    fun clearCryptoStore(userId: String? = null, deviceId: String? = null) {
        val root = File(appContext.filesDir, "crypto_store")
        if (!userId.isNullOrBlank() && !deviceId.isNullOrBlank()) {
            val id = cryptoStoreId(userId, deviceId)
            prefs.edit().remove("$KEY_CRYPTO_STORE_PASSPHRASE_PREFIX$id").apply()
            runCatching { File(root, id).deleteRecursively() }
        } else {
            val passKeys = prefs.all.keys.filter { it.startsWith(KEY_CRYPTO_STORE_PASSPHRASE_PREFIX) }
            prefs.edit().apply { passKeys.forEach { remove(it) } }.apply()
            runCatching { root.deleteRecursively() }
        }
    }

    private fun cryptoStoreId(userId: String, deviceId: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest("$userId|$deviceId".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(32)
    }

    /**
     * Clears the active login session, per-device crypto store, and local caches.
     */
    fun clearSession() {
        val currentSession = loadSession()
        val legacyArchiveKeys = prefs.all.keys.filter { it.startsWith(KEY_MEGOLM_ARCHIVE_PREFIX) }
        prefs.edit().apply {
            remove(KEY_SESSION)
            remove(KEY_PENDING_SSO_SERVER)
            remove(KEY_LOCAL_AVATARS)
            remove(KEY_LOCAL_ROOM_NAMES)
            remove(KEY_ROOM_DRAFTS)
            remove(KEY_DOWNLOADED_FILES)
            remove(KEY_E2EE_STORE)
            legacyArchiveKeys.forEach { remove(it) }
        }.apply()
        if (currentSession != null) {
            clearCryptoStore(currentSession.userId, currentSession.deviceId)
        } else {
            clearCryptoStore()
        }
        runCatching { cacheFile.delete() }
        runCatching { File(appContext.filesDir, "local_avatars").deleteRecursively() }
        runCatching { File(appContext.filesDir, "decrypted_media").deleteRecursively() }
    }

    fun clearAll() {
        clearSession()
        clearCryptoStore()
    }

    fun getDecryptedMediaFile(key: String): File {
        val dir = File(appContext.filesDir, "decrypted_media").apply { mkdirs() }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(20)
        return File(dir, "media_$hash.bin")
    }

    companion object {
        private const val SECURE_PREFS_NAME = "secuex_secure_prefs"
        private const val KEY_SESSION = "matrix_session"
        private const val KEY_PREFS = "app_preferences"
        private const val KEY_PENDING_SSO_SERVER = "pending_sso_server"
        private const val KEY_LOCAL_AVATARS = "local_avatars"
        private const val KEY_LOCAL_ROOM_NAMES = "local_room_names"
        private const val KEY_ROOM_DRAFTS = "room_drafts"
        private const val KEY_DOWNLOADED_FILES = "downloaded_files"
        private const val KEY_E2EE_STORE = "e2ee_crypto_store"
        private const val KEY_MEGOLM_ARCHIVE_PREFIX = "e2ee_megolm_archive_"
        private const val KEY_CRYPTO_STORE_PASSPHRASE_PREFIX = "crypto_store_passphrase_"
    }
}
