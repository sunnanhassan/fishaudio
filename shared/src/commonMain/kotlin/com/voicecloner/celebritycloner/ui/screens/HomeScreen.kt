package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.ui.UiState
import com.voicecloner.celebritycloner.ui.components.EmptyView
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LoadingView
import com.voicecloner.celebritycloner.ui.components.VoiceCard
import com.voicecloner.celebritycloner.ui.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class HomeViewModel(private val voiceRepo: VoiceRepository) {
    private val _state = MutableStateFlow<UiState<List<Celebrity>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Celebrity>>> = _state

    suspend fun load() {
        _state.value = UiState.Loading
        _state.value = when (val r = voiceRepo.celebrities()) {
            is ApiResult.Success -> UiState.Content(r.data)
            is ApiResult.Error -> UiState.Error(r.message)
        }
    }
}

@Composable
fun HomeScreen(onNavigate: (Route) -> Unit) {
    val vm = koinInject<HomeViewModel>()
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Speech AI", style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(4.dp))
        Text("Clone voices & turn text into speech.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { onNavigate(Route.Tts) }) { Text("TTS") }
            FilledTonalButton(onClick = { onNavigate(Route.Clone) }) { Text("Clone") }
            FilledTonalButton(onClick = { onNavigate(Route.Library) }) { Text("Library") }
            FilledTonalButton(onClick = { onNavigate(Route.Credits) }) { Text("Credits") }
        }

        Spacer(Modifier.height(16.dp))
        Text("Voices", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))

        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message) { scope.launch { vm.load() } }
            is UiState.Content ->
                if (s.data.isEmpty()) EmptyView("No voices yet")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(s.data, key = { it.id ?: it.name ?: "" }) { voice ->
                        VoiceCard(voice) { onNavigate(Route.VoiceDetail(voice.id ?: 0L, voice.name ?: "")) }
                    }
                }
        }
    }
}
