package com.voicecloner.celebritycloner.di

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.RealtimeClient
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.SupabaseConfig
import com.voicecloner.celebritycloner.data.remote.createHttpClient
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.data.repository.ConfigRepository
import com.voicecloner.celebritycloner.data.repository.CreditRepository
import com.voicecloner.celebritycloner.data.repository.JobRepository
import com.voicecloner.celebritycloner.data.repository.VoiceRepository
import com.voicecloner.celebritycloner.platform.defaultSupabaseAnonKey
import com.voicecloner.celebritycloner.platform.defaultSupabaseBaseUrl
import com.voicecloner.celebritycloner.ui.navigation.Navigator
import com.voicecloner.celebritycloner.domain.TtsDraft
import com.voicecloner.celebritycloner.platform.createKeyValueStore
import com.voicecloner.celebritycloner.platform.createNetworkMonitor
import com.voicecloner.celebritycloner.platform.PushRegistrar
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.platform.appCheckToken
import com.voicecloner.celebritycloner.platform.createTelemetrySink
import com.voicecloner.celebritycloner.ui.screens.CreditsViewModel
import com.voicecloner.celebritycloner.ui.screens.HomeViewModel
import com.voicecloner.celebritycloner.ui.screens.LibraryViewModel
import com.voicecloner.celebritycloner.ui.screens.TtsViewModel
import com.voicecloner.celebritycloner.ui.screens.VoiceListViewModel
import com.voicecloner.celebritycloner.ui.screens.CloneViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

// Store listing title (Play limit: 30 chars). The launcher label is the short "Fish Audio".
data class AppConfig(val appName: String = "Fish Audio – AI Voice Cloning")

// Platform-specific defaults (Android emulator uses 10.0.2.2 to reach the host).
private fun defaultSupabaseConfig() = SupabaseConfig(
    baseUrl = defaultSupabaseBaseUrl,
    anonKey = defaultSupabaseAnonKey,
)

val appModule: Module = module {
    single { AppConfig() }
    single { defaultSupabaseConfig() }
    single { SessionManager() }
    single { createHttpClient() }
    single { ApiClient(get(), get(), get()).apply { appCheckTokenProvider = { appCheckToken() } } }
    single { RealtimeClient(get(), get(), get()) }
    single { createKeyValueStore() }
    single { createNetworkMonitor() }
    single { Telemetry(createTelemetrySink(), get()) }
    single { PushRegistrar(get(), get(), get()) }
    single { AuthRepository(get(), get(), get()) }
    single { VoiceRepository(get(), get()) }
    single { TtsDraft() }
    single { JobRepository(get()) }
    single { CreditRepository(get()) }
    single { ConfigRepository(get()) }

    single { Navigator() }
    factory { HomeViewModel(get()) }
    factory { VoiceListViewModel(get()) }
    // Outlives screens so paid jobs (TTS, clone) finish even if the user navigates away.
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { TtsViewModel(get(), get(), get(), get(), get(), get()) }
    single { CloneViewModel(get(), get(), telemetry = get()) }
    factory { LibraryViewModel(get()) }
    factory { CreditsViewModel(get(), get()) }
}

fun initKoin(configure: KoinApplication.() -> Unit = {}) {
    startKoin {
        configure()
        modules(appModule)
    }
}
