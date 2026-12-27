package com.voicecloner.celebritycloner.data.remote

import com.voicecloner.celebritycloner.data.remote.models.JobModel
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.header
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Streams live updates for the signed-in user's jobs via Supabase Realtime
 * (replaces the original app's SocketManager). NOTE: needs live verification
 * against a running stack; the job repository also exposes polling as a fallback.
 */
class RealtimeClient(
    private val client: HttpClient,
    private val config: SupabaseConfig,
    private val session: SessionManager,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun jobUpdates(): Flow<JobModel> = callbackFlow {
        val uid = session.userId ?: return@callbackFlow
        val wsUrl = config.baseUrl
            .replace("http://", "ws://")
            .replace("https://", "wss://") +
            "/realtime/v1/websocket?apikey=${config.anonKey}&vsn=1.0.0"

        client.webSocket(
            urlString = wsUrl,
            request = { session.accessToken?.let { header("Authorization", "Bearer $it") } },
        ) {
            val join = """{"topic":"realtime:public:jobs","event":"phx_join","payload":{"config":{"postgres_changes":[{"event":"*","schema":"public","table":"jobs","filter":"user_id=eq.$uid"}]}},"ref":"1"}"""
            send(Frame.Text(join))

            for (frame in incoming) {
                if (frame !is Frame.Text) continue
                val obj = runCatching { json.parseToJsonElement(frame.readText()).jsonObject }.getOrNull() ?: continue
                if (obj["event"]?.jsonPrimitive?.contentOrNull != "postgres_changes") continue
                val record = obj["payload"]?.jsonObject?.get("data")?.jsonObject?.get("record")
                val job = record?.let { runCatching { json.decodeFromJsonElement<JobModel>(it) }.getOrNull() }
                if (job != null) trySend(job)
            }
        }
        awaitClose { }
    }.flowOn(Dispatchers.Default)
}
