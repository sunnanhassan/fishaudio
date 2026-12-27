package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.ui.screens.filterJobs
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryFilterTest {
    private val jobs = listOf(
        JobModel(id = "1", type = "tts", transcript = "Hello world"),
        JobModel(id = "2", type = "clone", transcript = "My voice"),
        JobModel(id = "3", type = "tts", transcript = null),
    )

    @Test fun recentKeepsAll() = assertEquals(3, filterJobs(jobs, "Recent", "").size)
    @Test fun ttsTabFiltersByType() = assertEquals(listOf("1", "3"), filterJobs(jobs, "TTS", "").map { it.id })
    @Test fun clonedTabFiltersByType() = assertEquals(listOf("2"), filterJobs(jobs, "Cloned", "").map { it.id })
    @Test fun searchIsCaseInsensitiveAndSkipsNullTranscript() = assertEquals(listOf("1"), filterJobs(jobs, "Recent", "HELLO").map { it.id })
    @Test fun blankQueryIgnored() = assertEquals(3, filterJobs(jobs, "Recent", "  ").size)
}
