package com.voicecloner.celebritycloner

import android.app.Application
import com.voicecloner.celebritycloner.di.initKoin
import com.voicecloner.celebritycloner.platform.AppContextHolder
import org.koin.android.ext.koin.androidContext

class SpeechAiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContextHolder.context = applicationContext
        initKoin { androidContext(this@SpeechAiApplication) }
    }
}
