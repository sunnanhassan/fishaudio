package com.voicecloner.celebritycloner.platform

import android.Manifest
import android.content.pm.PackageManager

actual fun hasAudioPermission(): Boolean =
    AppContextHolder.context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
