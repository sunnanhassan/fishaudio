package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import com.voicecloner.celebritycloner.ui.components.onboarding.Avatar
import com.voicecloner.celebritycloner.ui.components.onboarding.PillButton
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import org.koin.compose.koinInject

@Composable
fun VoiceDetailScreen(voiceId: Long, name: String, onUseVoice: (Long) -> Unit) {
    val repo = koinInject<VoiceRepository>()
    var voice by remember { mutableStateOf<Celebrity?>(null) }
    val player = remember { createAudioPlayer() }
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { player.stop() } }
    // The name from the list shows instantly; details fill in when loaded (failure keeps the basics).
    LaunchedEffect(voiceId, LocalReconnects.current) { (repo.voice(voiceId) as? ApiResult.Success)?.data?.let { voice = it } }

    val shownName = voice?.name ?: name
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(16.dp))
        Avatar(shownName, 120.dp, ring = true)
        Spacer(Modifier.height(16.dp))
        Text(shownName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        val sub = listOfNotNull(voice?.notes, voice?.category?.replaceFirstChar { it.uppercase() }, voice?.language?.uppercase()).distinct()
        if (sub.isNotEmpty()) Text(sub.joinToString(" · "), color = ColorTextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))

        val sample = voice?.audioPath
        if (sample != null) {
            OutlinedButton(onClick = { if (playing) { player.stop(); playing = false } else { player.play(sample); playing = true } }) {
                Icon(if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, tint = ColorPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (playing) "Stop sample" else "Play sample")
            }
        } else {
            Text("No sample available for this voice yet.", color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.weight(1f))
        PillButton("Use this voice", { onUseVoice(voiceId) }, modifier = Modifier.fillMaxWidth(), container = ColorPrimary, content = Color.White)
    }
}
