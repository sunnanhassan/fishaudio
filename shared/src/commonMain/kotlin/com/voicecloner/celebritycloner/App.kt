package com.voicecloner.celebritycloner

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.voicecloner.celebritycloner.ui.navigation.Navigator
import com.voicecloner.celebritycloner.ui.navigation.Route
import com.voicecloner.celebritycloner.ui.screens.AuthScreen
import com.voicecloner.celebritycloner.ui.screens.CloneScreen
import com.voicecloner.celebritycloner.ui.screens.ConfigHost
import com.voicecloner.celebritycloner.ui.screens.CreditsScreen
import com.voicecloner.celebritycloner.ui.screens.HomeScreen
import com.voicecloner.celebritycloner.ui.screens.LibraryScreen
import com.voicecloner.celebritycloner.ui.screens.OnboardingScreen
import com.voicecloner.celebritycloner.ui.screens.PaywallScreen
import com.voicecloner.celebritycloner.ui.screens.SettingsScreen
import com.voicecloner.celebritycloner.ui.screens.SplashScreen
import com.voicecloner.celebritycloner.ui.screens.TtsScreen
import com.voicecloner.celebritycloner.ui.screens.VoiceDetailScreen
import com.voicecloner.celebritycloner.ui.screens.VoiceListScreen
import com.voicecloner.celebritycloner.ui.theme.AppTheme
import org.koin.compose.koinInject

@Composable
fun App() {
    AppTheme {
        val navigator = koinInject<Navigator>()
        val backStack by navigator.backStack.collectAsState()
        val route = backStack.last()

        ConfigHost()

        when (route) {
            is Route.Splash -> SplashScreen(onDone = navigator::resetTo)
            is Route.Onboarding -> OnboardingScreen(onSkip = { navigator.resetTo(Route.Auth) })
            is Route.Auth -> AuthScreen(onAuthed = { navigator.resetTo(Route.Home) })
            else -> MainScaffold(navigator = navigator, route = route)
        }
    }
}

@Composable
private fun MainScaffold(navigator: Navigator, route: Route) {
    val isTab = route is Route.Home || route is Route.VoiceList || route is Route.Settings

    Scaffold(
        topBar = {
            if (!isTab) {
                Surface {
                    Row(Modifier.fillMaxWidth()) {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (isTab) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route is Route.Home,
                        onClick = { navigator.resetTo(Route.Home) },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("Home") },
                    )
                    NavigationBarItem(
                        selected = route is Route.VoiceList,
                        onClick = { navigator.resetTo(Route.VoiceList) },
                        icon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                        label = { Text("Voices") },
                    )
                    NavigationBarItem(
                        selected = route is Route.Settings,
                        onClick = { navigator.resetTo(Route.Settings) },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                    )
                }
            }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        when (route) {
            is Route.Home -> HomeScreen(onNavigate = navigator::navigate)
            is Route.VoiceList -> VoiceListScreen(onOpenVoice = navigator::navigate)
            is Route.VoiceDetail -> VoiceDetailScreen(name = route.name, onUseVoice = { navigator.navigate(Route.Tts) })
            is Route.Tts -> TtsScreen()
            is Route.Clone -> CloneScreen()
            is Route.Library -> LibraryScreen()
            is Route.Credits -> CreditsScreen()
            is Route.Paywall -> PaywallScreen()
            is Route.Settings -> SettingsScreen(
                onLogout = { navigator.resetTo(Route.Onboarding) },
                onOpenCredits = { navigator.navigate(Route.Credits) },
                onOpenPaywall = { navigator.navigate(Route.Paywall) },
            )
            else -> Unit
        }
    }
}
