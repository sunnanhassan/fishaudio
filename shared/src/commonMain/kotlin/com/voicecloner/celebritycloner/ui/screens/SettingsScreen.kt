package com.voicecloner.celebritycloner.ui.screens

import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material.icons.filled.Insights
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.voicecloner.celebritycloner.platform.Telemetry
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorSurface
import com.voicecloner.celebritycloner.ui.theme.ColorWarning
import org.koin.compose.koinInject

// TODO(release): replace with the real store listing and hosted legal pages before publishing.
private const val RATE_URL = "https://play.google.com/store/apps/details?id=com.voicecloner.celebritycloner"
private const val TERMS_URL = "https://example.com/terms"
private const val PRIVACY_URL = "https://example.com/privacy"
private const val CONTACT_URL = "mailto:support@example.com"

@Composable
fun SettingsScreen(onOpenCredits: () -> Unit, onOpenPaywall: () -> Unit) {
    val session = koinInject<SessionManager>()
    val vm = koinInject<CreditsViewModel>()
    val profile by vm.profile.collectAsState()
    val uri = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(LocalReconnects.current) { vm.load() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        if (profile?.premium == true) {
            SettingsRow(Icons.Filled.Star, "Premium active", "All features unlocked") {}
        } else {
            SettingsRow(Icons.Filled.Star, "Go Premium", "Unlock all features and remove limits", onClick = onOpenPaywall)
        }
        Spacer(Modifier.height(12.dp))

        profile?.let { p ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ColorWarning.copy(alpha = 0.16f))
                    .clickable(onClick = onOpenCredits).padding(16.dp),
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text("Usage limit", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${p.usedCredits} / ${p.credits}", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (p.credits > 0) (p.usedCredits.toFloat() / p.credits).coerceIn(0f, 1f) else 0f },
                    color = ColorWarning,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("${p.remainingCredits} credits remaining", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    p.resetDays?.let { Text("Resets in $it days", style = MaterialTheme.typography.bodySmall) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        SettingsRow(Icons.Filled.Star, "Rate app") { uri.openUri(RATE_URL) }
        SettingsRow(Icons.Filled.Palette, "App theme", "Dark") {}
        TelemetryRow()
        SettingsRow(Icons.Filled.Description, "Terms of use") { uri.openUri(TERMS_URL) }
        SettingsRow(Icons.Filled.Security, "Privacy policy") { uri.openUri(PRIVACY_URL) }
        SettingsRow(Icons.Filled.Email, "Contact us") { uri.openUri(CONTACT_URL) }
        SettingsRow(Icons.Filled.Fingerprint, "Copy ID", session.userId ?: "Not signed in", trailing = Icons.Filled.ContentCopy) {
            session.userId?.let { clipboard.setText(AnnotatedString(it)) }
        }

        Spacer(Modifier.height(24.dp))
        Text("Fish Audio – AI Voice Cloning · v1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Opt-out for analytics and crash reports; stored on the device. */
@Composable
private fun TelemetryRow() {
    val telemetry = koinInject<Telemetry>()
    var on by remember { mutableStateOf(telemetry.enabled) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(ColorSurface)
            .toggleable(value = on, role = Role.Switch, onValueChange = { on = it; telemetry.enabled = it }).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Insights, contentDescription = null, tint = ColorPrimary)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text("Share usage and crash reports", style = MaterialTheme.typography.titleMedium)
            Text("Helps us fix bugs. Never includes your text or audio.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
        Switch(checked = on, onCheckedChange = null)
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(ColorSurface)
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ColorPrimary)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
        Icon(trailing, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

