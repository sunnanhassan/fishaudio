package com.voicecloner.celebritycloner.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.platform.PlatformBackHandler
import com.voicecloner.celebritycloner.platform.createAudioPlayer
import com.voicecloner.celebritycloner.platform.createDeviceSpeaker
import com.voicecloner.celebritycloner.ui.components.onboarding.Avatar
import com.voicecloner.celebritycloner.ui.components.onboarding.OnboardingTopBar
import com.voicecloner.celebritycloner.ui.components.onboarding.PillButton
import com.voicecloner.celebritycloner.ui.components.onboarding.ProgressRing
import com.voicecloner.celebritycloner.ui.components.onboarding.WaveBars
import com.voicecloner.celebritycloner.ui.components.onboarding.Waveform
import com.voicecloner.celebritycloner.ui.theme.ColorBg
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import com.voicecloner.celebritycloner.ui.theme.ColorWarning
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// TODO(release): replace with hosted legal pages.
private const val TERMS_URL = "https://example.com/terms"
private const val PRIVACY_URL = "https://example.com/privacy"

@Composable
fun OnboardingScreen(vm: OnboardingViewModel, onExitApp: () -> Unit) {
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    var synthJob by remember { mutableStateOf<Job?>(null) }

    val back: () -> Unit = {
        synthJob?.cancel()
        if (!vm.back()) onExitApp()
    }
    PlatformBackHandler(onBack = back)

    Column(Modifier.fillMaxSize().background(ColorBg).systemBarsPadding().imePadding()) {
        if (state.progressIndex > 0) OnboardingTopBar(state.progressIndex, onBack = back)
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)) {
            when (state.step) {
                OnboardingStep.Welcome -> WelcomeStep(vm::start)
                OnboardingStep.Goal -> GoalStep(state.goalId, vm::selectGoal)
                OnboardingStep.TryVoice -> TryVoiceStep(state, vm::selectVoice, vm::updateText) {
                    synthJob = scope.launch { vm.generate() }
                }
                OnboardingStep.Synthesizing -> SynthesizingStep()
                OnboardingStep.Result -> ResultStep(state, vm::openPaywall)
                OnboardingStep.Paywall -> PaywallStep(state.planId, vm::selectPlan, onClose = vm::finish, onContinue = vm::finish)
            }
        }
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Text(subtitle, color = ColorTextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

// ---- 1. Welcome ----
@Composable
private fun WelcomeStep(onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Waveform()
        Spacer(Modifier.weight(1f))
        Text("Any Voice. Seconds Away.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(
            "Make lifelike AI voiceovers with iconic characters, trending voices, or your own voice.",
            color = ColorTextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(40.dp))
        PillButton("Get Started", onStart)
    }
}

// ---- 2. Goal ----
@Composable
private fun GoalStep(selectedId: String?, onSelect: (String) -> Unit) {
    var pending by remember { mutableStateOf<String?>(null) }
    val tapped = pending ?: selectedId
    // Brief pause so the user sees the check before the step changes.
    LaunchedEffect(pending) {
        val id = pending ?: return@LaunchedEffect
        delay(250)
        onSelect(id)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(16.dp))
        StepTitle("What will you create?", "Pick your main goal so we can set things up for you.")
        Spacer(Modifier.height(24.dp))
        goals.forEach { goal ->
            SelectableCard(selected = tapped == goal.id, onClick = { if (pending == null) pending = goal.id }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${goal.emoji}  ${goal.title}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(goal.subtitle, color = ColorTextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = if (tapped == goal.id) "Selected" else null,
                        tint = if (tapped == goal.id) ColorPrimary else ColorSurfaceAlt,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SelectableCard(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(if (selected) ColorPrimary.copy(alpha = 0.14f) else ColorSurface)
            .border(if (selected) 2.dp else 1.dp, if (selected) ColorPrimary else ColorSurfaceAlt, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        content = content,
    )
}

// ---- 3. Try voice ----
@Composable
private fun TryVoiceStep(state: OnboardingState, onVoice: (Int) -> Unit, onText: (String) -> Unit, onGenerate: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            StepTitle("Try it free", "Pick a voice and hear how real it sounds.")
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                demoVoices.forEachIndexed { i, voice ->
                    SelectableCard(selected = state.voiceIndex == i, onClick = { onVoice(i) }, modifier = Modifier.weight(1f)) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(voice.name, 56.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(voice.name, fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                            Text(voice.tag, color = ColorTextSecondary, maxLines = 2, minLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Text to speak:", style = MaterialTheme.typography.labelLarge, color = ColorTextSecondary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = state.text,
                onValueChange = onText,
                shape = RoundedCornerShape(16.dp),
                supportingText = { Text("${state.text.length} / $MAX_TEXT") },
                isError = state.text.isBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            )
        }
        PillButton(
            "Generate Audio ⚡",
            onGenerate,
            enabled = state.canGenerate,
            container = ColorPrimary,
            content = Color.White,
        )
    }
}

// ---- 4. Synthesizing ----
@Composable
private fun SynthesizingStep() {
    val progress = remember { Animatable(0f) }
    // Eases to 95% over the minimum synth time; the step leaves as soon as audio is ready.
    LaunchedEffect(Unit) { progress.animateTo(0.95f, tween(2500, easing = LinearEasing)) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        ProgressRing(progress.value)
        Spacer(Modifier.height(28.dp))
        Text("Building your AI voice…", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text("Hang tight while we generate the audio.", color = ColorTextSecondary, textAlign = TextAlign.Center)
    }
}

// ---- 5. Result ----
@Composable
private fun ResultStep(state: OnboardingState, onDownload: () -> Unit) {
    val player = remember { createAudioPlayer() }
    val speaker = remember { createDeviceSpeaker() }
    var playing by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    DisposableEffect(Unit) { onDispose { player.stop(); speaker.release() } }

    LaunchedEffect(playing) {
        if (playing) {
            // shortcut: waveform progress is time-based, not tied to real playback position.
            progress.snapTo(0f)
            progress.animateTo(1f, tween((state.text.length * 70).coerceIn(2000, 15000), easing = LinearEasing))
            if (state.audioUrl != null) playing = false
        } else {
            progress.snapTo(0f)
        }
    }

    fun toggle() {
        if (playing) {
            player.stop(); speaker.stop(); playing = false
        } else {
            playing = true
            val url = state.audioUrl
            if (url != null) player.play(url) else speaker.speak(state.text) { playing = false }
        }
    }

    Column(Modifier.fillMaxSize().padding(bottom = 24.dp)) {
        Column(Modifier.weight(1f)) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ColorSurface)
                    .border(1.dp, ColorSurfaceAlt, RoundedCornerShape(24.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Avatar(state.voice.name, 72.dp, ring = true)
                Spacer(Modifier.height(10.dp))
                Text("${state.voice.name}'s AI Voice", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ColorSurfaceAlt).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = ::toggle, modifier = Modifier.size(48.dp).clip(CircleShape).background(ColorPrimary)) {
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (playing) "Pause" else "Play", tint = Color.White)
                    }
                    Spacer(Modifier.size(12.dp))
                    WaveBars(progress.value, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("\"${state.text.trim()}\"", color = ColorTextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
            if (state.audioUrl == null) {
                Spacer(Modifier.height(8.dp))
                Text("Preview uses your device voice. Premium voices unlock with Pro.", color = ColorTextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelSmall)
            }
        }
        PillButton("Download & Share Audio", onDownload)
    }
}

// ---- 6. Paywall ----
private val features = listOf(
    "Unlimited high-quality voice generations",
    "Up to 5,000 characters per generation",
    "Full voice library, celebrity-style and AI",
    "Pro AI voice models",
    "Studio-quality export and download",
)

@Composable
private fun PaywallStep(planId: String, onPlan: (String) -> Unit, onClose: () -> Unit, onContinue: () -> Unit) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
        IconButton(onClick = onClose, modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(ColorSurface)) {
            Icon(Icons.Filled.Close, contentDescription = "Close")
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("4.7", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.size(8.dp))
                repeat(5) { i -> Icon(Icons.Filled.Star, contentDescription = null, tint = if (i < 4) ColorWarning else ColorSurfaceAlt, modifier = Modifier.size(18.dp)) }
            }
            Spacer(Modifier.height(12.dp))
            Text("Unlock Everything", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            features.forEach { f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ColorWarning, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(12.dp))
                    Text(f, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(16.dp))
            plans.forEach { plan ->
                val selected = plan.id == planId
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(if (selected) ColorWarning.copy(alpha = 0.12f) else ColorSurface)
                            .border(if (selected) 2.dp else 1.dp, if (selected) ColorWarning else ColorSurfaceAlt, RoundedCornerShape(20.dp))
                            .clickable { onPlan(plan.id) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = if (selected) "Selected" else null,
                            tint = if (selected) ColorWarning else ColorTextSecondary,
                        )
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.title, fontWeight = FontWeight.Bold)
                            plan.note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = ColorTextSecondary) }
                        }
                        Text(plan.price, fontWeight = FontWeight.Bold)
                    }
                    plan.badge?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp).clip(CircleShape).background(ColorWarning).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        PillButton("Continue", onContinue, container = ColorWarning, content = Color.Black)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = ColorTextSecondary, modifier = Modifier.size(14.dp))
            Text(" Secure payment · Cancel anytime", style = MaterialTheme.typography.labelSmall, color = ColorTextSecondary)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            // shortcut: no purchases exist yet, so Restore just closes; wire RevenueCat restore in phase 6.
            FooterLink("Restore") { onContinue() }
            FooterLink("Terms") { uri.openUri(TERMS_URL) }
            FooterLink("Privacy") { uri.openUri(PRIVACY_URL) }
        }
    }
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = ColorTextSecondary,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
    )
}
