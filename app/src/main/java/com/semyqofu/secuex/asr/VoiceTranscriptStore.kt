package com.semyqofu.secuex.asr

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class StoredTranscript(
    val text: String,
    val languageCode: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

class VoiceTranscriptStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "voice_transcripts.json")
    private val gson = Gson()

    private val _transcripts = MutableStateFlow(load())
    val transcripts: StateFlow<Map<String, StoredTranscript>> = _transcripts.asStateFlow()

    fun put(eventId: String, text: String, languageCode: String) {
        val next = _transcripts.value + (eventId to StoredTranscript(text, languageCode))
        _transcripts.value = next
        save(next)
    }

    fun remove(eventId: String) {
        if (eventId !in _transcripts.value) return
        val next = _transcripts.value - eventId
        _transcripts.value = next
        save(next)
    }

    fun clear() {
        _transcripts.value = emptyMap()
        runCatching { file.delete() }
    }

    private fun load(): Map<String, StoredTranscript> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, StoredTranscript>>() {}.type
            gson.fromJson<Map<String, StoredTranscript>>(file.readText(), type) ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun save(map: Map<String, StoredTranscript>) {
        runCatching {
            file.writeText(gson.toJson(map))
        }
    }
}
