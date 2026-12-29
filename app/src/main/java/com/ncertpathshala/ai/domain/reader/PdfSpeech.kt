package com.ncertpathshala.ai.domain.reader

import com.ncertpathshala.ai.domain.audio.splitForSpeech

private const val CHUNK_CHARS = 400

/** A piece of a page that one voice can read. [language] is "en" or "ta". */
data class SpeechChunk(val text: String, val language: String)

/** Turns the text extracted from a PDF page into sentences for the speech engine. */
fun speechChunks(pageText: String, limit: Int = CHUNK_CHARS): List<SpeechChunk> {
    val cleaned = pageText
        // Join words that the page layout split with a hyphen at the end of a line.
        .replace(Regex("(?<=\\p{L})-\\s*\\n\\s*(?=\\p{Ll})"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.isEmpty()) return emptyList()
    return splitForSpeech(cleaned, limit)
        .filter { piece -> piece.any { it.isLetterOrDigit() } }
        .map { SpeechChunk(it, speechLanguage(it)) }
}

/** Tamil when most of the letters and vowel signs are in the Tamil script. */
fun speechLanguage(text: String): String {
    val tamil = text.count { it in '\u0B80'..'\u0BFF' }
    val other = text.count { it.isLetter() && it !in '\u0B80'..'\u0BFF' }
    return if (tamil > other) "ta" else "en"
}
