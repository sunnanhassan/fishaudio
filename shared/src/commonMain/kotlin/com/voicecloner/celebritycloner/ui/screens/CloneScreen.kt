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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.formatClock
import com.voicecloner.celebritycloner.platform.AudioRecorder
import com.voicecloner.celebritycloner.platform.MicPermission
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.platform.rememberNotificationPermissionRequest
import com.voicecloner.celebritycloner.platform.createAudioRecorder
import com.voicecloner.celebritycloner.platform.rememberMicPermission
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.components.onboarding.PillButton
import com.voicecloner.celebritycloner.ui.components.onboarding.brandGradient
import com.voicecloner.celebritycloner.ui.theme.ColorError
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

const val CLONE_MIN_SECONDS = 10
const val CLONE_MAX_SECONDS = 60
const val CLONE_COST = 20 // keep in sync with supabase/functions/clone

enum class ClonePhase { Idle, Recording, Recorded, Uploading, Done }

data class CloneState(
    val phase: ClonePhase = ClonePhase.Idle,
    val name: String = "",
    val consent: Boolean = false,
    val seconds: Int = 0,
    val audio: String? = null,
    val error: String? = null,
    val insufficientCredits: Boolean = false,
    val voiceName: String? = null,
    val voiceId: Long? = null,
) {
    val canSubmit: Boolean
        get() = phase == ClonePhase.Recorded && audio != null && consent && name.isNotBlank()
}

class CloneViewModel(
    private val jobRepo: JobRepository,
    private val appScope: CoroutineScope,
    private val recorder: AudioRecorder = createAudioRecorder(),
    private val telemetry: Telemetry? = null,
) {
    private val _state = MutableStateFlow(CloneState())
    val state: StateFlow<CloneState> = _state

    fun setName(value: String) = _state.update { it.copy(name = value.take(60), error = null) }
    fun setConsent(value: Boolean) = _state.update { it.copy(consent = value) }

    /** Caller has already confirmed mic permission. */
    fun startRecording() {
        if (_state.value.phase == ClonePhase.Recording || _state.value.phase == ClonePhase.Uploading) return
        val ok = recorder.start(onInterrupted = { finishRecording(interrupted = true) })
        _state.update {
            if (ok) it.copy(phase = ClonePhase.Recording, seconds = 0, audio = null, error = null, insufficientCredits = false)
            else it.copy(phase = ClonePhase.Idle, error = "Couldn't open the microphone. Close other apps using it and try again.")
        }
    }

    /** Called once per second by the screen while recording; auto-stops at the maximum. */
    fun tick() {
        if (_state.value.phase != ClonePhase.Recording) return
        _state.update { it.copy(seconds = it.seconds + 1) }
        if (_state.value.seconds >= CLONE_MAX_SECONDS) finishRecording(interrupted = false)
    }

    fun stopRecording() = finishRecording(interrupted = false)

    private fun finishRecording(interrupted: Boolean) {
        if (_state.value.phase != ClonePhase.Recording) return
        val secs = _state.value.seconds
        if (secs < CLONE_MIN_SECONDS) {
            recorder.cancel()
            val why = if (interrupted) "Recording stopped because another app or a call took the microphone." else "That was only ${secs}s."
            _state.update { it.copy(phase = ClonePhase.Idle, seconds = 0, error = "$why Record at least $CLONE_MIN_SECONDS seconds.") }
            return
        }
        val audio = recorder.stop()
        _state.update {
            if (audio == null) it.copy(phase = ClonePhase.Idle, seconds = 0, error = "Nothing was recorded. Please try again.")
            else it.copy(
                phase = ClonePhase.Recorded,
                audio = audio,
                error = if (interrupted) "Recording was interrupted at ${secs}s. You can use it or record again." else null,
            )
        }
    }

    /** Leaving the screen mid-recording throws the take away. */
    fun cancelRecording() {
        if (_state.value.phase != ClonePhase.Recording) return
        recorder.cancel()
        _state.update { it.copy(phase = ClonePhase.Idle, seconds = 0) }
    }

    fun reRecord() {
        if (_state.value.phase == ClonePhase.Uploading) return
        _state.update { it.copy(phase = ClonePhase.Idle, seconds = 0, audio = null, error = null) }
    }

    fun submit(): Job? {
        val s = _state.value
        if (!s.canSubmit) return null
        _state.update { it.copy(phase = ClonePhase.Uploading, error = null) }
        telemetry?.cloneStart(s.seconds)
        return appScope.launch {
            val r = jobRepo.clone(s.name.trim(), s.audio!!)
            telemetry?.cloneResult(when { r is ApiResult.Success -> "ok"; (r as ApiResult.Error).status == 402 -> "no_credits"; else -> "error" })
            _state.update {
                when (r) {
                    is ApiResult.Success -> it.copy(phase = ClonePhase.Done, voiceName = s.name.trim(), voiceId = r.data.voiceId, audio = null)
                    is ApiResult.Error ->
                        if (r.status == 402) it.copy(phase = ClonePhase.Recorded, insufficientCredits = true)
                        else it.copy(phase = ClonePhase.Recorded, error = "Cloning failed: ${r.message}")
                }
            }
        }
    }

    fun startOver() = _state.update { CloneState() }
}

@Composable
fun CloneScreen(onGetCredits: () -> Unit, onUseVoice: (voiceId: Long?) -> Unit) {
    val vm = koinInject<CloneViewModel>()
    val state by vm.state.collectAsState()
    val mic = rememberMicPermission()
    val askNotifications = rememberNotificationPermissionRequest()

    DisposableEffect(Unit) { onDispose { vm.cancelRecording() } }
    LaunchedEffect(state.phase) {
        while (state.phase == ClonePhase.Recording) { delay(1000); vm.tick() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader("Clone your voice", "Record $CLONE_MIN_SECONDS–$CLONE_MAX_SECONDS seconds of one clear speaker in a quiet room.")
        Spacer(Modifier.height(20.dp))

        if (state.phase == ClonePhase.Done) {
            DoneCard(state.voiceName.orEmpty(), onUseVoice = { val id = state.voiceId; vm.startOver(); onUseVoice(id) }, onAgain = vm::startOver)
            return@Column
        }

        // Recorder card
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ColorSurface).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val recording = state.phase == ClonePhase.Recording
            Text(formatClock(state.seconds.toLong()), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            Text("of ${formatClock(CLONE_MAX_SECONDS.toLong())}", color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { state.seconds / CLONE_MAX_SECONDS.toFloat() },
                color = if (state.seconds >= CLONE_MIN_SECONDS) ColorSuccess else ColorPrimary,
                trackColor = ColorSurfaceAlt,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (state.seconds < CLONE_MIN_SECONDS && recording) "Keep going: at least ${CLONE_MIN_SECONDS - state.seconds}s more" else " ",
                color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(12.dp))

            when (mic.state) {
                MicPermission.Granted -> {
                    val enabled = state.phase != ClonePhase.Uploading
                    Box(
                        Modifier.size(84.dp).clip(CircleShape)
                            .then(if (recording) Modifier.background(ColorError) else Modifier.background(brandGradient))
                            .clickable(enabled = enabled) { if (recording) vm.stopRecording() else vm.startRecording() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (recording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (recording) "Stop recording" else "Start recording",
                            tint = Color.White, modifier = Modifier.size(40.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (state.phase) {
                            ClonePhase.Recording -> "Recording... tap to stop"
                            ClonePhase.Recorded -> "Recorded ${state.seconds}s"
                            else -> "Tap to start recording"
                        },
                        color = ColorTextSecondary,
                    )
                    if (state.phase == ClonePhase.Recorded) {
                        TextButton(onClick = vm::reRecord) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.size(4.dp)); Text("Record again")
                        }
                    }
                }
                MicPermission.PermanentlyDenied -> PermissionBox(
                    "Microphone access is turned off for this app. Turn it on in Settings to record.",
                    "Open Settings", mic::openAppSettings,
                )
                else -> PermissionBox(
                    if (mic.state == MicPermission.Denied) "We need the microphone to record your voice sample."
                    else "Allow microphone access to record a voice sample.",
                    "Allow microphone", mic::request,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = state.name,
            onValueChange = vm::setName,
            label = { Text("Voice name") },
            placeholder = { Text("e.g. My narrator voice") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            supportingText = { Text("${state.name.length} / 60") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { vm.setConsent(!state.consent) }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = state.consent, onCheckedChange = vm::setConsent)
            Text(
                "This is my own voice, or I have the speaker's permission to clone it.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        state.error?.let { Text(it, color = ColorError, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp)) }
        if (state.insufficientCredits) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Cloning needs $CLONE_COST credits.", color = ColorError, modifier = Modifier.weight(1f))
                TextButton(onClick = onGetCredits) { Text("Get credits") }
            }
        }
        Spacer(Modifier.height(8.dp))

        if (state.phase == ClonePhase.Uploading) {
            Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp); Spacer(Modifier.size(12.dp)); Text("Creating your voice...")
            }
        } else {
            PillButton(
                "Create voice · $CLONE_COST credits",
                { vm.submit()?.let { askNotifications() } }, // ask in context: they're waiting on a result
                enabled = state.canSubmit,
                container = ColorPrimary,
                content = Color.White,
            )
            if (!state.canSubmit && state.phase == ClonePhase.Recorded) {
                Text(
                    when {
                        state.name.isBlank() -> "Add a name for this voice."
                        !state.consent -> "Confirm you have permission to clone this voice."
                        else -> ""
                    },
                    color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionBox(message: String, action: String, onAction: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.Mic, contentDescription = null, tint = ColorTextSecondary, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(8.dp))
        Text(message, textAlign = TextAlign.Center, color = ColorTextSecondary)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun DoneCard(name: String, onUseVoice: () -> Unit, onAgain: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ColorSurface).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ColorSuccess, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text("\"$name\" is ready", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("Only you can see and use this voice.", color = ColorTextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        PillButton("Use it in Text to Speech", onUseVoice, container = ColorPrimary, content = Color.White)
        TextButton(onClick = onAgain) { Text("Clone another voice") }
    }
}
