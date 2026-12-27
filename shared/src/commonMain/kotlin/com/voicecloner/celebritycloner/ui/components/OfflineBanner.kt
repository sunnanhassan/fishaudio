package com.voicecloner.celebritycloner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.ui.theme.ColorError

/**
 * Increments each time the device comes back online. Screens key their data loads on it
 * (`LaunchedEffect(LocalReconnects.current)`) so they reload after a reconnect.
 */
val LocalReconnects = compositionLocalOf { 0 }

@Composable
fun OfflineBanner(visible: Boolean) {
    AnimatedVisibility(visible) {
        Text(
            "You're offline. Some features won't work until you reconnect.",
            color = Color.White,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth().background(ColorError).padding(8.dp),
        )
    }
}
