package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import kotlinx.coroutines.flow.StateFlow

class AuthRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager,
) {
    val currentSession: StateFlow<AuthSession?> get() = sessionManager.session
    val isLoggedIn: Boolean get() = sessionManager.isLoggedIn

    suspend fun login(email: String, password: String): ApiResult<AuthSession> = apiCall {
        api.login(email, password).also { sessionManager.update(it) }
    }

    suspend fun signUp(email: String, password: String): ApiResult<AuthSession> = apiCall {
        api.signUp(email, password).also { sessionManager.update(it) }
    }

    fun logout() = sessionManager.update(null)
}
