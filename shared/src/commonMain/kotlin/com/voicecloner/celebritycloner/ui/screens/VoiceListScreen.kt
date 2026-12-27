package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest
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

class VoiceListViewModel(private val voiceRepo: VoiceRepository) {
    private val _state = MutableStateFlow<UiState<List<Celebrity>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Celebrity>>> = _state

    suspend fun load(search: String = "") {
        _state.value = UiState.Loading
        _state.value = when (val r = voiceRepo.celebrities(CelebrityListRequest(search = search.takeIf { it.isNotBlank() }))) {
            is ApiResult.Success -> UiState.Content(r.data)
            is ApiResult.Error -> UiState.Error(r.message)
        }
    }
}

@Composable
fun VoiceListScreen(onOpenVoice: (Route.VoiceDetail) -> Unit) {
    val vm = koinInject<VoiceListViewModel>()
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Voices", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it; scope.launch { vm.load(search) } },
            label = { Text("Search") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message) { scope.launch { vm.load(search) } }
            is UiState.Content ->
                if (s.data.isEmpty()) EmptyView("No matching voices")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(s.data, key = { it.id ?: it.name ?: "" }) { voice ->
                        VoiceCard(voice) { onOpenVoice(Route.VoiceDetail(voice.id ?: 0L, voice.name ?: "")) }
                    }
                }
        }
    }
}
