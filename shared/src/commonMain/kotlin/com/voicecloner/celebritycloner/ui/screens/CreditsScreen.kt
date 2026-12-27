package com.voicecloner.celebritycloner.ui.screens

import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.models.Profile
import com.voicecloner.celebritycloner.data.remote.models.RewardAdClaimResponse
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class CreditsViewModel(private val creditRepo: CreditRepository) {
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile: StateFlow<Profile?> = _profile
    private val _claim = MutableStateFlow<RewardAdClaimResponse?>(null)
    val claim: StateFlow<RewardAdClaimResponse?> = _claim
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    suspend fun load() {
        when (val r = creditRepo.balance()) {
            is ApiResult.Success -> _profile.value = r.data
            is ApiResult.Error -> _error.value = r.message
        }
    }

    suspend fun claim() {
        when (val r = creditRepo.claimReward()) {
            is ApiResult.Success -> { _claim.value = r.data; load() }
            is ApiResult.Error -> _error.value = r.message
        }
    }
}

@Composable
fun CreditsScreen() {
    val vm = koinInject<CreditsViewModel>()
    val profile by vm.profile.collectAsState()
    val claim by vm.claim.collectAsState()
    val error by vm.error.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(LocalReconnects.current) { vm.load() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Credits", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        profile?.let { p ->
            Text("Balance: ${p.remainingCredits} credits", style = MaterialTheme.typography.titleLarge)
            Text("Premium: ${if (p.premium) "Yes (unlimited)" else "No"}", style = MaterialTheme.typography.bodyLarge)
        } ?: Text("Loading balance…", style = MaterialTheme.typography.bodyLarge)
        claim?.let { Text("+${it.creditsGranted} credits granted!", color = MaterialTheme.colorScheme.primary) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { scope.launch { vm.claim() } }, modifier = Modifier.fillMaxWidth()) {
            Text("Watch ad for credits")
        }
    }
}
