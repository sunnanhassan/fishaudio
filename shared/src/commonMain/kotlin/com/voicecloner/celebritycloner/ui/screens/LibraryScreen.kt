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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.RealtimeClient
import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.ui.UiState
import com.voicecloner.celebritycloner.ui.components.EmptyView
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LoadingView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class LibraryViewModel(private val jobRepo: JobRepository) {
    private val _state = MutableStateFlow<UiState<List<JobModel>>>(UiState.Loading)
    val state: StateFlow<UiState<List<JobModel>>> = _state

    suspend fun load() {
        _state.value = when (val r = jobRepo.listJobs()) {
            is ApiResult.Success -> UiState.Content(r.data)
            is ApiResult.Error -> UiState.Error(r.message)
        }
    }
}

@Composable
fun LibraryScreen() {
    val vm = koinInject<LibraryViewModel>()
    val realtime = koinInject<RealtimeClient>()
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    val player = remember { createAudioPlayer() }

    LaunchedEffect(Unit) {
        vm.load()
        realtime.jobUpdates().collect { vm.load() }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Library", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(12.dp))
        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message) { scope.launch { vm.load() } }
            is UiState.Content ->
                if (s.data.isEmpty()) EmptyView("No jobs yet")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(s.data, key = { it.id ?: "" }) { job ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(job.type ?: "job", style = MaterialTheme.typography.titleMedium)
                                    Text(job.status ?: "", color = MaterialTheme.colorScheme.primary)
                                }
                                job.transcript?.let { Text(it, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                job.audioUrl?.let { url ->
                                    Spacer(Modifier.height(8.dp))
                                    Button(onClick = { player.play(url) }) { Text("Play") }
                                }
                            }
                        }
                    }
                }
        }
    }
}
