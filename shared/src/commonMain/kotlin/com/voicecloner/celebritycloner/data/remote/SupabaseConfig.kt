package com.voicecloner.celebritycloner.data.remote

import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SupabaseConfig(
    val baseUrl: String,
    val anonKey: String,
)

/** In-memory session holder. Persistent storage (DataStore) lands in Phase 3. */
class SessionManager {
    private val _session = MutableStateFlow<AuthSession?>(null)
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    val accessToken: String? get() = _session.value?.accessToken
    val userId: String? get() = _session.value?.user?.id
    val isLoggedIn: Boolean get() = accessToken != null

    fun update(value: AuthSession?) {
        _session.value = value
    }
}

class ApiException(val status: Int, message: String) : Exception(message)
