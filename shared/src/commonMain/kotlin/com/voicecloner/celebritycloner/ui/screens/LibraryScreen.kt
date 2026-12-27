package com.voicecloner.celebritycloner.ui.screens

import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.RealtimeClient
import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.ui.UiState
import com.voicecloner.celebritycloner.ui.components.AppSearchField
import com.voicecloner.celebritycloner.ui.components.Badge
import com.voicecloner.celebritycloner.ui.components.ChipRow
import com.voicecloner.celebritycloner.ui.components.EmptyView
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LoadingView
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.theme.ColorError
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorWarning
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

private val libraryTabs = listOf("Recent", "TTS", "Cloned")

/** Pure so it can be unit tested: tab filter (by job type) plus text search over the transcript. */
fun filterJobs(jobs: List<JobModel>, tab: String, query: String): List<JobModel> =
    jobs.filter { job ->
        when (tab) {
            "TTS" -> job.type == "tts"
            "Cloned" -> job.type == "clone"
            else -> true
        } && (query.isBlank() || job.transcript.orEmpty().contains(query, ignoreCase = true))
    }

@Composable
fun LibraryScreen() {
    val vm = koinInject<LibraryViewModel>()
    val realtime = koinInject<RealtimeClient>()
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    val player = remember { createAudioPlayer() }
    var tab by remember { mutableStateOf("Recent") }
    var query by remember { mutableStateOf("") }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    LaunchedEffect(LocalReconnects.current) {
        vm.load()
        realtime.jobUpdates().collect { vm.load() }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Library", "Manage your voice clones and audio")
        Spacer(Modifier.height(12.dp))
        AppSearchField(query, { query = it }, "Search your audio…")
        Spacer(Modifier.height(12.dp))
        ChipRow(libraryTabs, tab) { tab = it }
        Spacer(Modifier.height(12.dp))

        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message) { scope.launch { vm.load() } }
            is UiState.Content -> {
                val rows = filterJobs(s.data, tab, query)
                if (rows.isEmpty()) EmptyView("Nothing here yet")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rows, key = { it.id ?: "" }) { job -> JobRow(job, onPlay = { job.audioUrl?.let(player::play) }) }
                }
            }
        }
    }
}

@Composable
private fun JobRow(job: JobModel, onPlay: () -> Unit) {
    val (statusText, statusColor) = when (job.status) {
        "completed" -> (if (job.type == "clone") "CLONE" else "TTS") to ColorPrimary
        "failed" -> "FAILED" to ColorError
        else -> (job.status ?: "queued").uppercase() to ColorWarning
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurface).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val playable = job.audioUrl != null
        Icon(
            Icons.Filled.PlayArrow,
            contentDescription = if (playable) "Play" else null,
            tint = if (playable) ColorSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).let { if (playable) it.clickable(onClick = onPlay) else it }.padding(8.dp),
        )
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (job.type == "clone") "Voice clone" else "Text to speech", fontWeight = FontWeight.Bold)
                Badge(statusText, statusColor)
            }
            // shortcut: shows the date portion of created_at, upgrade to relative time with kotlinx-datetime.
            Text("Created ${job.createdAt.orEmpty().take(10)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            job.transcript?.let {
                Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
