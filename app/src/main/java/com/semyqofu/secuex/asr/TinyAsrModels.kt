package com.semyqofu.secuex.asr

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

const val TINYASR_HF_BASE_URL = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models"

data class AsrHelperModel(
    val id: String,
    val remoteFile: String,
    val localFile: String,
    val compressedBytes: Long
) {
    val downloadUrl: String get() = "$TINYASR_HF_BASE_URL/$remoteFile"
}

val TINYASR_VAD_MODEL = AsrHelperModel(
    id = "silero_vad",
    remoteFile = "silero_vad.onnx.gz",
    localFile = "silero_vad.onnx",
    compressedBytes = 1_936_861L
)

val TINYASR_LID_MODEL = AsrHelperModel(
    id = "tinylid",
    remoteFile = "tinylid.bin.gz",
    localFile = "tinylid.bin",
    compressedBytes = 3_877_996L
)

val TINYASR_PARA_MODEL = AsrHelperModel(
    id = "tinypar",
    remoteFile = "tinypar.tpar.gz",
    localFile = "tinypar.tpar",
    compressedBytes = 714_826L
)

data class AsrLanguagePack(
    val id: String,
    val remoteFile: String,
    val localFile: String,
    val languages: List<String>,
    val displayTitle: String,
    val compressedBytes: Long
) {
    val downloadUrl: String get() = "$TINYASR_HF_BASE_URL/$remoteFile"
}

/**
 * Full catalog of the 38 quantized INT4 model packs hosted at TelegramMessenger/TinyASR.
 * Exact compressed byte sizes fetched from Hugging Face API.
 */
val TINYASR_LANGUAGE_PACKS: List<AsrLanguagePack> = listOf(
    AsrLanguagePack("en-ru-uk", "en-ru-uk.tzf.gz", "en-ru-uk.tzf", listOf("en", "ru", "uk"), "English • Русский • Українська", 33_400_935L),
    AsrLanguagePack("en-es-it-pt", "en-es-it-pt.tzf.gz", "en-es-it-pt.tzf", listOf("en", "es", "it", "pt"), "English • Español • Italiano • Português", 32_201_841L),
    AsrLanguagePack("fr-de", "fr-de.tzf.gz", "fr-de.tzf", listOf("fr", "de"), "Français • Deutsch", 32_274_593L),
    AsrLanguagePack("pl-cs-sk", "pl-cs-sk.tzf.gz", "pl-cs-sk.tzf", listOf("pl", "cs", "sk"), "Polski • Čeština • Slovenčina", 31_813_763L),
    AsrLanguagePack("nl-sv-no-da-is-af", "nl-sv-no-da-is-af.tzf.gz", "nl-sv-no-da-is-af.tzf", listOf("nl", "sv", "no", "da", "is", "af"), "Nederlands • Svenska • Norsk • Dansk • Íslenska • Afrikaans", 38_278_216L),
    AsrLanguagePack("bg-sr-hr-bs-sl-mk", "bg-sr-hr-bs-sl-mk.tzf.gz", "bg-sr-hr-bs-sl-mk.tzf", listOf("bg", "sr", "hr", "bs", "sl", "mk"), "Български • Српски • Hrvatski • Bosanski • Slovenščina • Македонски", 36_792_910L),
    AsrLanguagePack("be", "be.tzf.gz", "be.tzf", listOf("be"), "Беларуская", 36_771_925L),
    AsrLanguagePack("kk-ky", "kk-ky.tzf.gz", "kk-ky.tzf", listOf("kk", "ky"), "Қазақша • Кыргызча", 37_766_858L),
    AsrLanguagePack("uz", "uz.tzf.gz", "uz.tzf", listOf("uz-Latn", "uz-Cyrl"), "Oʻzbek / Ўзбек", 34_192_838L),
    AsrLanguagePack("tt-ba", "tt-ba.tzf.gz", "tt-ba.tzf", listOf("tt", "ba"), "Татарча • Башҡортса", 37_754_681L),
    AsrLanguagePack("ka-hy", "ka-hy.tzf.gz", "ka-hy.tzf", listOf("ka", "hy"), "ქართული • Հայերեն", 36_813_389L),
    AsrLanguagePack("tr-az", "tr-az.tzf.gz", "tr-az.tzf", listOf("tr", "az"), "Türkçe • Azərbaycanca", 31_313_496L),
    AsrLanguagePack("ro-sq", "ro-sq.tzf.gz", "ro-sq.tzf", listOf("ro", "sq"), "Română • Shqip", 36_809_390L),
    AsrLanguagePack("hu-fi-et", "hu-fi-et.tzf.gz", "hu-fi-et.tzf", listOf("hu", "fi", "et"), "Magyar • Suomi • Eesti", 37_774_766L),
    AsrLanguagePack("lt-lv", "lt-lv.tzf.gz", "lt-lv.tzf", listOf("lt", "lv"), "Lietuvių • Latviešu", 36_807_639L),
    AsrLanguagePack("el", "el.tzf.gz", "el.tzf", listOf("el"), "Ελληνικά", 35_845_004L),
    AsrLanguagePack("ar", "ar.tzf.gz", "ar.tzf", listOf("ar"), "العربية", 31_288_180L),
    AsrLanguagePack("he", "he.tzf.gz", "he.tzf", listOf("he"), "עברית", 37_799_563L),
    AsrLanguagePack("fa", "fa.tzf.gz", "fa.tzf", listOf("fa"), "فارسی", 35_815_690L),
    AsrLanguagePack("en-fa", "en-fa.tzf.gz", "en-fa.tzf", listOf("en", "fa"), "English • فارسی", 30_111_631L),
    AsrLanguagePack("ku", "ku.tzf.gz", "ku.tzf", listOf("ku-Kurmanji", "ku-Sorani"), "Kurmancî • کوردی", 36_787_158L),
    AsrLanguagePack("zh", "zh.tzf.gz", "zh.tzf", listOf("zh"), "中文 (普通话)", 37_248_428L),
    AsrLanguagePack("yue", "yue.tzf.gz", "yue.tzf", listOf("yue"), "粵語 (Cantonese)", 39_728_127L),
    AsrLanguagePack("ja", "ja.tzf.gz", "ja.tzf", listOf("ja"), "日本語", 38_764_152L),
    AsrLanguagePack("ko", "ko.tzf.gz", "ko.tzf", listOf("ko"), "한국어", 37_771_646L),
    AsrLanguagePack("vi", "vi.tzf.gz", "vi.tzf", listOf("vi"), "Tiếng Việt", 36_794_068L),
    AsrLanguagePack("id-ms", "id-ms.tzf.gz", "id-ms.tzf", listOf("id", "ms"), "Bahasa Indonesia • Melayu", 31_307_736L),
    AsrLanguagePack("th-lo", "th-lo.tzf.gz", "th-lo.tzf", listOf("th", "lo"), "ไทย • ລາວ", 36_804_870L),
    AsrLanguagePack("en-km", "en-km.tzf.gz", "en-km.tzf", listOf("en", "km"), "English • ខ្មែរ", 30_127_841L),
    AsrLanguagePack("my", "my.tzf.gz", "my.tzf", listOf("my"), "မြန်မာ", 35_838_550L),
    AsrLanguagePack("hi-mr-ur", "hi-mr-ur.tzf.gz", "hi-mr-ur.tzf", listOf("hi", "mr", "ur"), "हिन्दी • मराठी • اردو", 31_845_582L),
    AsrLanguagePack("bn", "bn.tzf.gz", "bn.tzf", listOf("bn"), "বাংলা", 35_834_382L),
    AsrLanguagePack("gu-bn-pa-si-or-as", "gu-bn-pa-si-or-as.tzf.gz", "gu-bn-pa-si-or-as.tzf", listOf("gu", "bn", "pa", "si", "or", "as"), "ગુજરાતી • বাংলা • ਪੰਜਾਬੀ • සිංහල • ଓଡ଼ିଆ • অসমীয়া", 38_290_793L),
    AsrLanguagePack("ta-te-kn-ml", "ta-te-kn-ml.tzf.gz", "ta-te-kn-ml.tzf", listOf("ta", "te", "kn", "ml"), "தமிழ் • తెలుగు • ಕನ್ನಡ • മലയാളം", 38_749_394L),
    AsrLanguagePack("am", "am.tzf.gz", "am.tzf", listOf("am"), "አማርኛ", 36_730_123L),
    AsrLanguagePack("mn", "mn.tzf.gz", "mn.tzf", listOf("mn"), "Монгол", 36_715_471L),
    AsrLanguagePack("tg", "tg.tzf.gz", "tg.tzf", listOf("tg"), "Тоҷикӣ", 36_742_394L),
    AsrLanguagePack("tk", "tk.tzf.gz", "tk.tzf", listOf("tk"), "Türkmençe", 36_778_359L)
)

data class ModelDownloadProgress(
    val id: String,
    val progress: Float, // 0f..1f or -1f indeterminate
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L
)

data class AsrModelStorageState(
    val downloadedPackIds: Set<String> = emptySet(),
    val hasVadModel: Boolean = false,
    val hasLidModel: Boolean = false,
    val hasParaModel: Boolean = false,
    val totalDiskBytes: Long = 0L,
    val activeDownloads: Map<String, ModelDownloadProgress> = emptyMap(),
    val lastError: String? = null
)

class TinyAsrModelManager(context: Context) {
    private val appContext = context.applicationContext
    private val modelsDir = File(appContext.filesDir, "tinyasr").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = mutableMapOf<String, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow(scanDiskState())
    val state: StateFlow<AsrModelStorageState> = _state.asStateFlow()

    var onModelsChanged: ((String?) -> Unit)? = null

    fun packFile(pack: AsrLanguagePack): File = File(modelsDir, pack.localFile)
    fun helperFile(helper: AsrHelperModel): File = File(modelsDir, helper.localFile)

    fun findPackById(id: String): AsrLanguagePack? = TINYASR_LANGUAGE_PACKS.firstOrNull { it.id == id }

    fun findDownloadedPackForLanguage(langCode: String): AsrLanguagePack? {
        val target = langCode.trim().lowercase(Locale.ROOT)
        if (target.isEmpty()) return null
        val downloaded = _state.value.downloadedPackIds
        val packs = TINYASR_LANGUAGE_PACKS.filter { it.id in downloaded }
        // Exact match first
        packs.firstOrNull { pack ->
            pack.languages.any { it.lowercase(Locale.ROOT) == target }
        }?.let { return it }
        // Base subtag fallback (e.g. "uz" -> "uz-Latn")
        val base = target.substringBefore('-')
        return packs.firstOrNull { pack ->
            pack.languages.any { it.lowercase(Locale.ROOT).substringBefore('-') == base }
        }
    }

    fun allDownloadedLanguages(): List<String> {
        val downloaded = _state.value.downloadedPackIds
        return TINYASR_LANGUAGE_PACKS
            .filter { it.id in downloaded }
            .flatMap { it.languages }
            .distinct()
    }

    fun recommendedPacks(preferredLocale: Locale): List<AsrLanguagePack> {
        val lang = preferredLocale.language.lowercase(Locale.ROOT)
        val matched = TINYASR_LANGUAGE_PACKS.filter { pack ->
            pack.languages.any { it.lowercase(Locale.ROOT).substringBefore('-') == lang }
        }
        val enRuUk = findPackById("en-ru-uk")
        return buildList {
            addAll(matched)
            if (enRuUk != null && enRuUk !in this) add(enRuUk)
        }.take(3)
    }

    fun clearError() {
        _state.update { it.copy(lastError = null) }
    }

    fun downloadPack(pack: AsrLanguagePack) {
        synchronized(activeJobs) {
            if (activeJobs.containsKey(pack.id)) return
            val job = scope.launch {
                try {
                    // Always ensure Silero VAD is present (tinyasr_load_file requires it)
                    if (!helperFile(TINYASR_VAD_MODEL).existsValid()) {
                        downloadAndGunzip(
                            id = pack.id,
                            url = TINYASR_VAD_MODEL.downloadUrl,
                            target = helperFile(TINYASR_VAD_MODEL),
                            expectedCompressedBytes = TINYASR_VAD_MODEL.compressedBytes,
                            progressBase = 0f,
                            progressScale = 0.08f
                        )
                    }
                    downloadAndGunzip(
                        id = pack.id,
                        url = pack.downloadUrl,
                        target = packFile(pack),
                        expectedCompressedBytes = pack.compressedBytes,
                        progressBase = 0.08f,
                        progressScale = 0.92f
                    )
                    refreshState()
                    onModelsChanged?.invoke(pack.id)
                } catch (_: CancellationException) {
                    // Cancelled by user
                } catch (e: Exception) {
                    _state.update { it.copy(lastError = e.message ?: "Download failed") }
                } finally {
                    synchronized(activeJobs) { activeJobs.remove(pack.id) }
                    _state.update { curr ->
                        curr.copy(activeDownloads = curr.activeDownloads - pack.id)
                    }
                }
            }
            activeJobs[pack.id] = job
            _state.update { curr ->
                curr.copy(
                    lastError = null,
                    activeDownloads = curr.activeDownloads + (
                        pack.id to ModelDownloadProgress(pack.id, 0f, 0L, pack.compressedBytes)
                    )
                )
            }
        }
    }

    fun downloadHelper(helper: AsrHelperModel) {
        synchronized(activeJobs) {
            if (activeJobs.containsKey(helper.id)) return
            val job = scope.launch {
                try {
                    downloadAndGunzip(
                        id = helper.id,
                        url = helper.downloadUrl,
                        target = helperFile(helper),
                        expectedCompressedBytes = helper.compressedBytes,
                        progressBase = 0f,
                        progressScale = 1f
                    )
                    refreshState()
                    onModelsChanged?.invoke(helper.id)
                } catch (_: CancellationException) {
                    // Cancelled by user
                } catch (e: Exception) {
                    _state.update { it.copy(lastError = e.message ?: "Download failed") }
                } finally {
                    synchronized(activeJobs) { activeJobs.remove(helper.id) }
                    _state.update { curr ->
                        curr.copy(activeDownloads = curr.activeDownloads - helper.id)
                    }
                }
            }
            activeJobs[helper.id] = job
            _state.update { curr ->
                curr.copy(
                    lastError = null,
                    activeDownloads = curr.activeDownloads + (
                        helper.id to ModelDownloadProgress(helper.id, 0f, 0L, helper.compressedBytes)
                    )
                )
            }
        }
    }

    fun cancelDownload(id: String) {
        val job = synchronized(activeJobs) { activeJobs.remove(id) }
        job?.cancel()
        File(modelsDir, "$id.tmp").delete()
        _state.update { curr -> curr.copy(activeDownloads = curr.activeDownloads - id) }
    }

    fun deletePack(pack: AsrLanguagePack) {
        cancelDownload(pack.id)
        packFile(pack).delete()
        val remaining = scanDiskState().downloadedPackIds
        if (remaining.isEmpty()) {
            helperFile(TINYASR_VAD_MODEL).delete()
        }
        refreshState()
        onModelsChanged?.invoke(pack.id)
    }

    fun deleteHelper(helper: AsrHelperModel) {
        cancelDownload(helper.id)
        helperFile(helper).delete()
        refreshState()
        onModelsChanged?.invoke(helper.id)
    }

    fun refreshState() {
        _state.value = scanDiskState().copy(activeDownloads = _state.value.activeDownloads, lastError = _state.value.lastError)
    }

    private fun scanDiskState(): AsrModelStorageState {
        val downloadedPacks = TINYASR_LANGUAGE_PACKS
            .filter { packFile(it).existsValid() }
            .map { it.id }
            .toSet()
        val hasVad = helperFile(TINYASR_VAD_MODEL).existsValid()
        val hasLid = helperFile(TINYASR_LID_MODEL).existsValid()
        val hasPara = helperFile(TINYASR_PARA_MODEL).existsValid()
        val totalBytes = modelsDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".tmp") }
            ?.sumOf { it.length() }
            ?: 0L
        return AsrModelStorageState(
            downloadedPackIds = downloadedPacks,
            hasVadModel = hasVad,
            hasLidModel = hasLid,
            hasParaModel = hasPara,
            totalDiskBytes = totalBytes
        )
    }

    private fun downloadAndGunzip(
        id: String,
        url: String,
        target: File,
        expectedCompressedBytes: Long,
        progressBase: Float,
        progressScale: Float
    ) {
        val tmpGz = File(modelsDir, "${target.name}.gz.tmp")
        val tmpOut = File(modelsDir, "${target.name}.tmp")
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code} downloading ${target.name}")
                }
                val body = response.body ?: error("Empty response body")
                val total = body.contentLength().takeIf { it > 0L } ?: expectedCompressedBytes

                body.byteStream().use { input ->
                    FileOutputStream(tmpGz).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var copied = 0L
                        var lastEmit = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            copied += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 120L || copied >= total) {
                                lastEmit = now
                                val frac = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                _state.update { curr ->
                                    curr.copy(
                                        activeDownloads = curr.activeDownloads + (
                                            id to ModelDownloadProgress(
                                                id = id,
                                                progress = progressBase + frac * progressScale * 0.9f,
                                                downloadedBytes = copied,
                                                totalBytes = total
                                            )
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Decompress atomically
            GZIPInputStream(tmpGz.inputStream().buffered(32 * 1024)).use { gz ->
                FileOutputStream(tmpOut).use { out ->
                    gz.copyTo(out, bufferSize = 32 * 1024)
                }
            }
            if (!tmpOut.existsValid()) {
                error("Decompressed file is empty: ${target.name}")
            }
            if (target.exists()) target.delete()
            if (!tmpOut.renameTo(target)) {
                tmpOut.copyTo(target, overwrite = true)
                tmpOut.delete()
            }
            _state.update { curr ->
                curr.copy(
                    activeDownloads = curr.activeDownloads + (
                        id to ModelDownloadProgress(
                            id = id,
                            progress = (progressBase + progressScale).coerceIn(0f, 1f),
                            downloadedBytes = expectedCompressedBytes,
                            totalBytes = expectedCompressedBytes
                        )
                    )
                )
            }
        } finally {
            runCatching { tmpGz.delete() }
            runCatching { tmpOut.delete() }
        }
    }

    private fun File.existsValid(): Boolean = exists() && isFile && length() > 0L
}

fun formatModelSizeMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb < 1.0) {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    } else if (mb < 10.0) {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    } else {
        String.format(Locale.getDefault(), "%.0f MB", mb)
    }
}

fun languageDisplayName(code: String): String {
    return when (code.lowercase(Locale.ROOT)) {
        "en" -> "English"
        "ru" -> "Русский"
        "uk" -> "Українська"
        "be" -> "Беларуская"
        "de" -> "Deutsch"
        "fr" -> "Français"
        "es" -> "Español"
        "it" -> "Italiano"
        "pt" -> "Português"
        "pl" -> "Polski"
        "cs" -> "Čeština"
        "sk" -> "Slovenčina"
        "nl" -> "Nederlands"
        "sv" -> "Svenska"
        "no" -> "Norsk"
        "da" -> "Dansk"
        "is" -> "Íslenska"
        "af" -> "Afrikaans"
        "bg" -> "Български"
        "sr" -> "Српски"
        "hr" -> "Hrvatski"
        "bs" -> "Bosanski"
        "sl" -> "Slovenščina"
        "mk" -> "Македонски"
        "kk" -> "Қазақша"
        "ky" -> "Кыргызча"
        "uz-latn" -> "Oʻzbek (Latn)"
        "uz-cyrl" -> "Ўзбек (Cyrl)"
        "tt" -> "Татарча"
        "ba" -> "Башҡортса"
        "ka" -> "ქართული"
        "hy" -> "Հայերեն"
        "tr" -> "Türkçe"
        "az" -> "Azərbaycanca"
        "ro" -> "Română"
        "sq" -> "Shqip"
        "hu" -> "Magyar"
        "fi" -> "Suomi"
        "et" -> "Eesti"
        "lt" -> "Lietuvių"
        "lv" -> "Latviešu"
        "el" -> "Ελληνικά"
        "ar" -> "العربية"
        "he" -> "עברית"
        "fa" -> "فارسی"
        "ku-kurmanji" -> "Kurmancî"
        "ku-sorani" -> "کوردی (Sorani)"
        "zh" -> "中文"
        "yue" -> "粵語"
        "ja" -> "日本語"
        "ko" -> "한국어"
        "vi" -> "Tiếng Việt"
        "id" -> "Bahasa Indonesia"
        "ms" -> "Bahasa Melayu"
        "th" -> "ไทย"
        "lo" -> "ລາວ"
        "km" -> "ខ្មែរ"
        "my" -> "မြန်မာ"
        "hi" -> "हिन्दी"
        "mr" -> "मराठी"
        "ur" -> "اردو"
        "bn" -> "বাংলা"
        "gu" -> "ગુજરાતી"
        "pa" -> "ਪੰਜਾਬੀ"
        "si" -> "සිංහල"
        "or" -> "ଓଡ଼ିଆ"
        "as" -> "অসমীয়া"
        "ta" -> "தமிழ்"
        "te" -> "తెలుగు"
        "kn" -> "ಕನ್ನಡ"
        "ml" -> "മലയാളം"
        "am" -> "አማርኛ"
        "mn" -> "Монгол"
        "tg" -> "Тоҷикӣ"
        "tk" -> "Türkmençe"
        else -> code
    }
}
