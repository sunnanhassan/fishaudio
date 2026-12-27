package com.voicecloner.celebritycloner.domain

import com.voicecloner.celebritycloner.data.remote.ApiException

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val status: Int? = null) : ApiResult<Nothing>
}

suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> =
    try {
        ApiResult.Success(block())
    } catch (e: ApiException) {
        ApiResult.Error(e.message ?: "Request failed", e.status)
    } catch (e: Exception) {
        ApiResult.Error(e.message ?: "Request failed")
    }
