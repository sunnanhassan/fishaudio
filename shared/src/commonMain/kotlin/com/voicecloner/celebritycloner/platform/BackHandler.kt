package com.voicecloner.celebritycloner.platform

import androidx.compose.runtime.Composable

/** System back button / gesture. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
