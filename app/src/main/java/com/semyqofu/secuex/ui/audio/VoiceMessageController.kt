package com.semyqofu.secuex.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

const val VOICE_WAVEFORM_BARS = 28

data class VoiceRecordingResult(
    val file: File,
    val bytes: ByteArray,
    val durationMs: Long,
    val waveform: List<Int>
)

data class VoicePlaybackState(
    val activeEventId: String? = null,
    val loadingEventId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f
)

class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private val rawSamples = mutableListOf<Int>()

    val isRecording: Boolean
        get() = recorder != null

    fun start(): Result<Unit> = runCatching {
        cancel()
        val dir = File(context.cacheDir, "voice_drafts").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioSamplingRate(48_000)
            setAudioEncodingBitRate(64_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        outputFile = file
        startedAtMs = SystemClock.elapsedRealtime()
        rawSamples.clear()
    }

    /** Samples live microphone amplitude (0f..1f) and records it for the waveform. */
    fun sampleAmplitude(): Float {
        val mr = recorder ?: return 0f
        val raw = runCatching { mr.maxAmplitude }.getOrDefault(0).coerceIn(0, 32_767)
        val norm = (raw / 18_000f).coerceIn(0.06f, 1f)
        synchronized(rawSamples) {
            rawSamples.add((norm * 1024f).roundToInt())
        }
        return norm
    }

    fun elapsedMs(): Long {
        if (recorder == null) return 0L
        return (SystemClock.elapsedRealtime() - startedAtMs).coerceAtLeast(0L)
    }

    fun stopAndFinalize(): VoiceRecordingResult? {
        val mr = recorder ?: return null
        val file = outputFile
        val duration = (SystemClock.elapsedRealtime() - startedAtMs).coerceAtLeast(0L)
        recorder = null
        outputFile = null

        val stoppedCleanly = runCatching {
            mr.stop()
            true
        }.getOrDefault(false)
        runCatching { mr.release() }

        if (!stoppedCleanly || file == null || !file.exists() || duration < 400L) {
            runCatching { file?.delete() }
            rawSamples.clear()
            return null
        }

        val bytes = runCatching { file.readBytes() }.getOrNull()
        if (bytes == null || bytes.isEmpty()) {
            runCatching { file.delete() }
            rawSamples.clear()
            return null
        }

        val snapshot = synchronized(rawSamples) { rawSamples.toList() }
        rawSamples.clear()
        val waveform = resampleWaveform(snapshot, VOICE_WAVEFORM_BARS)
        return VoiceRecordingResult(
            file = file,
            bytes = bytes,
            durationMs = duration,
            waveform = waveform
        )
    }

    fun cancel() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        runCatching { file?.delete() }
        rawSamples.clear()
    }
}

class VoiceAudioPlayer(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    fun setLoading(eventId: String?) {
        _state.value = _state.value.copy(loadingEventId = eventId)
    }

    fun togglePlayPause(eventId: String, file: File) {
        val curr = _state.value
        if (curr.activeEventId == eventId && mediaPlayer != null) {
            val mp = mediaPlayer!!
            if (curr.isPlaying) {
                runCatching { mp.pause() }
                progressJob?.cancel()
                _state.value = curr.copy(isPlaying = false, positionMs = mp.currentPosition.toLong())
            } else {
                applySpeed(mp, curr.speed)
                runCatching { mp.start() }
                _state.value = curr.copy(isPlaying = true)
                startProgressLoop(eventId)
            }
            return
        }

        stop()
        val mp = MediaPlayer()
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnCompletionListener {
                progressJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = 0L
                )
            }
            mp.prepare()
            val targetSpeed = _state.value.speed
            applySpeed(mp, targetSpeed)
            mp.start()
            mediaPlayer = mp
            _state.value = VoicePlaybackState(
                activeEventId = eventId,
                loadingEventId = null,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(1L),
                speed = targetSpeed
            )
            startProgressLoop(eventId)
        }.onFailure {
            runCatching { mp.release() }
            _state.value = VoicePlaybackState(speed = _state.value.speed)
        }
    }

    fun seekTo(eventId: String, fraction: Float) {
        val curr = _state.value
        if (curr.activeEventId != eventId) return
        val mp = mediaPlayer ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val targetMs = (curr.durationMs * clamped).toLong().coerceIn(0L, curr.durationMs)
        runCatching { mp.seekTo(targetMs.toInt()) }
        _state.value = curr.copy(positionMs = targetMs)
    }

    fun cycleSpeed() {
        val curr = _state.value
        val nextSpeed = when {
            curr.speed < 1.25f -> 1.5f
            curr.speed < 1.75f -> 2.0f
            else -> 1.0f
        }
        mediaPlayer?.let { mp ->
            if (curr.isPlaying) {
                applySpeed(mp, nextSpeed)
            }
        }
        _state.value = curr.copy(speed = nextSpeed)
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        _state.value = VoicePlaybackState(speed = _state.value.speed)
    }

    fun release() {
        stop()
    }

    private fun startProgressLoop(eventId: String) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                _state.value = _state.value.copy(
                    activeEventId = eventId,
                    isPlaying = true,
                    positionMs = pos
                )
                delay(50L)
            }
        }
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        runCatching {
            val params = PlaybackParams().setSpeed(speed)
            mp.playbackParams = params
        }
    }
}

fun formatVoiceDuration(durationMs: Long): String {
    val totalSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return "$min:${sec.toString().padStart(2, '0')}"
}

fun resampleWaveform(samples: List<Int>, targetBars: Int = VOICE_WAVEFORM_BARS): List<Int> {
    if (samples.isEmpty()) {
        return List(targetBars) { 180 }
    }
    if (samples.size == targetBars) {
        return samples.map { it.coerceIn(80, 1024) }
    }
    val out = MutableList(targetBars) { 120 }
    for (i in 0 until targetBars) {
        val start = (i * samples.size) / targetBars
        val end = (((i + 1) * samples.size) / targetBars).coerceAtLeast(start + 1).coerceAtMost(samples.size)
        var peak = 0
        for (j in start until end) {
            if (samples[j] > peak) peak = samples[j]
        }
        out[i] = peak.coerceIn(90, 1024)
    }
    // Smooth gently so bars look organic like Element X / Telegram
    val smoothed = out.mapIndexed { idx, value ->
        val prev = out.getOrElse(idx - 1) { value }
        val next = out.getOrElse(idx + 1) { value }
        ((prev * 0.2f + value * 0.6f + next * 0.2f)).roundToInt().coerceIn(90, 1024)
    }
    return smoothed
}

fun normalizeWaveformForDisplay(
    waveform: List<Int>?,
    seedKey: String,
    targetBars: Int = VOICE_WAVEFORM_BARS
): List<Float> {
    val source = if (!waveform.isNullOrEmpty()) {
        resampleWaveform(waveform, targetBars)
    } else {
        fallbackWaveform(seedKey, targetBars)
    }
    val maxVal = source.maxOrNull()?.coerceAtLeast(1) ?: 1024
    return source.map { (it.toFloat() / maxVal.toFloat()).coerceIn(0.14f, 1f) }
}

private fun fallbackWaveform(seedKey: String, bars: Int): List<Int> {
    val seed = abs(seedKey.hashCode())
    return List(bars) { idx ->
        val wave = abs(sin((idx + (seed % 11)) * 0.55) * 0.65 + sin((idx + seed % 7) * 1.3) * 0.35)
        (160 + (wave * 760)).roundToInt().coerceIn(120, 960)
    }
}
