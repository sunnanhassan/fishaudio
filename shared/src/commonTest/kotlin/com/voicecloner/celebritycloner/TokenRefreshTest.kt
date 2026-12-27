package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.SupabaseConfig
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.data.remote.models.AuthUser
import com.voicecloner.celebritycloner.data.repository.AuthRepository
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import com.voicecloner.celebritycloner.platform.KeyValueStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TokenRefreshTest {
    private class MemoryStore : KeyValueStore {
        val map = mutableMapOf<String, String>()
        override fun get(key: String) = map[key]
        override fun put(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
    }

    private fun session(token: String, refresh: String, user: String = "u1") = """
        {"access_token":"$token","refresh_token":"$refresh","user":{"id":"$user"}}
    """.trimIndent()

    private val profileJson = """[{"id":"u1","credits":10}]"""

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private class Harness(handler: suspend MockRequestHandleScope.(HttpRequestData) -> io.ktor.client.request.HttpResponseData) {
        val requests = mutableListOf<HttpRequestData>()
        val store = MemoryStore().apply { put("refresh_token", "r-old") }
        val sessions = SessionManager().apply {
            update(AuthSession(accessToken = "t-old", refreshToken = "r-old", user = AuthUser("u1")))
        }
        private val client = HttpClient(MockEngine { req -> requests += req; handler(req) }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        val api = ApiClient(client, SupabaseConfig("http://test", "anon"), sessions)
        val auth = AuthRepository(api, sessions, store)
        fun count(path: String) = requests.count { it.url.encodedPath.endsWith(path) }
    }

    private val HttpRequestData.bearer get() = headers[HttpHeaders.Authorization]

    @Test fun expiredTokenIsRefreshedAndRequestReplayed() = runTest {
        val h = Harness { req ->
            when {
                req.url.encodedPath.endsWith("/token") -> json(session("t-new", "r-new"))
                req.bearer == "Bearer t-old" -> json("{}", HttpStatusCode.Unauthorized)
                else -> json(profileJson)
            }
        }
        val r = apiCall { h.api.getProfile() }
        assertIs<ApiResult.Success<*>>(r)
        assertEquals(1, h.count("/token"))
        assertEquals("Bearer t-new", h.requests.last().bearer)
        assertEquals("r-new", h.store.get("refresh_token"))
    }

    @Test fun rejectedRefreshTokenFallsBackToNewAnonymousUser() = runTest {
        val h = Harness { req ->
            when {
                req.url.encodedPath.endsWith("/token") -> json("""{"error":"invalid_grant"}""", HttpStatusCode.BadRequest)
                req.url.encodedPath.endsWith("/signup") -> json(session("t-anon", "r-anon", "u2"))
                req.bearer == "Bearer t-old" -> json("{}", HttpStatusCode.Unauthorized)
                else -> json(profileJson)
            }
        }
        assertIs<ApiResult.Success<*>>(apiCall { h.api.getProfile() })
        assertEquals(1, h.count("/signup"))
        assertEquals("u2", h.sessions.userId)
        assertEquals("r-anon", h.store.get("refresh_token"))
    }

    @Test fun serverErrorOnRefreshKeepsUserAndFails() = runTest {
        val h = Harness { req ->
            when {
                req.url.encodedPath.endsWith("/token") -> json("{}", HttpStatusCode.InternalServerError)
                else -> json("{}", HttpStatusCode.Unauthorized)
            }
        }
        val r = apiCall { h.api.getProfile() }
        assertIs<ApiResult.Error>(r)
        assertEquals(401, r.status)
        assertEquals(0, h.count("/signup")) // a flaky server must not wipe the user's account
        assertEquals("r-old", h.store.get("refresh_token"))
    }

    @Test fun secondUnauthorizedDoesNotLoop() = runTest {
        val h = Harness { req ->
            if (req.url.encodedPath.endsWith("/token")) json(session("t-new", "r-new"))
            else json("{}", HttpStatusCode.Unauthorized)
        }
        val r = apiCall { h.api.getProfile() }
        assertIs<ApiResult.Error>(r)
        assertEquals(2, h.count("/profiles")) // original + one replay
        assertEquals(1, h.count("/token"))
    }

    @Test fun authEndpointsAreNeverIntercepted() = runTest {
        val h = Harness { json("{}", HttpStatusCode.Unauthorized) }
        val r = h.auth.let { apiCall { h.api.signInAnonymously() } }
        assertIs<ApiResult.Error>(r)
        assertTrue(h.requests.size == 1)
    }
}
