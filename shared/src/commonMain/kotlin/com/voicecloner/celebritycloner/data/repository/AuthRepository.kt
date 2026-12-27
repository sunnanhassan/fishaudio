package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import com.voicecloner.celebritycloner.platform.KeyValueStore

private const val KEY_REFRESH = "refresh_token"
private const val KEY_ONBOARDED = "onboarding_done"

/**
 * No login screen: every install gets an anonymous Supabase user.
 * The refresh token is persisted so credits and library survive app restarts.
 */
class AuthRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager,
    private val store: KeyValueStore,
) {
    var hasOnboarded: Boolean
        get() = store.get(KEY_ONBOARDED) == "1"
        set(value) = store.put(KEY_ONBOARDED, if (value) "1" else null)

    // shortcut: access tokens last 1 hour and are only refreshed at launch; add refresh-on-401 for long sessions.
    suspend fun ensureSession(): ApiResult<AuthSession> = apiCall {
        sessionManager.session.value ?: run {
            val saved = store.get(KEY_REFRESH)
            val restored = saved?.let { runCatching { api.refreshSession(it) }.getOrNull() }
            // A missing or revoked refresh token means a new anonymous user (old credits are lost).
            (restored ?: api.signInAnonymously()).also(::save)
        }
    }

    private fun save(session: AuthSession) {
        sessionManager.update(session)
        session.refreshToken?.let { store.put(KEY_REFRESH, it) }
    }
}
