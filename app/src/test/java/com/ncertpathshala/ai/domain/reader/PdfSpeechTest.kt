package com.ncertpathshala.ai.domain.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfSpeechTest {
    @Test
    fun joinsHyphenatedWordsAndLineBreaks() {
        val chunks = speechChunks("The civili-\nsation grew.\nCities   followed.")

        assertEquals("The civilisation grew. Cities followed.", chunks.single().text)
    }

    @Test
    fun keepsHyphenBeforeACapital() {
        assertEquals("Indo- European", speechChunks("Indo-\nEuropean").single().text)
    }

    @Test
    fun blankOrSymbolOnlyPagesHaveNothingToRead() {
        assertTrue(speechChunks("  \n ").isEmpty())
        assertTrue(speechChunks("* * *").isEmpty())
    }

    @Test
    fun longPagesAreSplitWithoutLosingWords() {
        val text = "This is a sentence about history. ".repeat(40).trim()

        val chunks = speechChunks(text, limit = 100)

        assertTrue(chunks.all { it.text.length <= 100 })
        assertEquals(text, chunks.joinToString(" ") { it.text })
    }

    @Test
    fun picksTheVoiceFromTheScript() {
        assertEquals("ta", speechLanguage("தொலைவும் இடப்பெயர்ச்சியும்"))
        assertEquals("en", speechLanguage("Distance and displacement"))
    }
}
