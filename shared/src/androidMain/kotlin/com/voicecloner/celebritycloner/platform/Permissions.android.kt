package com.voicecloner.celebritycloner.platform

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

actual fun hasAudioPermission(): Boolean =
    AppContextHolder.context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

@Composable
actual fun rememberMicPermission(): MicPermissionController {
    val activity = LocalContext.current as Activity
    var state by remember { mutableStateOf(if (hasAudioPermission()) MicPermission.Granted else MicPermission.NotAsked) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        state = when {
            granted -> MicPermission.Granted
            // No rationale after a denial means "Don't ask again" (or policy): only Settings can fix it.
            !activity.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) -> MicPermission.PermanentlyDenied
            else -> MicPermission.Denied
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasAudioPermission()) state = MicPermission.Granted
                else if (state == MicPermission.Granted) state = MicPermission.Denied // revoked in Settings
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    return remember(state) {
        object : MicPermissionController {
            override val state = state
            override fun request() = launcher.launch(Manifest.permission.RECORD_AUDIO)
            override fun openAppSettings() {
                activity.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)),
                )
            }
        }
    }
}
