package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.ApiException
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import com.voicecloner.celebritycloner.platform.KeyValueStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
    private val refreshLock = Mutex()

    init {
        api.onUnauthorized = ::recoverFrom401
    }

    var hasOnboarded: Boolean
        get() = store.get(KEY_ONBOARDED) == "1"
        set(value) = store.put(KEY_ONBOARDED, if (value) "1" else null)

    suspend fun ensureSession(): ApiResult<AuthSession> = apiCall {
        sessionManager.session.value ?: obtainSession(store.get(KEY_REFRESH))
    }

    /** Several calls can 401 at once; the lock makes them share one refresh. */
    private suspend fun recoverFrom401(failedToken: String?): Boolean = refreshLock.withLock {
        if (sessionManager.accessToken != failedToken) return@withLock true // already refreshed by another call
        val refresh = sessionManager.session.value?.refreshToken ?: store.get(KEY_REFRESH)
        runCatching { obtainSession(refresh) }.isSuccess
    }

    /**
     * Refresh the saved session. Only a rejected refresh token (4xx) creates a new anonymous user,
     * which loses the old credits; network and server errors are rethrown so the user can retry.
     */
    private suspend fun obtainSession(refreshToken: String?): AuthSession {
        val restored = refreshToken?.let {
            try {
                api.refreshSession(it)
            } catch (e: ApiException) {
                if (e.status in 400..499) null else throw e
            }
        }
        return (restored ?: api.signInAnonymously()).also(::save)
    }

    private fun save(session: AuthSession) {
        sessionManager.update(session)
        session.refreshToken?.let { store.put(KEY_REFRESH, it) }
    }
}
