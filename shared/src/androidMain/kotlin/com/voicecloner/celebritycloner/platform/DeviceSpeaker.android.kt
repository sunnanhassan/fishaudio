package com.voicecloner.celebritycloner.platform

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

actual fun createDeviceSpeaker(): DeviceSpeaker = AndroidDeviceSpeaker()

private class AndroidDeviceSpeaker : DeviceSpeaker {
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var pending: Pair<String, () -> Unit>? = null
    private var onDone: (() -> Unit)? = null

    private val tts: TextToSpeech = TextToSpeech(AppContextHolder.context) { status ->
        ready = status == TextToSpeech.SUCCESS
        pending?.let { (text, done) -> pending = null; if (ready) speak(text, done) else done() }
    }.apply {
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) = finish()
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) = finish()
        })
    }

    private fun finish() {
        val done = onDone
        onDone = null
        done?.let { main.post(it) }
    }

    override fun speak(text: String, onDone: () -> Unit) {
        if (!ready) { pending = text to onDone; return }
        this.onDone = onDone
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "onboarding")
    }

    override fun stop() {
        pending = null
        tts.stop()
        finish()
    }

    override fun release() {
        stop()
        tts.shutdown()
    }
}
