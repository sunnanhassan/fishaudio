package com.voicecloner.celebritycloner.platform

/** Saving and sharing generated audio. Both throw on failure; callers show the message. */
interface AudioFiles {
    /** Saves to the user's Downloads and returns a human-readable location. */
    fun save(bytes: ByteArray, fileName: String, mimeType: String): String

    /** Opens the system share sheet with the audio file attached. */
    fun share(bytes: ByteArray, fileName: String, mimeType: String)
}

expect fun createAudioFiles(): AudioFiles

/** Safe file name from a user title: letters, digits, spaces, dashes; never empty. */
fun audioFileName(title: String?, id: String, url: String): String {
    val ext = url.substringAfterLast('.', "mp3").substringBefore('?').takeIf { it == "mp3" || it == "wav" } ?: "mp3"
    val base = title.orEmpty().replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(40).ifBlank { "speech-${id.take(8)}" }
    return "$base.$ext"
}

fun audioMimeType(fileName: String) = if (fileName.endsWith(".wav")) "audio/wav" else "audio/mpeg"
