package com.semyqofu.secuex.asr

import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class TranscriptionResult(
    val text: String,
    val languageCode: String,
    val packId: String,
    val detectedAutomatically: Boolean
)

sealed interface AsrFailureReason {
    data object NativeLibraryMissing : AsrFailureReason
    data object NoPackDownloaded : AsrFailureReason
    data class LanguagePackMissing(val languageCode: String) : AsrFailureReason
    data class Message(val detail: String) : AsrFailureReason
}

class TinyAsrException(val reason: AsrFailureReason, message: String? = null) :
    Exception(message ?: reason.toString())

/**
 * Single-threaded executor wrapper around TinyAsrNative.
 * Keeps one ASR pack and one optional tinylid model resident in RAM and frees them on pack switch or release().
 */
class TinyAsrEngine(private val modelManager: TinyAsrModelManager) {
    private val workerExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "secuex-tinyasr").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY + 1
        }
    }
    private val dispatcher: CoroutineDispatcher = workerExecutor.asCoroutineDispatcher()

    private var loadedPackId: String? = null
    private var loadedParaEnabled: Boolean = false
    private var asrHandle: Long = 0L

    private var lidHandle: Long = 0L
    private var lidLoadedWithVad: Boolean = false

    val isNativeAvailable: Boolean get() = TinyAsrNative.isAvailable

    suspend fun transcribe(
        audioFile: File,
        preferredLanguage: String,
        autoDetect: Boolean,
        useParagraphs: Boolean,
        beamSize: Int,
        contextTitle: String? = null,
        onStageDecoding: () -> Unit = {},
        onProgress: (Float) -> Unit = {},
        isCancelled: AtomicBoolean = AtomicBoolean(false)
    ): Result<TranscriptionResult> = runCatching {
        if (!TinyAsrNative.isAvailable) {
            throw TinyAsrException(
                AsrFailureReason.NativeLibraryMissing,
                "libsecuex_asr.so is not built yet"
            )
        }

        val storage = modelManager.state.value
        if (storage.downloadedPackIds.isEmpty() || !storage.hasVadModel) {
            throw TinyAsrException(AsrFailureReason.NoPackDownloaded, "No language pack downloaded")
        }

        onStageDecoding()
        val pcm = withContext(dispatcher) {
            AudioPcmDecoder.decodeTo16kMonoFloat(audioFile).getOrThrow()
        }
        if (isCancelled.get()) throw CancellationException("Cancelled")

        withContext(dispatcher) {
            val allLangs = modelManager.allDownloadedLanguages()
            if (allLangs.isEmpty()) {
                throw TinyAsrException(AsrFailureReason.NoPackDownloaded, "No languages available")
            }

            // Pick target language (and corresponding pack)
            var chosenLang = preferredLanguage.trim()
            var detectedAuto = false

            if (autoDetect && storage.hasLidModel && allLangs.size > 1) {
                val lid = ensureLidLoaded(storage.hasVadModel)
                if (lid != 0L) {
                    val probOut = FloatArray(1)
                    val detected = TinyAsrNative.nativeLidDetect(
                        handle = lid,
                        pcm = pcm,
                        candidates = allLangs.joinToString(","),
                        probOut = probOut
                    )
                    if (!detected.isNullOrBlank()) {
                        chosenLang = detected
                        detectedAuto = true
                    }
                }
            }

            val pack = if (chosenLang.isNotEmpty()) {
                modelManager.findDownloadedPackForLanguage(chosenLang)
                    ?: throw TinyAsrException(
                        AsrFailureReason.LanguagePackMissing(chosenLang),
                        "Language pack for '$chosenLang' is not downloaded"
                    )
            } else {
                TINYASR_LANGUAGE_PACKS.firstOrNull { it.id in storage.downloadedPackIds }
                    ?: throw TinyAsrException(AsrFailureReason.NoPackDownloaded)
            }

            val effectiveLang = if (chosenLang.isNotEmpty()) {
                // Match exact casing from pack catalog
                pack.languages.firstOrNull { it.equals(chosenLang, ignoreCase = true) }
                    ?: pack.languages.firstOrNull {
                        it.substringBefore('-').equals(chosenLang.substringBefore('-'), ignoreCase = true)
                    }
                    ?: pack.languages.first()
            } else {
                pack.languages.first()
            }

            val handle = ensurePackLoaded(pack, useParagraphs && storage.hasParaModel)
            val errOut = arrayOfNulls<String>(1)
            val callback = object : TinyAsrNative.ProgressCallback {
                override fun onProgress(progress: Float): Boolean {
                    onProgress(progress.coerceIn(0f, 1f))
                    return !isCancelled.get()
                }
            }
            val chunks = TinyAsrNative.nativeTranscribeFile(
                handle = handle,
                lang = effectiveLang,
                pcm = pcm,
                beam = beamSize.coerceIn(1, 8),
                contextTitle = contextTitle?.takeIf { it.isNotBlank() },
                callback = callback,
                errOut = errOut
            )
            if (chunks == null) {
                val err = errOut[0] ?: "Transcription failed"
                if (err == "CANCELLED") throw CancellationException("Cancelled")
                throw TinyAsrException(AsrFailureReason.Message(err), err)
            }

            val text = parseWordChunksToText(chunks)
            TranscriptionResult(
                text = text,
                languageCode = effectiveLang,
                packId = pack.id,
                detectedAutomatically = detectedAuto
            )
        }
    }

    fun invalidateIfChanged(changedId: String?) {
        workerExecutor.execute {
            if (changedId == null || changedId == loadedPackId || changedId == TINYASR_VAD_MODEL.id || changedId == TINYASR_PARA_MODEL.id) {
                freeAsr()
            }
            if (changedId == null || changedId == TINYASR_LID_MODEL.id || changedId == TINYASR_VAD_MODEL.id) {
                freeLid()
            }
        }
    }

    fun release() {
        workerExecutor.execute {
            freeAsr()
            freeLid()
        }
    }

    private fun ensurePackLoaded(pack: AsrLanguagePack, wantPara: Boolean): Long {
        if (asrHandle != 0L && loadedPackId == pack.id) {
            if (loadedParaEnabled != wantPara) {
                val paraPath = if (wantPara) modelManager.helperFile(TINYASR_PARA_MODEL).absolutePath else null
                val errOut = arrayOfNulls<String>(1)
                val ok = TinyAsrNative.nativeSetParaFile(asrHandle, paraPath, errOut)
                if (ok == 1) loadedParaEnabled = wantPara
            }
            return asrHandle
        }

        freeAsr()
        val asrFile = modelManager.packFile(pack)
        val vadFile = modelManager.helperFile(TINYASR_VAD_MODEL)
        val paraFile = if (wantPara) modelManager.helperFile(TINYASR_PARA_MODEL).takeIf { it.exists() } else null
        val errOut = arrayOfNulls<String>(1)
        val handle = TinyAsrNative.nativeLoad(
            asrPath = asrFile.absolutePath,
            vadPath = vadFile.absolutePath,
            paraPath = paraFile?.absolutePath,
            errOut = errOut
        )
        if (handle == 0L) {
            val msg = errOut[0] ?: "Failed to load ${pack.id}"
            throw TinyAsrException(AsrFailureReason.Message(msg), msg)
        }
        asrHandle = handle
        loadedPackId = pack.id
        loadedParaEnabled = paraFile != null
        return handle
    }

    private fun ensureLidLoaded(hasVad: Boolean): Long {
        if (lidHandle != 0L && lidLoadedWithVad == hasVad) return lidHandle
        freeLid()
        val lidFile = modelManager.helperFile(TINYASR_LID_MODEL)
        if (!lidFile.exists()) return 0L
        val vadFile = if (hasVad) modelManager.helperFile(TINYASR_VAD_MODEL).takeIf { it.exists() } else null
        val errOut = arrayOfNulls<String>(1)
        val handle = TinyAsrNative.nativeLidLoad(
            lidPath = lidFile.absolutePath,
            vadPath = vadFile?.absolutePath,
            errOut = errOut
        )
        if (handle != 0L) {
            lidHandle = handle
            lidLoadedWithVad = hasVad
        }
        return handle
    }

    private fun freeAsr() {
        if (asrHandle != 0L) {
            TinyAsrNative.nativeFree(asrHandle)
            asrHandle = 0L
        }
        loadedPackId = null
        loadedParaEnabled = false
    }

    private fun freeLid() {
        if (lidHandle != 0L) {
            TinyAsrNative.nativeLidFree(lidHandle)
            lidHandle = 0L
        }
        lidLoadedWithVad = false
    }

    companion object {
        internal fun parseWordChunksToText(chunks: Array<String>): String {
            val sb = StringBuilder()
            for (chunkJson in chunks) {
                val arr = runCatching { JsonParser.parseString(chunkJson).asJsonArray }.getOrNull()
                    ?: continue
                for (el in arr) {
                    if (!el.isJsonObject) continue
                    val obj = el.asJsonObject
                    val word = obj.get("text")?.asString ?: continue
                    val join = obj.get("join")?.asBoolean == true || word == "\n" || word == "\n\n"
                    if (word == "\n" || word == "\n\n") {
                        while (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
                            sb.deleteCharAt(sb.length - 1)
                        }
                        sb.append(word)
                    } else {
                        if (!join && sb.isNotEmpty() && !sb[sb.length - 1].isWhitespace()) {
                            sb.append(' ')
                        }
                        sb.append(word)
                    }
                }
            }
            return sb.toString().trim()
        }
    }
}
