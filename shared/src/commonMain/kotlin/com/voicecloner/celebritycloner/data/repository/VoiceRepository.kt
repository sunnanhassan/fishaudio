package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest
import com.voicecloner.celebritycloner.data.remote.models.TtsListRequest
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall

class VoiceRepository(private val api: ApiClient) {
    suspend fun celebrities(request: CelebrityListRequest = CelebrityListRequest()): ApiResult<List<Celebrity>> =
        apiCall { api.listVoices("celebrity", request) }

    suspend fun ttsVoices(request: TtsListRequest = TtsListRequest()): ApiResult<List<Celebrity>> =
        apiCall {
            api.listVoices(
                "tts",
                CelebrityListRequest(
                    search = request.search,
                    page = request.page,
                    pageSize = request.pageSize,
                ),
            )
        }
}
