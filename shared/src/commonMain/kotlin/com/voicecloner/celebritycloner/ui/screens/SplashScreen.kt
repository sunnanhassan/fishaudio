package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.ui.navigation.Route
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

@Composable
fun SplashScreen(onDone: (Route) -> Unit) {
    val authRepo = koinInject<AuthRepository>()
    LaunchedEffect(Unit) {
        delay(400)
        onDone(if (authRepo.isLoggedIn) Route.Home else Route.Onboarding)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Speech AI", style = MaterialTheme.typography.displayLarge)
    }
}
