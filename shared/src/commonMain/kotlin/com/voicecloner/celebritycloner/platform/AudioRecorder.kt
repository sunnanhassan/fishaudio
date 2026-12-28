package com.voicecloner.celebritycloner.platform

interface AudioRecorder {
    /**
     * Starts recording. [onInterrupted] fires on the main thread if recording ends on its own
     * (phone call, another app takes the mic, mic error). Returns false if the mic can't be opened.
     */
    fun start(onInterrupted: () -> Unit): Boolean

    /** Stops and returns the recording as base64 WAV, or null when nothing was captured. */
    fun stop(): String?

    /** Stops and throws the audio away. */
    fun cancel()
}

expect fun createAudioRecorder(): AudioRecorder
