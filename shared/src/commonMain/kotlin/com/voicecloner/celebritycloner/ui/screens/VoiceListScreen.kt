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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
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
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.ui.UiState
import com.voicecloner.celebritycloner.ui.components.AppSearchField
import com.voicecloner.celebritycloner.ui.components.ChipRow
import com.voicecloner.celebritycloner.ui.components.EmptyView
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LoadingView
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.navigation.Route
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

val voiceCategories = listOf("All", "Actor", "Musician", "Politician", "Athlete", "Character")

class VoiceListViewModel(private val voiceRepo: VoiceRepository) {
    private val _state = MutableStateFlow<UiState<List<Celebrity>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Celebrity>>> = _state

    suspend fun load(search: String = "", category: String = "All") {
        _state.value = UiState.Loading
        val request = CelebrityListRequest(
            search = search.takeIf { it.isNotBlank() },
            category = category.takeIf { it != "All" }?.lowercase(),
        )
        _state.value = when (val r = voiceRepo.celebrities(request)) {
            is ApiResult.Success -> UiState.Content(r.data)
            is ApiResult.Error -> UiState.Error(r.message)
        }
    }
}

@Composable
fun VoiceListScreen(onOpenVoice: (Route.VoiceDetail) -> Unit) {
    val vm = org.koin.compose.koinInject<VoiceListViewModel>()
    val state by vm.state.collectAsState()
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val scope = rememberCoroutineScope()
    val player = remember { createAudioPlayer() }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    // Re-runs on every query/category change; the delay debounces typing and cancels stale loads.
    LaunchedEffect(search, category, LocalReconnects.current) {
        delay(300)
        vm.load(search, category)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp)) {
        ScreenHeader("Generate Speech", "Pick a voice and create high-quality AI speech")
        Spacer(Modifier.height(12.dp))
        AppSearchField(search, { search = it }, "Search voices...")
        Spacer(Modifier.height(12.dp))
        ChipRow(voiceCategories, category) { category = it }
        Spacer(Modifier.height(12.dp))
        Text("All voices", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        when (val s = state) {
            is UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message, onRetry = { scope.launch { vm.load(search, category) } })
            is UiState.Content ->
                if (s.data.isEmpty()) EmptyView("No matching voices")
                else LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(s.data, key = { it.id ?: it.name ?: "" }) { voice ->
                        VoiceGridCard(
                            voice,
                            onPreview = { voice.audioPath?.let(player::play) },
                            onClick = { onOpenVoice(Route.VoiceDetail(voice.id ?: 0L, voice.name ?: "")) },
                        )
                    }
                }
        }
    }
}

@Composable
private fun VoiceGridCard(voice: Celebrity, onPreview: () -> Unit, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).background(ColorSurface).clickable(onClick = onClick).padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(ColorPrimary.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                Text(voice.name?.take(1)?.uppercase().orEmpty(), fontWeight = FontWeight.Bold, color = ColorPrimary)
            }
            Spacer(Modifier.weight(1f))
            if (voice.audioPath != null) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Preview ${voice.name}",
                    modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onPreview),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(voice.name ?: "Voice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            voice.notes ?: voice.category.orEmpty().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

