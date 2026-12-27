package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import com.voicecloner.celebritycloner.data.remote.models.TtsResponse
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class TtsViewModel(
    private val voiceRepo: VoiceRepository,
    private val creditRepo: CreditRepository,
    private val jobRepo: JobRepository,
) {
    private val _voices = MutableStateFlow<List<Celebrity>>(emptyList())
    val voices: StateFlow<List<Celebrity>> = _voices
    private val _cost = MutableStateFlow<Int?>(null)
    val cost: StateFlow<Int?> = _cost
    private val _result = MutableStateFlow<TtsResponse?>(null)
    val result: StateFlow<TtsResponse?> = _result
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _generating = MutableStateFlow(false)
    val generating: StateFlow<Boolean> = _generating

    suspend fun loadVoices() {
        when (val r = voiceRepo.ttsVoices()) {
            is ApiResult.Success -> _voices.value = r.data
            is ApiResult.Error -> _error.value = r.message
        }
    }

    suspend fun updateCost(text: String) {
        if (text.isBlank()) { _cost.value = null; return }
        _cost.value = when (val r = creditRepo.calculateCost(text.length)) {
            is ApiResult.Success -> r.data.creditCost
            is ApiResult.Error -> null
        }
    }

    suspend fun generate(text: String, voiceId: Long?) {
        _generating.value = true
        _error.value = null
        when (val r = jobRepo.tts(text, voiceId)) {
            is ApiResult.Success -> _result.value = r.data
            is ApiResult.Error -> _error.value = r.message
        }
        _generating.value = false
    }
}

@Composable
fun TtsScreen() {
    val vm = koinInject<TtsViewModel>()
    val voices by vm.voices.collectAsState()
    val cost by vm.cost.collectAsState()
    val result by vm.result.collectAsState()
    val error by vm.error.collectAsState()
    val generating by vm.generating.collectAsState()
    val scope = rememberCoroutineScope()

    var text by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val player = remember { createAudioPlayer() }

    LaunchedEffect(Unit) { vm.loadVoices() }
    LaunchedEffect(text) { delay(400); vm.updateCost(text) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Text to speech", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Text") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
        )
        Spacer(Modifier.height(8.dp))
        Text(cost?.let { "Estimated cost: $it credits" } ?: "Enter text to estimate cost", style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))
        if (voices.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(voices, key = { it.id ?: it.name ?: "" }) { voice ->
                    FilterChip(
                        selected = selectedId == voice.id,
                        onClick = { selectedId = voice.id },
                        label = { Text(voice.name ?: "Voice") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (error != null) Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { scope.launch { vm.generate(text.trim(), selectedId) } },
            enabled = !generating && text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (generating) CircularProgressIndicator() else Text("Generate")
        }

        result?.audioUrl?.let { url ->
            Spacer(Modifier.height(16.dp))
            Text("Done! Audio URL:", style = MaterialTheme.typography.titleMedium)
            Text(url, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { player.play(url) }, modifier = Modifier.fillMaxWidth()) { Text("Play") }
        }
    }
}
