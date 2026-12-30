package com.semyqofu.secuex.asr

/**
 * JNI bridge to libsecuex_asr.so (linked statically with libtinyasr.a built from dkaraush/tinyasr).
 * Gracefully reports [isAvailable] = false when the native library has not been compiled yet.
 */
object TinyAsrNative {
    interface ProgressCallback {
        /** Called on the worker thread with 0f..1f progress. Return false to cancel. */
        fun onProgress(progress: Float): Boolean
    }

    val isAvailable: Boolean = runCatching {
        System.loadLibrary("secuex_asr")
        true
    }.getOrDefault(false)

    external fun nativeVersion(): Int

    external fun nativeLoad(
        asrPath: String,
        vadPath: String,
        paraPath: String?,
        errOut: Array<String?>
    ): Long

    external fun nativeSetParaFile(
        handle: Long,
        paraPath: String?,
        errOut: Array<String?>
    ): Int

    external fun nativeFree(handle: Long)

    external fun nativeGetLanguages(handle: Long): Array<String>

    external fun nativeTranscribeFile(
        handle: Long,
        lang: String,
        pcm: FloatArray,
        beam: Int,
        contextTitle: String?,
        callback: ProgressCallback?,
        errOut: Array<String?>
    ): Array<String>?

    external fun nativeLidLoad(
        lidPath: String,
        vadPath: String?,
        errOut: Array<String?>
    ): Long

    external fun nativeLidDetect(
        handle: Long,
        pcm: FloatArray,
        candidates: String?,
        probOut: FloatArray?
    ): String?

    external fun nativeLidFree(handle: Long)
}
