package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest
import com.voicecloner.celebritycloner.data.remote.models.TtsListRequest
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import com.voicecloner.celebritycloner.platform.KeyValueStore
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private const val KEY_CATALOG = "voice_catalog_cache"

class VoiceRepository(private val api: ApiClient, private val store: KeyValueStore) {
    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(Celebrity.serializer())

    /**
     * Unfiltered first page is cached, so the catalog still shows offline.
     * Filtered or searched requests are never served from cache (results would be wrong).
     */
    suspend fun celebrities(request: CelebrityListRequest = CelebrityListRequest()): ApiResult<List<Celebrity>> {
        val cacheable = request.search.isNullOrBlank() && request.category == null && (request.page ?: 1) == 1
        val result = apiCall { api.listVoices("celebrity", request) }
        if (!cacheable) return result
        return when (result) {
            is ApiResult.Success -> result.also { store.put(KEY_CATALOG, json.encodeToString(listSerializer, it.data)) }
            is ApiResult.Error -> store.get(KEY_CATALOG)
                ?.let { runCatching { json.decodeFromString(listSerializer, it) }.getOrNull() }
                ?.let { ApiResult.Success(it) }
                ?: result
        }
    }

    suspend fun voice(id: Long): ApiResult<Celebrity?> = apiCall { api.getVoice(id) }

    /** TTS-type voices: the generic catalog voices plus the user's own clones (RLS filters). */
    suspend fun ttsVoices(request: TtsListRequest = TtsListRequest()): ApiResult<List<Celebrity>> =
        apiCall {
            api.listVoices(
                "tts",
                CelebrityListRequest(search = request.search, page = request.page, pageSize = request.pageSize),
            )
        }
}
