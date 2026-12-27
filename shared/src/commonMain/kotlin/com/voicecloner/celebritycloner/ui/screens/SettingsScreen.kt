package com.voicecloner.celebritycloner.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import org.koin.compose.koinInject

@Composable
fun SettingsScreen(onLogout: () -> Unit, onOpenCredits: () -> Unit, onOpenPaywall: () -> Unit) {
    val authRepo = koinInject<AuthRepository>()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onOpenCredits, modifier = Modifier.fillMaxWidth()) { Text("Credits") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenPaywall, modifier = Modifier.fillMaxWidth()) { Text("Go Premium") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { /* open terms/privacy in Phase 4 */ }, modifier = Modifier.fillMaxWidth()) { Text("Terms & Privacy") }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { authRepo.logout(); onLogout() }, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
        Spacer(Modifier.height(8.dp))
        Text("Speech AI · v1.0.0", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
