package com.voicecloner.celebritycloner

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.voicecloner.celebritycloner.domain.TtsDraft
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.platform.NetworkMonitor
import com.voicecloner.celebritycloner.platform.PlatformBackHandler
import com.voicecloner.celebritycloner.ui.components.LocalReconnects
import com.voicecloner.celebritycloner.ui.components.OfflineBanner
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.voicecloner.celebritycloner.ui.navigation.Navigator
import com.voicecloner.celebritycloner.ui.navigation.Route
import com.voicecloner.celebritycloner.ui.navigation.isTab
import androidx.compose.runtime.remember
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingScreen
import com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingViewModel
import com.voicecloner.celebritycloner.ui.screens.CloneScreen
import com.voicecloner.celebritycloner.ui.screens.ConfigHost
import com.voicecloner.celebritycloner.ui.screens.CreditsScreen
import com.voicecloner.celebritycloner.ui.screens.HomeScreen
import com.voicecloner.celebritycloner.ui.screens.LibraryScreen
import com.voicecloner.celebritycloner.ui.screens.PaywallScreen
import com.voicecloner.celebritycloner.ui.screens.SettingsScreen
import com.voicecloner.celebritycloner.ui.screens.SplashScreen
import com.voicecloner.celebritycloner.ui.screens.ToolsScreen
import com.voicecloner.celebritycloner.ui.screens.TtsScreen
import com.voicecloner.celebritycloner.ui.screens.VoiceDetailScreen
import com.voicecloner.celebritycloner.ui.screens.VoiceListScreen
import com.voicecloner.celebritycloner.ui.theme.AppTheme
import org.koin.compose.koinInject

@Composable
fun App(onExit: () -> Unit = {}) {
    // Surface supplies the default (white) content color to every screen.
    AppTheme { Surface(color = MaterialTheme.colorScheme.background) {
        val navigator = koinInject<Navigator>()
        val backStack by navigator.backStack.collectAsState()
        val route = backStack.last()

        ConfigHost()

        when (route) {
            is Route.Splash -> SplashScreen(onDone = navigator::resetTo)
            is Route.Onboarding -> {
                val authRepo = koinInject<AuthRepository>()
                val jobRepo = koinInject<JobRepository>()
                val telemetry = koinInject<Telemetry>()
                val vm = remember {
                    lateinit var created: OnboardingViewModel
                    created = OnboardingViewModel(
                        synthesize = { text -> (jobRepo.tts(text, null) as? ApiResult.Success)?.data?.audioUrl },
                        onFinished = {
                            telemetry.onboardingComplete(created.state.value.goalId, created.state.value.planId)
                            authRepo.hasOnboarded = true
                            navigator.resetTo(Route.Home)
                        },
                    )
                    created
                }
                val step by vm.state.collectAsState()
                LaunchedEffect(step.step) {
                    telemetry.onboardingStep(step.step.name.lowercase())
                    if (step.step == com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingStep.Paywall) telemetry.paywallView("onboarding")
                }
                LaunchedEffect(step.planId) { if (step.step == com.voicecloner.celebritycloner.ui.screens.onboarding.OnboardingStep.Paywall) telemetry.planSelect(step.planId, "onboarding") }
                OnboardingScreen(vm, onExitApp = onExit)
            }
            else -> MainScaffold(navigator = navigator, route = route, stackSize = backStack.size, onExit = onExit)
        }
    } }
}

private data class Tab(val route: Route, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Route.Home, "Home", Icons.Filled.Home),
    Tab(Route.VoiceList, "Voices", Icons.Filled.Star),
    Tab(Route.Tts, "TTS", Icons.Filled.RecordVoiceOver),
    Tab(Route.Tools, "Tools", Icons.Filled.GridView),
    Tab(Route.Library, "Library", Icons.Filled.LibraryMusic),
)

@Composable
private fun MainScaffold(navigator: Navigator, route: Route, stackSize: Int, onExit: () -> Unit) {
    // Pushed screen: pop. Other tab: go Home. Home: leave the app.
    PlatformBackHandler {
        when {
            stackSize > 1 -> navigator.pop()
            route != Route.Home -> navigator.resetTo(Route.Home)
            else -> onExit()
        }
    }

    val draft = koinInject<TtsDraft>()
    val network = koinInject<NetworkMonitor>()
    val online by network.isOnline.collectAsState()
    var reconnects by remember { mutableIntStateOf(0) }
    var wasOnline by remember { mutableStateOf(online) }
    LaunchedEffect(online) {
        if (online && !wasOnline) reconnects++
        wasOnline = online
    }

    Scaffold(
        topBar = {
            if (!route.isTab) {
                Surface {
                    Row(Modifier.fillMaxWidth().statusBarsPadding()) {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (route.isTab) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { navigator.go(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
          OfflineBanner(visible = !online)
          CompositionLocalProvider(LocalReconnects provides reconnects) {
            when (route) {
                is Route.Home -> HomeScreen(onNavigate = navigator::go)
                is Route.VoiceList -> VoiceListScreen(onOpenVoice = navigator::navigate)
                is Route.VoiceDetail -> VoiceDetailScreen(route.voiceId, route.name, onUseVoice = { id -> draft.pendingVoiceId = id; navigator.go(Route.Tts) })
                is Route.Tts -> TtsScreen(onGetCredits = { navigator.navigate(Route.Credits) }, onGoPremium = { navigator.navigate(Route.Paywall) })
                is Route.Tools -> ToolsScreen()
                is Route.Clone -> CloneScreen(
                    onGetCredits = { navigator.navigate(Route.Credits) },
                    onUseVoice = { id -> draft.pendingVoiceId = id; navigator.go(Route.Tts) },
                )
                is Route.Library -> LibraryScreen()
                is Route.Credits -> CreditsScreen(onGoPremium = { navigator.navigate(Route.Paywall) })
                is Route.Paywall -> {
                    val telemetry = koinInject<Telemetry>()
                    LaunchedEffect(Unit) { telemetry.paywallView("settings") }
                    PaywallScreen()
                }
                is Route.Settings -> SettingsScreen(
                    onOpenCredits = { navigator.navigate(Route.Credits) },
                    onOpenPaywall = { navigator.navigate(Route.Paywall) },
                )
                else -> Unit
            }
          }
        }
    }
}
