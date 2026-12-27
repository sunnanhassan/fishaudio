package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.models.BaseConfig
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall

class ConfigRepository(private val api: ApiClient) {
    suspend fun get(key: String): ApiResult<BaseConfig> = apiCall { api.getConfig(key) }
}
