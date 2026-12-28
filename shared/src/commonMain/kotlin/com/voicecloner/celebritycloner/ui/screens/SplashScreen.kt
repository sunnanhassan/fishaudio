package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.ui.components.ErrorView
import com.voicecloner.celebritycloner.ui.components.onboarding.Waveform
import com.voicecloner.celebritycloner.ui.navigation.Route
import org.koin.compose.koinInject
import com.voicecloner.celebritycloner.platform.PushRegistrar
import com.voicecloner.celebritycloner.platform.Telemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onDone: (Route) -> Unit) {
    val authRepo = koinInject<AuthRepository>()
    val telemetry = koinInject<Telemetry>()
    val push = koinInject<PushRegistrar>()
    val appScope = koinInject<CoroutineScope>()
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        error = null
        when (val r = authRepo.ensureSession()) {
            is ApiResult.Success -> {
                telemetry.setUserId(r.data.user?.id)
                appScope.launch { push.register() } // background; never delays the app
                onDone(if (authRepo.hasOnboarded) Route.Home else Route.Onboarding)
            }
            is ApiResult.Error -> error = r.message
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val e = error
        if (e == null) Waveform() else ErrorView("Can't reach the server. Check your connection. ($e)") { attempt++ }
    }
}
