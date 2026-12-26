package com.voicecloner.celebritycloner.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

data class AppConfig(val appName: String = "Speech AI")

val appModule: Module = module {
    single { AppConfig() }
}

fun initKoin(configure: KoinApplication.() -> Unit = {}) {
    startKoin {
        configure()
        modules(appModule)
    }
}
