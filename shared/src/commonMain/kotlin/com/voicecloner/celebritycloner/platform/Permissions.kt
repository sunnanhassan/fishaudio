package com.voicecloner.celebritycloner.platform

import androidx.compose.runtime.Composable

expect fun hasAudioPermission(): Boolean

enum class MicPermission { Granted, NotAsked, Denied, PermanentlyDenied }

/** Mic permission state plus the two actions the Clone screen needs. */
interface MicPermissionController {
    val state: MicPermission
    fun request()
    fun openAppSettings()
}

/** Re-checks when the app returns to the foreground (e.g. after the user changes it in Settings). */
@Composable
expect fun rememberMicPermission(): MicPermissionController
