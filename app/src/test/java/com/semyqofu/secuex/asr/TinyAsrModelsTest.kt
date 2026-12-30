package com.semyqofu.secuex.asr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrModelsTest {

    @Test
    fun catalogHasAll38PacksWithUniqueIdsAndValidUrls() {
        assertEquals(38, TINYASR_LANGUAGE_PACKS.size)
        val ids = TINYASR_LANGUAGE_PACKS.map { it.id }.toSet()
        assertEquals(38, ids.size)
        assertTrue(TINYASR_LANGUAGE_PACKS.all { it.compressedBytes > 10_000_000L })
        assertTrue(TINYASR_LANGUAGE_PACKS.all { it.downloadUrl.endsWith(".tzf.gz") })
        assertNotNull(TINYASR_LANGUAGE_PACKS.firstOrNull { it.id == "en-ru-uk" })
    }

    @Test
    fun parseWordChunksJoinsWordsAndParagraphsCleanly() {
        val chunks = arrayOf(
            """[{"text":"Привет,","start":0.1,"end":0.4},{"text":"мир!","start":0.5,"end":0.8}]""",
            """[{"text":"\n\n","join":true},{"text":"Как","start":1.2,"end":1.4},{"text":"дела?","start":1.5,"end":1.8}]"""
        )
        assertEquals("Привет, мир!\n\nКак дела?", TinyAsrEngine.parseWordChunksToText(chunks))
    }

    @Test
    fun parseWordChunksHandlesJoinFlagAndEmptyInput() {
        assertEquals("", TinyAsrEngine.parseWordChunksToText(emptyArray()))
        val chunks = arrayOf(
            """[{"text":"Hello","join":false},{"text":",","join":true},{"text":"world","join":false}]"""
        )
        assertEquals("Hello, world", TinyAsrEngine.parseWordChunksToText(chunks))
    }
}
