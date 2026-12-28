package com.voicecloner.celebritycloner.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.RealtimeClient
import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.relativeTime
import com.voicecloner.celebritycloner.platform.AudioFiles
import com.voicecloner.celebritycloner.platform.audioFileName
import com.voicecloner.celebritycloner.platform.audioMimeType
import com.voicecloner.celebritycloner.platform.createAudioFiles
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.ui.UiState
import com.voicecloner.celebritycloner.ui.components.AppSearchField
import com.voicecloner.celebritycloner.ui.components.Badge
import com.voicecloner.celebritycloner.ui.components.ChipRow
import com.voicecloner.celebritycloner.ui.components.EmptyView
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LoadingView
import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.theme.ColorError
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import com.voicecloner.celebritycloner.ui.theme.ColorWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import org.koin.compose.koinInject

class LibraryViewModel(private val jobRepo: JobRepository) {
    private val _state = MutableStateFlow<UiState<List<JobModel>>>(UiState.Loading)
    val state: StateFlow<UiState<List<JobModel>>> = _state
    private val _busyId = MutableStateFlow<String?>(null)
    val busyId: StateFlow<String?> = _busyId
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    suspend fun load() {
        val r = jobRepo.listJobs()
        // Keep showing the old list if a background refresh fails.
        if (r is ApiResult.Error && _state.value is UiState.Content) { _message.value = r.message; return }
        _state.value = when (r) {
            is ApiResult.Success -> UiState.Content(r.data)
            is ApiResult.Error -> UiState.Error(r.message)
        }
    }

    fun clearMessage() { _message.value = null }

    suspend fun rename(job: JobModel, title: String) {
        val id = job.id ?: return
        val clean = title.trim().take(80)
        if (clean.isEmpty()) { _message.value = "Name can't be empty."; return }
        when (val r = jobRepo.rename(id, clean)) {
            is ApiResult.Success -> { updateLocal(id) { it.copy(title = clean) }; _message.value = "Renamed." }
            is ApiResult.Error -> _message.value = "Rename failed: ${r.message}"
        }
    }

    suspend fun delete(job: JobModel) {
        val id = job.id ?: return
        // shortcut: the storage file is not removed; add a storage cleanup function if space matters.
        when (val r = jobRepo.delete(id)) {
            is ApiResult.Success -> {
                (_state.value as? UiState.Content)?.let { s -> _state.value = UiState.Content(s.data.filterNot { it.id == id }) }
                _message.value = "Deleted."
            }
            is ApiResult.Error -> _message.value = "Delete failed: ${r.message}"
        }
    }

    /** Failed TTS jobs can be re-run from their transcript; it is a new, separately charged job. */
    suspend fun retry(job: JobModel) {
        val text = job.transcript ?: return
        _busyId.value = job.id
        when (val r = jobRepo.tts(text, job.voiceId, job.title)) {
            is ApiResult.Success -> { _message.value = "Generated again."; load() }
            is ApiResult.Error -> _message.value = if (r.status == 402) "Not enough credits to retry." else "Retry failed: ${r.message}"
        }
        _busyId.value = null
    }

    /** Download or share: fetch the bytes, then hand them to the platform. */
    suspend fun export(job: JobModel, files: AudioFiles, share: Boolean) {
        val url = job.audioUrl ?: return
        val id = job.id ?: return
        _busyId.value = id
        when (val r = jobRepo.download(url)) {
            is ApiResult.Success -> {
                val name = audioFileName(job.title ?: displayTitle(job), id, url)
                _message.value = runCatching {
                    withContext(Dispatchers.Main) {
                        if (share) { files.share(r.data, name, audioMimeType(name)); null }
                        else "Saved to ${files.save(r.data, name, audioMimeType(name))}"
                    }
                }.getOrElse { it.message ?: "Couldn't save the file." }
            }
            is ApiResult.Error -> _message.value = "Download failed: ${r.message}"
        }
        _busyId.value = null
    }

    private fun updateLocal(id: String, change: (JobModel) -> JobModel) {
        (_state.value as? UiState.Content)?.let { s -> _state.value = UiState.Content(s.data.map { if (it.id == id) change(it) else it }) }
    }
}

fun displayTitle(job: JobModel): String =
    job.title?.takeIf { it.isNotBlank() } ?: if (job.type == "clone") "Voice clone" else "Text to speech"

private val libraryTabs = listOf("Recent", "TTS", "Cloned")

/** Pure so it can be unit tested: tab filter (by job type) plus text search over title and transcript. */
fun filterJobs(jobs: List<JobModel>, tab: String, query: String): List<JobModel> =
    jobs.filter { job ->
        when (tab) {
            "TTS" -> job.type == "tts"
            "Cloned" -> job.type == "clone"
            else -> true
        } && (query.isBlank() || job.transcript.orEmpty().contains(query, ignoreCase = true) || job.title.orEmpty().contains(query, ignoreCase = true))
    }

@Composable
fun LibraryScreen() {
    val vm = koinInject<LibraryViewModel>()
    val realtime = koinInject<RealtimeClient>()
    val state by vm.state.collectAsState()
    val busyId by vm.busyId.collectAsState()
    val message by vm.message.collectAsState()
    val scope = rememberCoroutineScope()
    val player = remember { createAudioPlayer() }
    val files = remember { createAudioFiles() }
    var playingId by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("Recent") }
    var query by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<JobModel?>(null) }
    var deleting by remember { mutableStateOf<JobModel?>(null) }
    var now by remember { mutableStateOf(Clock.System.now()) }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    LaunchedEffect(LocalReconnects.current) {
        vm.load()
        realtime.jobUpdates().collect { vm.load() }
    }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = Clock.System.now() } } // keeps "3 mins ago" fresh
    LaunchedEffect(message) { if (message != null) { delay(3500); vm.clearMessage() } }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ScreenHeader("Library", "Manage your voice clones and audio")
        Spacer(Modifier.height(12.dp))
        AppSearchField(query, { query = it }, "Search your audio...")
        Spacer(Modifier.height(12.dp))
        ChipRow(libraryTabs, tab) { tab = it }
        Spacer(Modifier.height(8.dp))
        message?.let {
            Text(it, color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 4.dp))
        }

        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message) { scope.launch { vm.load() } }
            is UiState.Content -> {
                val rows = filterJobs(s.data, tab, query)
                if (rows.isEmpty()) EmptyView(if (s.data.isEmpty()) "Nothing here yet. Your generated audio will show up here." else "No matches.")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rows, key = { it.id ?: "" }) { job ->
                        JobRow(
                            job = job,
                            now = now,
                            playing = playingId == job.id,
                            busy = busyId == job.id,
                            onPlay = {
                                if (playingId == job.id) { player.stop(); playingId = null }
                                else job.audioUrl?.let { player.play(it); playingId = job.id }
                            },
                            onDownload = { scope.launch { vm.export(job, files, share = false) } },
                            onShare = { scope.launch { vm.export(job, files, share = true) } },
                            onRename = { renaming = job },
                            onDelete = { deleting = job },
                            onRetry = { scope.launch { vm.retry(job) } },
                        )
                    }
                }
            }
        }
    }

    renaming?.let { job ->
        var value by remember(job.id) { mutableStateOf(displayTitle(job)) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(value, { value = it.take(80) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { scope.launch { vm.rename(job, value) }; renaming = null }, enabled = value.isNotBlank()) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { job ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${displayTitle(job)}\"?") },
            text = { Text("This removes it from your library. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    if (playingId == job.id) { player.stop(); playingId = null }
                    scope.launch { vm.delete(job) }; deleting = null
                }) { Text("Delete", color = ColorError) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun JobRow(
    job: JobModel,
    now: kotlinx.datetime.Instant,
    playing: Boolean,
    busy: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onRetry: () -> Unit,
) {
    val (statusText, statusColor) = when (job.status) {
        "completed" -> (if (job.type == "clone") "CLONED" else "TTS") to ColorPrimary
        "failed" -> "FAILED" to ColorError
        else -> "PROCESSING" to ColorWarning
    }
    val playable = job.audioUrl != null && job.status == "completed"
    var menu by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurface).padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(if (playable) ColorPrimary.copy(alpha = 0.2f) else ColorSurfaceAlt)
                .clickable(enabled = playable, onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            when {
                busy -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                job.status == "failed" -> Icon(Icons.Filled.Refresh, contentDescription = null, tint = ColorError)
                else -> Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playable) (if (playing) "Stop" else "Play") else null,
                    tint = if (playable) ColorSuccess else ColorTextSecondary,
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(displayTitle(job), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Badge(statusText, statusColor)
            }
            Text(relativeTime(job.createdAt, now), style = MaterialTheme.typography.bodySmall, color = ColorTextSecondary)
            job.transcript?.takeIf { job.type == "tts" }?.let {
                Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = ColorTextSecondary)
            }
            if (job.status == "failed") {
                Text(
                    job.error?.take(80) ?: "Generation failed.",
                    maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = ColorError,
                )
            }
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "More options for ${displayTitle(job)}") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (playable) {
                    MenuItem("Download", Icons.Filled.Download) { menu = false; onDownload() }
                    MenuItem("Share", Icons.Filled.Share) { menu = false; onShare() }
                }
                if (job.status == "failed" && job.type == "tts" && job.transcript != null) {
                    MenuItem("Retry", Icons.Filled.Refresh) { menu = false; onRetry() }
                }
                MenuItem("Rename", Icons.Filled.Edit) { menu = false; onRename() }
                MenuItem("Delete", Icons.Filled.Delete, ColorError) { menu = false; onDelete() }
            }
        }
    }
}

@Composable
private fun MenuItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color = Color.Unspecified, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, color = if (tint == Color.Unspecified) Color.Unspecified else tint) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = if (tint == Color.Unspecified) ColorTextSecondary else tint) },
        onClick = onClick,
    )
}
