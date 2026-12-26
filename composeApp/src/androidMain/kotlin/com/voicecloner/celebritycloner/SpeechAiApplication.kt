package com.voicecloner.celebritycloner

import android.app.Application
import com.voicecloner.celebritycloner.di.initKoin
import org.koin.android.ext.koin.androidContext

class SpeechAiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@SpeechAiApplication) }
    }
}
