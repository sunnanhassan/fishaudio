package com.voicecloner.celebritycloner.platform

interface AudioRecorder {
    fun start()
    fun stop(): String? // base64-encoded audio, or null on failure
}

expect fun createAudioRecorder(): AudioRecorder
