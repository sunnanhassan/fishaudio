package com.voicecloner.celebritycloner

import com.voicecloner.celebritycloner.data.remote.APP_CHECK_HEADER
import com.voicecloner.celebritycloner.data.remote.SessionManager
import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.data.remote.models.AuthUser
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall
import com.voicecloner.celebritycloner.platform.PushRegistrar
import com.voicecloner.celebritycloner.platform.Telemetry
import com.voicecloner.celebritycloner.platform.TelemetrySink
import com.voicecloner.celebritycloner.platform.lengthBucket
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class M4FirebaseTest {
    private class FakeSink : TelemetrySink {
        val events = mutableListOf<Pair<String, Map<String, Any>>>()
        var enabled: Boolean? = null
        var lastUserId: String? = "unset"
        override fun log(name: String, params: Map<String, Any>) { events += name to params }
        override fun setUserId(id: String?) { lastUserId = id }
        override fun setEnabled(enabled: Boolean) { this.enabled = enabled }
    }

    // ---------------- Telemetry ----------------
    @Test fun enabledByDefaultAndAppliedToSink() {
        val sink = FakeSink()
        val t = Telemetry(sink, MemoryStore())
        assertTrue(t.enabled); assertEquals(true, sink.enabled)
        t.ttsGenerate(120, 1.5f, "mp3", "ok")
        assertEquals("tts_generate", sink.events.single().first)
        assertEquals(mapOf("length" to "51-200", "speed" to "1.5", "format" to "mp3", "result" to "ok"), sink.events.single().second)
    }

    @Test fun optOutStopsEventsAndPersists() {
        val sink = FakeSink(); val store = MemoryStore()
        Telemetry(sink, store).apply { enabled = false; cloneStart(12) }
        assertTrue(sink.events.isEmpty()); assertEquals(false, sink.enabled)
        // A new instance (next app launch) keeps the choice and tells the sink at startup.
        val sink2 = FakeSink()
        Telemetry(sink2, store).paywallView("settings")
        assertTrue(sink2.events.isEmpty()); assertEquals(false, sink2.enabled)
    }

    @Test fun optInAgainResumes() {
        val sink = FakeSink()
        val t = Telemetry(sink, MemoryStore()).apply { enabled = false; enabled = true }
        t.rewardClaim("ok")
        assertEquals(1, sink.events.size); assertEquals(true, sink.enabled)
    }

    @Test fun eventsNeverCarryUserText() {
        val sink = FakeSink()
        Telemetry(sink, MemoryStore()).apply {
            ttsGenerate(999, 1f, "wav", "error")
            onboardingComplete(null, "yearly")
        }
        val values = sink.events.flatMap { it.second.values }.map { it.toString() }
        assertEquals(listOf("501-1000", "1.0", "wav", "error", "none", "yearly"), values)
    }

    @Test fun lengthBuckets() {
        assertEquals("1-50", lengthBucket(0)); assertEquals("1-50", lengthBucket(50))
        assertEquals("51-200", lengthBucket(51)); assertEquals("201-500", lengthBucket(500))
        assertEquals("501-1000", lengthBucket(1000))
    }

    // ---------------- Push registration ----------------
    private fun signedIn(user: String? = "u1") = SessionManager().apply {
        if (user != null) update(AuthSession(accessToken = "t", refreshToken = "r", user = AuthUser(user)))
    }

    @Test fun registersOncePerUserAndToken() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val api = testApi(requests) { jsonReply("", HttpStatusCode.Created) }
        val store = MemoryStore()
        val reg = PushRegistrar(api, signedIn(), store) { "tok-1" }
        assertTrue(reg.register()); assertTrue(reg.register())
        assertEquals(1, requests.count { it.path.endsWith("/push_tokens") })
        assertEquals("token", requests.single().url.parameters["on_conflict"])
        // Rotated token is sent again.
        assertTrue(reg.register("tok-2"))
        assertEquals(2, requests.size)
    }

    @Test fun failedRegistrationIsRetriedLater() = runTest {
        var fail = true
        val requests = mutableListOf<HttpRequestData>()
        val api = testApi(requests) { if (fail) jsonReply("""{"message":"boom"}""", HttpStatusCode.InternalServerError) else jsonReply("", HttpStatusCode.Created) }
        val reg = PushRegistrar(api, signedIn(), MemoryStore()) { "tok" }
        assertFalse(reg.register())
        fail = false
        assertTrue(reg.register())
        assertEquals(2, requests.size)
    }

    @Test fun noTokenOrNoUserSendsNothing() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val api = testApi(requests) { jsonReply("") }
        assertFalse(PushRegistrar(api, signedIn(), MemoryStore()) { null }.register())
        assertFalse(PushRegistrar(api, signedIn(user = null), MemoryStore()) { "tok" }.register())
        assertTrue(requests.isEmpty())
    }

    // ---------------- App Check header ----------------
    @Test fun appCheckTokenSentOnlyToEdgeFunctions() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val api = testApi(requests) { jsonReply(if (it.path.endsWith("/calculate-cost")) """{"creditCost":1}""" else "[]") }
        api.appCheckTokenProvider = { "ac-token" }
        api.calculateCost(10)
        api.listJobs()
        assertEquals("ac-token", requests.first { it.path.endsWith("/calculate-cost") }.headers[APP_CHECK_HEADER])
        assertNull(requests.first { it.path.endsWith("/jobs") }.headers[APP_CHECK_HEADER])
    }

    @Test fun missingAppCheckTokenOmitsHeader() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val api = testApi(requests) { jsonReply("""{"creditCost":1}""") }
        api.appCheckTokenProvider = { null }
        api.calculateCost(10)
        assertNull(requests.single().headers[APP_CHECK_HEADER])
    }

    @Test fun appCheckRejectionHasReadableMessage() = runTest {
        val api = testApi { jsonReply("""{"error":"app_check_failed","detail":"missing App Check token"}""", HttpStatusCode.Forbidden) }
        val r = apiCall { api.calculateCost(10) }
        assertIs<ApiResult.Error>(r)
        assertEquals(403, r.status)
        assertTrue(r.message.contains("verified"))
    }
}
