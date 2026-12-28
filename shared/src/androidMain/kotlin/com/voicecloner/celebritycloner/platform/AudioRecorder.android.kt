package com.voicecloner.celebritycloner.platform

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

actual fun createAudioRecorder(): AudioRecorder = AndroidWavRecorder()

private const val SAMPLE_RATE = 16_000

/** Records 16 kHz mono 16-bit PCM and wraps it in a WAV header (a reference format Fish Audio accepts). */
private class AndroidWavRecorder : AudioRecorder {
    private val main = Handler(Looper.getMainLooper())
    private val audioManager = AppContextHolder.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var record: AudioRecord? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    private val pcm = ByteArrayOutputStream()
    private var onInterrupted: (() -> Unit)? = null
    private var focusRequest: AudioFocusRequest? = null

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) interrupt()
    }

    @SuppressLint("MissingPermission") // callers check RECORD_AUDIO first; a SecurityException is caught below
    override fun start(onInterrupted: () -> Unit): Boolean {
        cancel()
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) return false
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
        } catch (e: Exception) {
            return false
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return false }
        try { rec.startRecording() } catch (e: Exception) { rec.release(); return false }
        if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) { rec.release(); return false } // mic busy

        this.onInterrupted = onInterrupted
        requestFocus()
        pcm.reset()
        record = rec
        running = true
        thread = Thread {
            val buf = ByteArray(minBuf)
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n > 0) synchronized(pcm) { pcm.write(buf, 0, n) }
                else if (n < 0) { main.post { interrupt() }; break }
            }
        }.apply { start() }
        return true
    }

    private fun interrupt() {
        if (!running) return
        val cb = onInterrupted
        onInterrupted = null
        cb?.let { main.post(it) } // the owner decides whether to keep (stop) or drop (cancel)
    }

    override fun stop(): String? {
        if (!halt()) return null
        val bytes = synchronized(pcm) { pcm.toByteArray() }
        if (bytes.isEmpty()) return null
        return Base64.encodeToString(wav(bytes), Base64.NO_WRAP)
    }

    override fun cancel() {
        halt()
        synchronized(pcm) { pcm.reset() }
    }

    /** Returns true if a recording was in progress. */
    private fun halt(): Boolean {
        val rec = record ?: return false
        running = false
        thread?.join(500)
        thread = null
        runCatching { rec.stop() }
        rec.release()
        record = null
        onInterrupted = null
        abandonFocus()
        return true
    }

    private fun requestFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    private fun wav(pcmData: ByteArray): ByteArray {
        val byteRate = SAMPLE_RATE * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + pcmData.size); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
            putInt(SAMPLE_RATE); putInt(byteRate); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(pcmData.size)
        }.array()
        return header + pcmData
    }
}
