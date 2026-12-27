package com.voicecloner.celebritycloner.platform

/** On-device text-to-speech. Fallback preview when the cloud TTS call fails (e.g. no Fish Audio key). */
interface DeviceSpeaker {
    fun speak(text: String, onDone: () -> Unit)
    fun stop()
    fun release()
}

expect fun createDeviceSpeaker(): DeviceSpeaker
