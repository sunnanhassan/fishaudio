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
import com.voicecloner.celebritycloner.ui.navigation.Navigator
import com.voicecloner.celebritycloner.ui.screens.AuthViewModel
import com.voicecloner.celebritycloner.ui.screens.CreditsViewModel
import com.voicecloner.celebritycloner.ui.screens.HomeViewModel
import com.voicecloner.celebritycloner.ui.screens.LibraryViewModel
import com.voicecloner.celebritycloner.ui.screens.TtsViewModel
import com.voicecloner.celebritycloner.ui.screens.VoiceListViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

data class AppConfig(val appName: String = "Speech AI")

// Local dev defaults. Replace with your hosted project URL + publishable key, or read
// from BuildConfig in Phase 3. Android emulator must use http://10.0.2.2:54321 to reach
// the host's local stack.
private fun defaultSupabaseConfig() = SupabaseConfig(
    baseUrl = "http://127.0.0.1:54321",
    anonKey = "sb_publishable_ACJWlzQHlYj0kEguHvfOxg_3BJgxAaH",
)

val appModule: Module = module {
    single { AppConfig() }
    single { defaultSupabaseConfig() }
    single { SessionManager() }
    single { createHttpClient() }
    single { ApiClient(get(), get(), get()) }
    single { RealtimeClient(get(), get(), get()) }
    single { AuthRepository(get(), get()) }
    single { VoiceRepository(get()) }
    single { JobRepository(get()) }
    single { CreditRepository(get()) }
    single { ConfigRepository(get()) }

    single { Navigator() }
    factory { AuthViewModel(get()) }
    factory { HomeViewModel(get()) }
    factory { VoiceListViewModel(get()) }
    factory { TtsViewModel(get(), get(), get()) }
    factory { LibraryViewModel(get()) }
    factory { CreditsViewModel(get()) }
}

fun initKoin(configure: KoinApplication.() -> Unit = {}) {
    startKoin {
        configure()
        modules(appModule)
    }
}
