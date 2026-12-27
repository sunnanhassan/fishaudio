package com.voicecloner.celebritycloner.platform

import android.media.MediaRecorder
import android.util.Base64
import java.io.File

actual fun createAudioRecorder(): AudioRecorder = AndroidAudioRecorder()

private class AndroidAudioRecorder : AudioRecorder {
    private var recorder: MediaRecorder? = null
    private var file: File? = null

    override fun start() {
        stop()
        val f = File.createTempFile("ref", ".m4a", AppContextHolder.context.cacheDir)
        file = f
        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(f.absolutePath)
            prepare()
            start()
        }
    }

    override fun stop(): String? {
        val f = file ?: return null
        return try {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            file = null
            Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { recorder?.release() }
            recorder = null
            file = null
        }
    }
}
