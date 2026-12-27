package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.models.CloneResponse
import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.data.remote.models.TtsResponse
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall

class JobRepository(private val api: ApiClient) {
    suspend fun getJob(jobId: String): ApiResult<JobModel?> = apiCall { api.getJob(jobId) }

    suspend fun listJobs(): ApiResult<List<JobModel>> = apiCall { api.listJobs() }

    suspend fun tts(text: String, voiceId: Long?): ApiResult<TtsResponse> =
        apiCall { api.tts(text, voiceId) }

    suspend fun clone(name: String, referenceAudioBase64: String): ApiResult<CloneResponse> =
        apiCall { api.clone(name, referenceAudioBase64) }
}
