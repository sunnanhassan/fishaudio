package com.voicecloner.celebritycloner.platform

import android.content.Context

actual fun createKeyValueStore(): KeyValueStore {
    val prefs = AppContextHolder.context.getSharedPreferences("speech_ai", Context.MODE_PRIVATE)
    return object : KeyValueStore {
        override fun get(key: String): String? = prefs.getString(key, null)
        override fun put(key: String, value: String?) {
            prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
        }
    }
}
