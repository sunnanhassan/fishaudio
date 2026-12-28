package com.voicecloner.celebritycloner

import android.app.Application
import com.voicecloner.celebritycloner.di.initKoin
import com.voicecloner.celebritycloner.platform.AppContextHolder
import com.voicecloner.celebritycloner.platform.createNotificationChannels
import com.voicecloner.celebritycloner.platform.installFirebase
import org.koin.android.ext.koin.androidContext

class SpeechAiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContextHolder.context = applicationContext
        installFirebase() // before Koin, so App Check is ready for the first request
        createNotificationChannels(this)
        initKoin { androidContext(this@SpeechAiApplication) }
    }
}
