package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.TtsResponse
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.MAX_TTS_CHARS
import com.voicecloner.celebritycloner.domain.TtsDraft
import com.voicecloner.celebritycloner.domain.emotionMarker
import com.voicecloner.celebritycloner.domain.emotionTags
import com.voicecloner.celebritycloner.domain.insertAt
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.ui.components.AppSearchField
import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.components.onboarding.Avatar
import com.voicecloner.celebritycloner.ui.components.onboarding.brandGradient
import com.voicecloner.celebritycloner.ui.theme.ColorError
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

data class TtsState(
    val voices: List<Celebrity> = emptyList(),
    val voicesLoading: Boolean = true,
    val voicesError: String? = null,
    val selectedVoiceId: Long? = null,
    val text: String = "",
    val cursor: Int = 0,
    val title: String = "",
    val speed: Float = 1f,
    val format: String = "mp3",
    val cost: Int? = null,
    val generating: Boolean = false,
    val result: TtsResponse? = null,
    val error: String? = null,
    val insufficientCredits: Boolean = false,
    val notice: String? = null,
) {
    val selectedVoice: Celebrity? get() = voices.firstOrNull { it.id == selectedVoiceId }
    val canGenerate: Boolean
        get() = !generating && text.isNotBlank() && text.length <= MAX_TTS_CHARS && selectedVoiceId != null
}

/**
 * App-lifetime (Koin single) so the draft survives tab switches, and generation runs in [appScope]
 * so leaving the screen doesn't cancel a paid job; the finished job also shows up in Library.
 */
class TtsViewModel(
    private val voiceRepo: VoiceRepository,
    private val creditRepo: CreditRepository,
    private val jobRepo: JobRepository,
    private val draft: TtsDraft,
    private val appScope: CoroutineScope,
    private val telemetry: Telemetry? = null,
) {
    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state

    suspend fun loadVoices() {
        _state.update { it.copy(voicesLoading = true, voicesError = null) }
        val celebs = voiceRepo.celebrities()
        val tts = voiceRepo.ttsVoices()
        val voices = listOfNotNull((celebs as? ApiResult.Success)?.data, (tts as? ApiResult.Success)?.data).flatten()
        val error = if (voices.isEmpty()) (celebs as? ApiResult.Error ?: tts as? ApiResult.Error)?.message else null
        _state.update { s ->
            val keep = s.selectedVoiceId?.takeIf { id -> voices.any { it.id == id } }
            s.copy(voices = voices, voicesLoading = false, voicesError = error, selectedVoiceId = keep ?: voices.firstOrNull()?.id)
        }
        consumeDraft()
    }

    /** Voice picked on the Voices tab wins over the current selection. */
    fun consumeDraft() {
        val id = draft.pendingVoiceId ?: return
        if (_state.value.voices.any { it.id == id }) {
            _state.update { it.copy(selectedVoiceId = id, result = null) }
            draft.pendingVoiceId = null
        }
    }

    fun selectVoice(id: Long?) = _state.update { it.copy(selectedVoiceId = id, result = null) }

    /** Typing: anything past the limit is cut, never silently accepted. */
    fun onTextChange(text: String, cursor: Int) {
        val cut = text.length > MAX_TTS_CHARS
        _state.update {
            it.copy(
                text = text.take(MAX_TTS_CHARS),
                cursor = cursor.coerceAtMost(MAX_TTS_CHARS),
                error = null,
                notice = if (cut) "Text is limited to $MAX_TTS_CHARS characters." else it.notice,
            )
        }
    }

    fun paste(clip: String?) {
        if (clip.isNullOrEmpty()) { _state.update { it.copy(notice = "Clipboard is empty.") }; return }
        applyInsert(clip, "Pasted text was cut to fit $MAX_TTS_CHARS characters.")
    }

    fun addEmotion(tag: String) {
        val s = _state.value
        applyInsert(emotionMarker(tag, s.text, s.cursor), "No room left for an emotion tag.")
    }

    private fun applyInsert(insert: String, truncatedNotice: String) {
        val s = _state.value
        val edit = insertAt(s.text, s.cursor, insert)
        _state.update { it.copy(text = edit.text, cursor = edit.cursor, notice = if (edit.truncated) truncatedNotice else null) }
    }

    fun setTitle(value: String) = _state.update { it.copy(title = value.take(80)) }
    fun setSpeed(value: Float) = _state.update { it.copy(speed = value.coerceIn(0.5f, 2f)) }
    fun setFormat(value: String) = _state.update { it.copy(format = if (value == "wav") "wav" else "mp3") }
    fun clearNotice() = _state.update { it.copy(notice = null) }
    fun dismissInsufficient() = _state.update { it.copy(insufficientCredits = false) }

    suspend fun refreshCost() {
        val text = _state.value.text
        if (text.isBlank()) { _state.update { it.copy(cost = null) }; return }
        val cost = (creditRepo.calculateCost(text.length) as? ApiResult.Success)?.data?.creditCost
        // Ignore a stale answer if the user kept typing.
        if (_state.value.text == text) _state.update { it.copy(cost = cost) }
    }

    /** Returns the running job (tests join it); null when nothing was started. */
    fun generate(): Job? {
        val s = _state.value
        if (!s.canGenerate) return null // also the double-tap guard: generating is set synchronously below
        _state.update { it.copy(generating = true, error = null, result = null) }
        return appScope.launch {
            val r = jobRepo.tts(s.text.trim(), s.selectedVoiceId, s.title.trim(), s.speed, s.format)
            telemetry?.ttsGenerate(s.text.length, s.speed, s.format, when { r is ApiResult.Success -> "ok"; (r as ApiResult.Error).status == 402 -> "no_credits"; else -> "error" })
            _state.update {
                when (r) {
                    is ApiResult.Success -> it.copy(generating = false, result = r.data)
                    is ApiResult.Error ->
                        if (r.status == 402) it.copy(generating = false, insufficientCredits = true)
                        else it.copy(generating = false, error = r.message)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsScreen(onGetCredits: () -> Unit, onGoPremium: () -> Unit) {
    val vm = koinInject<TtsViewModel>()
    val state by vm.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var emotionMenu by remember { mutableStateOf(false) }
    val player = remember { createAudioPlayer() }
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    LaunchedEffect(LocalReconnects.current) { vm.loadVoices() }
    LaunchedEffect(state.text) { delay(400); vm.refreshCost() }
    LaunchedEffect(state.notice) { if (state.notice != null) { delay(3000); vm.clearNotice() } }
    LaunchedEffect(state.result) { player.stop(); playing = false }

    // Field value mirrors VM text + cursor so Paste and Add Emotion insert at the caret.
    val field = TextFieldValue(state.text, TextRange(state.cursor.coerceIn(0, state.text.length)))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader("Text to Speech", "Pick a voice and turn your text into speech")
        Spacer(Modifier.height(16.dp))

        Label("Target voice")
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurface)
                .border(1.dp, ColorSurfaceAlt, RoundedCornerShape(16.dp))
                .clickable(enabled = state.voices.isNotEmpty()) { showPicker = true }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val voice = state.selectedVoice
            when {
                state.voicesLoading -> { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp); Spacer(Modifier.size(12.dp)); Text("Loading voices...") }
                voice != null -> { Avatar(voice.name ?: "?", 36.dp); Spacer(Modifier.size(12.dp)); Text(voice.name ?: "Voice", Modifier.weight(1f), fontWeight = FontWeight.SemiBold) }
                else -> Text(state.voicesError?.let { "Couldn't load voices. Tap Retry." } ?: "No voices available", Modifier.weight(1f), color = ColorTextSecondary)
            }
            if (state.voicesError != null && state.voices.isEmpty()) {
                TextButton(onClick = { scope.launch { vm.loadVoices() } }) { Text("Retry") }
            } else if (state.voices.isNotEmpty()) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Choose voice")
            }
        }
        Spacer(Modifier.height(16.dp))

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurface).border(1.dp, ColorSurfaceAlt, RoundedCornerShape(16.dp)).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Transcript", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.paste(clipboard.getText()?.text) }) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.size(4.dp)); Text("Paste")
                }
                Box {
                    TextButton(onClick = { emotionMenu = true }) { Text("Add emotion", color = ColorPrimary) }
                    DropdownMenu(expanded = emotionMenu, onDismissRequest = { emotionMenu = false }) {
                        emotionTags.forEach { tag ->
                            DropdownMenuItem(text = { Text(tag.replaceFirstChar { it.uppercase() }) }, onClick = { vm.addEmotion(tag); emotionMenu = false })
                        }
                    }
                }
            }
            TextField(
                value = field,
                onValueChange = { vm.onTextChange(it.text, it.selection.end) },
                placeholder = { Text("Type what the voice should say.") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                val near = state.text.length >= MAX_TTS_CHARS * 0.9
                Text(
                    "${state.text.length} / $MAX_TTS_CHARS characters",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (near) ColorError else ColorTextSecondary,
                    modifier = Modifier.clip(CircleShape).background(ColorSurfaceAlt).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        AnimatedVisibility(state.notice != null) {
            Text(state.notice.orEmpty(), color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = state.title,
            onValueChange = vm::setTitle,
            label = { Text("Name (optional)") },
            placeholder = { Text("e.g. My podcast intro") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showAdvanced = !showAdvanced }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Tune, contentDescription = null, tint = ColorPrimary)
            Text("Advanced audio controls", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Icon(if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (showAdvanced) "Collapse" else "Expand")
        }
        AnimatedVisibility(showAdvanced) {
            Column {
                Text("Speed: ${(state.speed * 100).toInt() / 100.0}x", style = MaterialTheme.typography.labelLarge)
                Slider(value = state.speed, onValueChange = { vm.setSpeed((it * 4).toInt() / 4f) }, valueRange = 0.5f..2f, steps = 5)
                Text("Format", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = state.format == "mp3", onClick = { vm.setFormat("mp3") }, label = { Text("MP3 (smaller)") })
                    FilterChip(selected = state.format == "wav", onClick = { vm.setFormat("wav") }, label = { Text("WAV (studio)") })
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        state.error?.let { Text(it, color = ColorError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }

        Button(
            onClick = { vm.generate() },
            enabled = state.canGenerate,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = ColorSurfaceAlt),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Box(
                Modifier.fillMaxSize().then(if (state.canGenerate) Modifier.background(brandGradient) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (state.generating) CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(state.cost?.let { "Generate speech · $it credit${if (it == 1) "" else "s"}" } ?: "Generate speech", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        if (state.selectedVoiceId == null && !state.voicesLoading) {
            Text("Choose a voice first.", color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
        }

        state.result?.audioUrl?.let { url ->
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurface).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(ColorPrimary).clickable {
                        if (playing) { player.stop(); playing = false } else { player.play(url); playing = true }
                    },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (playing) "Stop" else "Play", tint = Color.White) }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Your audio is ready", fontWeight = FontWeight.Bold)
                    Text("Saved to Library", color = ColorSuccess, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPicker) {
        ModalBottomSheet(onDismissRequest = { showPicker = false }, containerColor = ColorSurface) {
            var query by remember { mutableStateOf("") }
            Column(Modifier.padding(horizontal = 16.dp)) {
                AppSearchField(query, { query = it }, "Search voices...")
                Spacer(Modifier.height(8.dp))
                val shown = state.voices.filter { query.isBlank() || (it.name ?: "").contains(query, ignoreCase = true) }
                if (shown.isEmpty()) Text("No matching voices", color = ColorTextSecondary, modifier = Modifier.padding(16.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(shown, key = { it.id ?: 0L }) { voice ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (voice.id == state.selectedVoiceId) ColorPrimary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable { vm.selectVoice(voice.id); showPicker = false }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(voice.name ?: "?", 36.dp)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(voice.name ?: "Voice", fontWeight = FontWeight.SemiBold)
                                Text(voice.notes ?: voice.category.orEmpty().replaceFirstChar { it.uppercase() }, color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (state.insufficientCredits) {
        AlertDialog(
            onDismissRequest = vm::dismissInsufficient,
            title = { Text("Not enough credits") },
            text = { Text("This needs ${state.cost ?: "more"} credits. Watch a short ad for free credits, or go Premium.") },
            confirmButton = { TextButton(onClick = { vm.dismissInsufficient(); onGetCredits() }) { Text("Get free credits") } },
            dismissButton = { TextButton(onClick = { vm.dismissInsufficient(); onGoPremium() }) { Text("Go Premium") } },
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = ColorTextSecondary, modifier = Modifier.padding(bottom = 6.dp))
}
