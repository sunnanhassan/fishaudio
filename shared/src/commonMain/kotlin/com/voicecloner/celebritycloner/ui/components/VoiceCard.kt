package com.voicecloner.celebritycloner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSurface

@Composable
fun VoiceCard(voice: Celebrity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(ColorSurface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    voice.name?.take(1)?.uppercase().orEmpty(),
                    fontWeight = FontWeight.Bold,
                    color = ColorPrimary,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(voice.name ?: "Voice", style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(voice.language, voice.category).joinToString(" · ").ifBlank { "General" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
