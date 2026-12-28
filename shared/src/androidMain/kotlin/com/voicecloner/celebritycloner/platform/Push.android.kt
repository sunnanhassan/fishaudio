package com.voicecloner.celebritycloner.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

const val JOBS_CHANNEL_ID = "jobs"

actual suspend fun currentPushToken(): String? {
    if (!firebaseAvailable()) return null
    return withTimeoutOrNull(10_000) {
        suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { e -> Log.w("Push", "No FCM token", e); cont.resume(null) }
        }
    }
}

/** Channel for "your audio is ready" notifications. Safe to call repeatedly. */
fun createNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(
        NotificationChannel(JOBS_CHANNEL_ID, "Finished audio", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Tells you when a voice clone or long speech job is ready."
        },
    )
}

/** Returns a function that asks for the Android 13+ notification permission once; no-op on older versions or when granted. */
@Composable
actual fun rememberNotificationPermissionRequest(): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { /* either answer is fine */ }
    return remember(launcher) {
        {
            val needed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                AppContextHolder.context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            if (needed) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
