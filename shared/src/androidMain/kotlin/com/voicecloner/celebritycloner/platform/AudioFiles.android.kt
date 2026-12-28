package com.voicecloner.celebritycloner.platform

import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

actual fun createAudioFiles(): AudioFiles = AndroidAudioFiles()

private const val FOLDER = "Fish Audio"

private class AndroidAudioFiles : AudioFiles {
    private val context get() = AppContextHolder.context

    override fun save(bytes: ByteArray, fileName: String, mimeType: String): String = friendlyErrors {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName) // MediaStore renames duplicates to "name (1).mp3"
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Couldn't create the file in Downloads.")
            try {
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IOException("Couldn't write the file.")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null) // no half-written file left behind
                throw e
            }
            "Downloads/$FOLDER"
        } else {
            // shortcut: Android 9 and older save to app storage (no permission prompt); add a
            // WRITE_EXTERNAL_STORAGE flow if public Downloads is needed on those versions.
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), FOLDER).apply { mkdirs() }
            File(dir, uniqueName(dir, fileName)).writeBytes(bytes)
            "app storage (Music/$FOLDER)"
        }
    }

    override fun share(bytes: ByteArray, fileName: String, mimeType: String) = friendlyErrors {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // keep only the latest shared file
        val file = File(dir, fileName).apply { writeBytes(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share audio").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun uniqueName(dir: File, name: String): String {
        if (!File(dir, name).exists()) return name
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.')
        return generateSequence(1) { it + 1 }.map { "$base ($it).$ext" }.first { !File(dir, it).exists() }
    }

    private inline fun <T> friendlyErrors(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        val full = e.message?.contains("ENOSPC") == true || e.message?.contains("No space", ignoreCase = true) == true
        throw IOException(if (full) "Your phone's storage is full. Free up space and try again." else (e.message ?: "Couldn't save the file."), e)
    } catch (e: android.content.ActivityNotFoundException) {
        throw IOException("No app on this phone can share audio files.", e)
    }
}
