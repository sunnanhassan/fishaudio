package com.voicecloner.celebritycloner.data.remote

import com.voicecloner.celebritycloner.data.remote.models.AuthSession
import com.voicecloner.celebritycloner.data.remote.models.BaseConfig
import com.voicecloner.celebritycloner.data.remote.models.CalculateCostRequest
import com.voicecloner.celebritycloner.data.remote.models.CalculateCostResponse
import com.voicecloner.celebritycloner.data.remote.models.Celebrity
import com.voicecloner.celebritycloner.data.remote.models.CelebrityListRequest
import com.voicecloner.celebritycloner.data.remote.models.CloneRequest
import com.voicecloner.celebritycloner.data.remote.models.CloneResponse
import com.voicecloner.celebritycloner.data.remote.models.GeneralErrorResponse
import com.voicecloner.celebritycloner.data.remote.models.JobModel
import com.voicecloner.celebritycloner.data.remote.models.Profile
import com.voicecloner.celebritycloner.data.remote.models.RewardAdClaimResponse
import com.voicecloner.celebritycloner.data.remote.models.SyncPremiumRequest
import com.voicecloner.celebritycloner.data.remote.models.SyncPremiumResponse
import com.voicecloner.celebritycloner.data.remote.models.TtsResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.HttpHeaders
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import com.voicecloner.celebritycloner.data.remote.models.CreditTransaction
import com.voicecloner.celebritycloner.data.remote.models.RewardClaimRow
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

const val APP_CHECK_HEADER = "X-Firebase-AppCheck"

suspend inline fun <reified T> HttpResponse.decode(): T {
    if (status.value !in 200..299) {
        val err = runCatching { body<GeneralErrorResponse>() }.getOrNull()
        if (err?.error == "app_check_failed") {
            throw ApiException(status.value, "This copy of the app couldn't be verified. Install it from Google Play and try again.")
        }
        throw ApiException(status.value, err?.error ?: err?.msg ?: err?.message ?: err?.detail ?: err?.errorDescription ?: "HTTP ${status.value}")
    }
    return body()
}

class ApiClient(
    private val client: HttpClient,
    private val config: SupabaseConfig,
    private val session: SessionManager,
) {
    private val rest = "${config.baseUrl}/rest/v1"
    private val auth = "${config.baseUrl}/auth/v1"
    private val functions = "${config.baseUrl}/functions/v1"

    /**
     * Called on a 401 with the token that failed. Returns true when a fresh session is in place.
     * Set by AuthRepository (it owns refresh logic; this avoids a circular dependency).
     */
    var onUnauthorized: (suspend (failedToken: String?) -> Boolean)? = null

    /** Supplies the Firebase App Check token; null token or provider means the header is omitted. */
    var appCheckTokenProvider: (suspend () -> String?)? = null

    init {
        // Expired access token: refresh once and replay the request. The replay's result is returned
        // as-is, so a second 401 surfaces as an error instead of looping. Auth endpoints are skipped.
        client.plugin(HttpSend).intercept { request ->
            // Edge Functions check App Check (when enforced) so only this app can spend credits.
            if (request.url.buildString().startsWith(functions)) {
                appCheckTokenProvider?.invoke()?.let { request.headers[APP_CHECK_HEADER] = it }
            }
            val call = execute(request)
            val recover = onUnauthorized
            if (call.response.status.value != 401 || recover == null || request.url.buildString().startsWith(auth)) {
                return@intercept call
            }
            val failed = request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
            if (!recover(failed)) return@intercept call
            session.accessToken?.let { request.headers[HttpHeaders.Authorization] = "Bearer $it" }
            execute(request)
        }
    }

    private fun HttpRequestBuilder.headers(json: Boolean = true) {
        header("apikey", config.anonKey)
        session.accessToken?.let { header("Authorization", "Bearer $it") }
        if (json) contentType(ContentType.Application.Json)
    }

    // ---- Auth (GoTrue REST) ----
    // No email/password: GoTrue creates an anonymous user (needs enable_anonymous_sign_ins).
    suspend fun signInAnonymously(): AuthSession =
        client.post("$auth/signup") {
            header("apikey", config.anonKey)
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject {})
        }.decode()

    suspend fun refreshSession(refreshToken: String): AuthSession =
        client.post("$auth/token?grant_type=refresh_token") {
            header("apikey", config.anonKey)
            contentType(ContentType.Application.Json)
            setBody(mapOf("refresh_token" to refreshToken))
        }.decode()

    // ---- Reads (PostgREST) ----
    suspend fun listVoices(type: String, request: CelebrityListRequest = CelebrityListRequest()): List<Celebrity> {
        val pageSize = request.pageSize ?: 50
        val page = request.page ?: 1
        return client.get("$rest/voices") {
            headers(json = false)
            parameter("select", "*")
            parameter("type", "eq.$type")
            request.category?.let { parameter("category", "eq.$it") }
            request.search?.takeIf { it.isNotBlank() }?.let { parameter("searchable_text", "ilike.*$it*") }
            parameter("limit", pageSize.toString())
            parameter("offset", ((page - 1) * pageSize).toString())
        }.decode()
    }

    suspend fun getJob(jobId: String): JobModel? =
        client.get("$rest/jobs") {
            headers(json = false)
            parameter("select", "*")
            parameter("id", "eq.$jobId")
            parameter("limit", "1")
        }.decode<List<JobModel>>().firstOrNull()

    suspend fun listJobs(): List<JobModel> =
        client.get("$rest/jobs") {
            headers(json = false)
            parameter("select", "*")
            parameter("order", "created_at.desc")
            parameter("limit", "50")
        }.decode()

    suspend fun getVoice(id: Long): Celebrity? =
        client.get("$rest/voices") {
            headers(json = false)
            parameter("select", "*")
            parameter("id", "eq.$id")
            parameter("limit", "1")
        }.decode<List<Celebrity>>().firstOrNull()

    suspend fun renameJob(id: String, title: String) {
        client.patch("$rest/jobs") {
            headers()
            parameter("id", "eq.$id")
            setBody(buildJsonObject { put("title", title) })
        }.decode<Unit>()
    }

    suspend fun deleteJob(id: String) {
        client.delete("$rest/jobs") {
            headers(json = false)
            parameter("id", "eq.$id")
        }.decode<Unit>()
    }

    suspend fun listTransactions(): List<CreditTransaction> =
        client.get("$rest/credit_transactions") {
            headers(json = false)
            parameter("select", "id,delta,reason,created_at")
            parameter("order", "created_at.desc")
            parameter("limit", "30")
        }.decode()

    /** Latest reward claim, used to show the remaining cooldown when the Credits screen opens. */
    suspend fun lastRewardClaim(): RewardClaimRow? =
        client.get("$rest/reward_ad_claims") {
            headers(json = false)
            parameter("select", "next_available_at")
            parameter("order", "created_at.desc")
            parameter("limit", "1")
        }.decode<List<RewardClaimRow>>().firstOrNull()

    /** Raw bytes of a generated audio file (for download and share). */
    suspend fun downloadBytes(url: String): ByteArray {
        val response = client.get(url)
        if (response.status.value !in 200..299) throw ApiException(response.status.value, "Download failed (HTTP ${response.status.value})")
        return response.body()
    }

    /** Upserts this device's push token for the signed-in user (RLS: own rows only). */
    suspend fun registerPushToken(token: String, platform: String = "android") {
        client.post("$rest/push_tokens") {
            headers()
            parameter("on_conflict", "token")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            setBody(buildJsonObject {
                put("token", token)
                put("user_id", session.userId)
                put("platform", platform)
            })
        }.decode<Unit>()
    }

    suspend fun getProfile(): Profile? =
        client.get("$rest/profiles") {
            headers(json = false)
            parameter("select", "*")
            parameter("id", "eq.${session.userId}")
            parameter("limit", "1")
        }.decode<List<Profile>>().firstOrNull()

    // ---- Edge Functions ----
    suspend fun calculateCost(characterCount: Int): CalculateCostResponse =
        client.post("$functions/calculate-cost") {
            headers()
            setBody(CalculateCostRequest(characterCount))
        }.decode()

    suspend fun tts(text: String, voiceId: Long?, title: String? = null, speed: Float = 1f, format: String = "mp3"): TtsResponse =
        client.post("$functions/tts") {
            headers()
            setBody(
                buildJsonObject {
                    put("text", text)
                    voiceId?.let { put("voice_id", it) }
                    title?.takeIf { it.isNotBlank() }?.let { put("title", it) }
                    put("speed", speed)
                    put("format", format)
                },
            )
        }.decode()

    suspend fun clone(name: String, referenceAudioBase64: String): CloneResponse =
        client.post("$functions/clone") {
            headers()
            setBody(CloneRequest(name, referenceAudioBase64))
        }.decode()

    suspend fun rewardClaim(): RewardAdClaimResponse =
        client.post("$functions/reward-claim") {
            headers()
            setBody(buildJsonObject {})
        }.decode()

    suspend fun syncPremium(rcAppUserId: String?): SyncPremiumResponse =
        client.post("$functions/sync-premium") {
            headers()
            setBody(SyncPremiumRequest(rcAppUserId))
        }.decode()

    suspend fun getConfig(key: String): BaseConfig =
        client.get("$functions/config") {
            headers(json = false)
            parameter("key", key)
        }.decode()
}
