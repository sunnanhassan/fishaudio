package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.SupabaseConfig
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.data.remote.models.AuthUser
import com.voicecloner.celebritycloner.platform.KeyValueStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class MemoryStore : KeyValueStore {
    val map = mutableMapOf<String, String>()
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
}

fun MockRequestHandleScope.jsonReply(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

/** ApiClient over a mock engine, already signed in as user "u1". */
fun testApi(requests: MutableList<HttpRequestData> = mutableListOf(), handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): ApiClient {
    val sessions = SessionManager().apply { update(AuthSession(accessToken = "t", refreshToken = "r", user = AuthUser("u1"))) }
    val client = HttpClient(MockEngine { req -> requests += req; handler(req) }) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }
    return ApiClient(client, SupabaseConfig("http://test", "anon"), sessions)
}

val HttpRequestData.path: String get() = url.encodedPath
