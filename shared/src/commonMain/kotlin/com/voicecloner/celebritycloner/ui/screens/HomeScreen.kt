package com.voicecloner.celebritycloner.ui.screens

import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Profile
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.ui.components.Badge
import com.voicecloner.celebritycloner.ui.components.CreditPill
import com.voicecloner.celebritycloner.ui.navigation.Route
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorPrimaryCyan
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.koinInject

class HomeViewModel(private val creditRepo: CreditRepository) {
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile

    // A failed balance fetch leaves the pill at "-"; tapping it opens Credits, which shows the error.
    suspend fun load() {
        (creditRepo.balance() as? ApiResult.Success)?.let { _profile.value = it.data }
    }
}

@Composable
fun HomeScreen(onNavigate: (Route) -> Unit) {
    val vm = koinInject<HomeViewModel>()
    val profile by vm.profile.collectAsState()
    LaunchedEffect(LocalReconnects.current) { vm.load() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Welcome back", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Ready to create?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            CreditPill(profile?.remainingCredits) { onNavigate(Route.Credits) }
            IconButton(onClick = { onNavigate(Route.Settings) }) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings")
            }
        }
        Spacer(Modifier.height(20.dp))

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(ColorPrimary, ColorPrimaryCyan)))
                .clickable { onNavigate(Route.Clone) }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(40.dp))
            Column(Modifier.padding(start = 16.dp)) {
                Text("Clone your voice", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Start recording")
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureTile("Text to Speech", "Turn text into lifelike speech", Icons.Filled.TextFields, Modifier.weight(1f)) { onNavigate(Route.Tts) }
            FeatureTile("Celebrity Voices", "Browse the voice catalog", Icons.Filled.Star, Modifier.weight(1f)) { onNavigate(Route.VoiceList) }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ColorSurface)
                .clickable { onNavigate(Route.Tools) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.ContentCut, contentDescription = null, tint = ColorSuccess, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text("Audio Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Trim, merge and edit audio in the Tools tab.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Badge("NEW", ColorSuccess)
        }
    }
}

@Composable
private fun FeatureTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(ColorSurface).clickable(onClick = onClick).padding(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = ColorPrimary)
        Box(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
