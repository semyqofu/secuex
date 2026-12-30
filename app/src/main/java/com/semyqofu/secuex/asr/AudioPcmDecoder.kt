package com.semyqofu.secuex.asr

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteOrder
import kotlin.math.floor

private const val TARGET_SAMPLE_RATE = 16_000
private const val MAX_AUDIO_DURATION_SEC = 60 * 30 // 30 min safety cap

/**
 * Decodes an audio file (.m4a AAC, .ogg Opus, .mp3, .wav, etc.) into mono 16 kHz float32 PCM [-1, 1]
 * using Android's built-in MediaExtractor + MediaCodec.
 */
object AudioPcmDecoder {
    fun decodeTo16kMonoFloat(file: File): Result<FloatArray> = runCatching {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) {
                error("No audio track found in file")
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: error("Missing audio MIME type")
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            var sampleRate = inputFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, TARGET_SAMPLE_RATE)
            var channelCount = inputFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1).coerceAtLeast(1)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            val maxInputSamples = sampleRate * MAX_AUDIO_DURATION_SEC
            var monoRaw = FloatArray(16_384)
            var monoLen = 0

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inBuf = codec.getInputBuffer(inIndex) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(
                                inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(
                                inIndex, 0, sampleSize, extractor.sampleTime.coerceAtLeast(0L), 0
                            )
                            extractor.advance()
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        sampleRate = outFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channelCount = outFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channelCount)
                            .coerceAtLeast(1)
                        pcmEncoding = outFormat.getIntegerOrDefault(
                            MediaFormat.KEY_PCM_ENCODING,
                            AudioFormat.ENCODING_PCM_16BIT
                        )
                    }

                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0 && monoLen < maxInputSamples) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunkBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN)

                            val frames = when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> (chunkBuf.remaining() / 4) / channelCount
                                else -> (chunkBuf.remaining() / 2) / channelCount
                            }
                            if (frames > 0) {
                                val allowedFrames = frames.coerceAtMost(maxInputSamples - monoLen)
                                val needed = monoLen + allowedFrames
                                if (needed > monoRaw.size) {
                                    var newCap = monoRaw.size.coerceAtLeast(16_384)
                                    while (newCap < needed) newCap *= 2
                                    monoRaw = monoRaw.copyOf(newCap)
                                }
                                if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                    val floatBuf = chunkBuf.asFloatBuffer()
                                    for (f in 0 until allowedFrames) {
                                        var sum = 0f
                                        for (c in 0 until channelCount) {
                                            sum += floatBuf.get()
                                        }
                                        monoRaw[monoLen++] = (sum / channelCount).coerceIn(-1f, 1f)
                                    }
                                } else {
                                    val shortBuf = chunkBuf.asShortBuffer()
                                    for (f in 0 until allowedFrames) {
                                        var sum = 0f
                                        for (c in 0 until channelCount) {
                                            sum += shortBuf.get() / 32768f
                                        }
                                        monoRaw[monoLen++] = (sum / channelCount).coerceIn(-1f, 1f)
                                    }
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            if (monoLen == 0) error("Decoded audio is empty")
            if (sampleRate == TARGET_SAMPLE_RATE) {
                monoRaw.copyOf(monoLen)
            } else {
                resampleLinear(monoRaw, monoLen, sampleRate, TARGET_SAMPLE_RATE)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun resampleLinear(
        input: FloatArray,
        inputLen: Int,
        srcRate: Int,
        dstRate: Int
    ): FloatArray {
        if (inputLen <= 1 || srcRate <= 0 || srcRate == dstRate) {
            return input.copyOf(inputLen)
        }
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = ((inputLen.toLong() * dstRate) / srcRate).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = floor(pos).toInt().coerceIn(0, inputLen - 1)
            val next = (idx + 1).coerceAtMost(inputLen - 1)
            val frac = (pos - idx).toFloat()
            out[i] = input[idx] * (1f - frac) + input[next] * frac
        }
        return out
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int {
        return if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(default) else default
    }
}
