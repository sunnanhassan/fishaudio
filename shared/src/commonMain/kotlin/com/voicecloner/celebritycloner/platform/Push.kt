package com.voicecloner.celebritycloner.platform

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.SessionManager

/** The device's FCM token, or null when push isn't available (no Firebase config, no Play services). */
expect suspend fun currentPushToken(): String?

private const val KEY_REGISTERED = "push_registered" // "<userId>|<token>" last sent to the server

/**
 * Sends the push token to the backend once per user+token pair.
 * Called after sign-in and whenever FCM rotates the token.
 */
class PushRegistrar(
    private val api: ApiClient,
    private val session: SessionManager,
    private val store: KeyValueStore,
    private val tokenSource: suspend () -> String? = ::currentPushToken,
) {
    /** Returns true if the server now has this device's current token. */
    suspend fun register(token: String? = null): Boolean {
        val user = session.userId ?: return false
        val t = token ?: tokenSource() ?: return false
        val key = "$user|$t"
        if (store.get(KEY_REGISTERED) == key) return true
        // A failure is retried at the next launch or token rotation; push is never worth blocking the UI.
        return runCatching { api.registerPushToken(t) }
            .onSuccess { store.put(KEY_REGISTERED, key) }
            .isSuccess
    }
}
