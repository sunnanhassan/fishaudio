package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.CreditTransaction
import com.voicecloner.celebritycloner.data.remote.models.Profile
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.formatClock
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.domain.relativeTime
import com.voicecloner.celebritycloner.domain.secondsUntil
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import com.voicecloner.celebritycloner.ui.components.ScreenHeader
import com.voicecloner.celebritycloner.ui.components.onboarding.PillButton
import com.voicecloner.celebritycloner.ui.components.onboarding.brandGradient
import com.voicecloner.celebritycloner.ui.theme.ColorError
import com.voicecloner.celebritycloner.ui.theme.ColorSuccess
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt
import com.voicecloner.celebritycloner.ui.theme.ColorTextSecondary
import com.voicecloner.celebritycloner.ui.theme.ColorWarning
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import org.koin.compose.koinInject

class CreditsViewModel(private val creditRepo: CreditRepository, private val telemetry: Telemetry? = null) {
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile
    private val _history = MutableStateFlow<List<CreditTransaction>>(emptyList())
    val history: StateFlow<List<CreditTransaction>> = _history
    /** ISO time the next free reward unlocks; null or past means available now. */
    private val _rewardAt = MutableStateFlow<String?>(null)
    val rewardAt: StateFlow<String?> = _rewardAt
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _claiming = MutableStateFlow(false)
    val claiming: StateFlow<Boolean> = _claiming

    suspend fun load() {
        when (val r = creditRepo.balance()) {
            is ApiResult.Success -> { _profile.value = r.data; _error.value = null }
            is ApiResult.Error -> _error.value = r.message
        }
        (creditRepo.transactions() as? ApiResult.Success)?.let { _history.value = it.data }
        (creditRepo.rewardAvailableAt() as? ApiResult.Success)?.let { _rewardAt.value = it.data }
    }

    suspend fun claim() {
        if (_claiming.value) return // double-tap guard; the backend cooldown is the real limit
        _claiming.value = true
        _message.value = null
        when (val r = creditRepo.claimReward()) {
            is ApiResult.Success -> {
                val d = r.data
                _rewardAt.value = d.nextAvailableAt
                _message.value = if (d.success == true) "+${d.creditsGranted ?: 0} credits added" else "Not available yet."
                telemetry?.rewardClaim(if (d.success == true) "ok" else "cooldown")
                load()
            }
            is ApiResult.Error -> { _message.value = r.message; telemetry?.rewardClaim("error") }
        }
        _claiming.value = false
    }
}

private fun reasonLabel(reason: String?) = when (reason) {
    "tts" -> "Text to speech"
    "clone" -> "Voice clone"
    "reward_ad" -> "Free reward"
    "refund" -> "Refund (failed job)"
    "purchase" -> "Purchase"
    else -> reason?.replaceFirstChar { it.uppercase() } ?: "Credits"
}

@Composable
fun CreditsScreen(onGoPremium: () -> Unit) {
    val vm = koinInject<CreditsViewModel>()
    val profile by vm.profile.collectAsState()
    val history by vm.history.collectAsState()
    val rewardAt by vm.rewardAt.collectAsState()
    val message by vm.message.collectAsState()
    val error by vm.error.collectAsState()
    val claiming by vm.claiming.collectAsState()
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(0L) }
    LaunchedEffect(LocalReconnects.current) { vm.load() }
    LaunchedEffect(Unit) { while (true) { now = Clock.System.now().epochSeconds; delay(1000) } }

    val p = profile
    if (p == null) {
        error?.let { ErrorView(it) { scope.launch { vm.load() } } }
            ?: Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator() }
        return
    }
    val wait = if (now == 0L) 0 else secondsUntil(rewardAt, kotlinx.datetime.Instant.fromEpochSeconds(now))

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ScreenHeader("Credits", "Your balance and history")
        Spacer(Modifier.height(16.dp))

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(brandGradient).padding(20.dp)) {
            Text("Remaining", color = Color.White.copy(alpha = 0.85f))
            Text(if (p.premium) "Unlimited" else "${p.remainingCredits}", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Color.White)
            if (!p.premium) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (p.credits > 0) (p.usedCredits.toFloat() / p.credits).coerceIn(0f, 1f) else 0f },
                    color = Color.White, trackColor = Color.White.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("${p.usedCredits} used of ${p.credits}", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    p.resetDays?.let { Text("Resets every $it days", color = Color.White, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        if (!p.premium) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ColorSurface).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = ColorWarning)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Free credits", fontWeight = FontWeight.Bold)
                        Text("Claim free credits every few minutes.", color = ColorTextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
                PillButton(
                    when {
                        claiming -> "Claiming..."
                        wait > 0 -> "Available in ${formatClock(wait)}"
                        else -> "Get free credits"
                    },
                    { scope.launch { vm.claim() } },
                    enabled = !claiming && wait == 0L,
                    container = ColorWarning,
                    content = Color.Black,
                )
                message?.let {
                    Text(it, color = if (it.startsWith("+")) ColorSuccess else ColorError, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            PillButton("Go Premium for unlimited", onGoPremium)
            Spacer(Modifier.height(20.dp))
        }

        Text("History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) Text("No credit activity yet.", color = ColorTextSecondary)
        val nowInstant = if (now == 0L) Clock.System.now() else kotlinx.datetime.Instant.fromEpochSeconds(now)
        history.forEach { t ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(ColorSurface).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(reasonLabel(t.reason), fontWeight = FontWeight.SemiBold)
                    Text(relativeTime(t.createdAt, nowInstant), color = ColorTextSecondary, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    (if (t.delta > 0) "+" else "") + t.delta,
                    fontWeight = FontWeight.Bold,
                    color = if (t.delta > 0) ColorSuccess else ColorTextSecondary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ColorSurfaceAlt).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.size(24.dp))
    }
}
