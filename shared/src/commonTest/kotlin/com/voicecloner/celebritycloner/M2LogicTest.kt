package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.domain.MAX_TTS_CHARS
import com.voicecloner.celebritycloner.domain.emotionMarker
import com.voicecloner.celebritycloner.domain.formatClock
import com.voicecloner.celebritycloner.domain.insertAt
import com.voicecloner.celebritycloner.domain.relativeTime
import com.voicecloner.celebritycloner.domain.secondsUntil
import com.voicecloner.celebritycloner.platform.audioFileName
import com.voicecloner.celebritycloner.platform.audioMimeType
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class M2LogicTest {
    // ---- text editing ----
    @Test fun insertAtCursor() {
        val e = insertAt("Hello world", 5, ",")
        assertEquals("Hello, world", e.text); assertEquals(6, e.cursor); assertFalse(e.truncated)
    }

    @Test fun insertIsCutToLimit() {
        val e = insertAt("a".repeat(MAX_TTS_CHARS - 3), MAX_TTS_CHARS - 3, "12345")
        assertEquals(MAX_TTS_CHARS, e.text.length); assertTrue(e.truncated); assertTrue(e.text.endsWith("123"))
    }

    @Test fun insertWhenFullAddsNothing() {
        val full = "a".repeat(MAX_TTS_CHARS)
        val e = insertAt(full, 10, "x")
        assertEquals(full, e.text); assertTrue(e.truncated)
    }

    @Test fun cursorOutOfRangeIsClamped() {
        assertEquals("abX", insertAt("ab", 99, "X").text)
        assertEquals("Xab", insertAt("ab", -5, "X").text)
    }

    @Test fun emotionMarkerSpacing() {
        assertEquals("(happy) ", emotionMarker("happy", "", 0))
        assertEquals(" (sad) ", emotionMarker("sad", "Hi", 2))
        assertEquals("(sad) ", emotionMarker("sad", "Hi ", 3))
    }

    // ---- time ----
    private val now = Instant.parse("2026-12-28T12:00:00Z")

    @Test fun relativeTimes() {
        assertEquals("Just now", relativeTime("2026-12-28T11:59:30Z", now))
        assertEquals("1 min ago", relativeTime("2026-12-28T11:59:00Z", now))
        assertEquals("3 mins ago", relativeTime("2026-12-28T11:57:00+00:00", now))
        assertEquals("2 hours ago", relativeTime("2026-12-28T09:59:00.123456+00:00", now))
        assertEquals("1 day ago", relativeTime("2026-12-27T11:00:00Z", now))
        assertEquals("2026-10-01", relativeTime("2026-10-01T08:00:00Z", now))
    }

    @Test fun relativeTimeEdgeCases() {
        assertEquals("Just now", relativeTime("2026-12-28T12:05:00Z", now)) // clock skew: future time
        assertEquals("", relativeTime(null, now))
        assertEquals("", relativeTime("not a date", now))
    }

    @Test fun cooldownSeconds() {
        assertEquals(90, secondsUntil("2026-12-28T12:01:30Z", now))
        assertEquals(0, secondsUntil("2026-12-28T11:00:00Z", now))
        assertEquals(0, secondsUntil(null, now))
        assertEquals("2:05", formatClock(125)); assertEquals("0:00", formatClock(-3))
    }

    // ---- file names ----
    @Test fun fileNames() {
        assertEquals("My intro.mp3", audioFileName("My intro!", "abc", "http://x/u/abc.mp3"))
        assertEquals("speech-12345678.wav", audioFileName("  ", "1234567890", "http://x/u/1.wav?token=1"))
        assertEquals("evil.mp3", audioFileName("../../evil", "id", "http://x/a.exe"))
        assertEquals("audio/wav", audioMimeType("a.wav")); assertEquals("audio/mpeg", audioMimeType("a.mp3"))
    }
}
