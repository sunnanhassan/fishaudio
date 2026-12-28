package com.voicecloner.celebritycloner.domain

const val MAX_TTS_CHARS = 1000

/** Emotion markers Fish Audio reads inline, e.g. "(happy) Hello!". */
val emotionTags = listOf("happy", "sad", "angry", "excited", "surprised", "whispering", "laughing", "calm")

/** Result of inserting text: the new value, where the cursor lands, and whether it was cut to fit. */
data class TextEdit(val text: String, val cursor: Int, val truncated: Boolean)

/**
 * Inserts [insert] at [cursor] (clamped to the text), cutting the insert so the result stays within [max].
 * Used for both Paste and Add Emotion.
 */
fun insertAt(text: String, cursor: Int, insert: String, max: Int = MAX_TTS_CHARS): TextEdit {
    val at = cursor.coerceIn(0, text.length)
    val room = (max - text.length).coerceAtLeast(0)
    val piece = insert.take(room)
    return TextEdit(text.substring(0, at) + piece + text.substring(at), at + piece.length, truncated = piece.length < insert.length)
}

/** "(happy)" padded with a space on each side only where the neighbouring character isn't already one. */
fun emotionMarker(tag: String, text: String, cursor: Int): String {
    val at = cursor.coerceIn(0, text.length)
    val lead = at > 0 && !text[at - 1].isWhitespace()
    val trail = at >= text.length || !text[at].isWhitespace()
    return (if (lead) " " else "") + "($tag)" + (if (trail) " " else "")
}
