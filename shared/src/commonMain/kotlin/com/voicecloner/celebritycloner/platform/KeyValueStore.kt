package com.voicecloner.celebritycloner.platform

/** Small persistent string store (SharedPreferences on Android). */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

expect fun createKeyValueStore(): KeyValueStore
