package com.voicecloner.celebritycloner.data.remote.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// =====================================================================
// Voice catalog (read from PostgREST `voices`, snake_case columns)
// =====================================================================

@Serializable
data class Celebrity(
    val id: Long? = null,
    val type: String? = null,
    val name: String? = null,
    val language: String? = null,
    val category: String? = null,
    val gender: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("sample_audio_path") val audioPath: String? = null,
    @SerialName("fish_model_id") val fishModelId: String? = null,
    @SerialName("sm_id") val smId: String? = null,
    val popularity: Int? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    @SerialName("searchable_text") val searchableText: String? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CelebrityListRequest(
    val category: String? = null,
    val page: Int? = null,
    val pageSize: Int? = null,
    val search: String? = null,
)

@Serializable
data class TtsListRequest(
    val includeInActive: Boolean? = null,
    val page: Int? = null,
    val pageSize: Int? = null,
    val search: String? = null,
)

// =====================================================================
// Jobs (read from PostgREST `jobs`) + function responses
// =====================================================================

@Serializable
data class JobModel(
    val id: String? = null,
    @SerialName("voice_id") val voiceId: Long? = null,
    val type: String? = null,
    val title: String? = null,
    val transcript: String? = null,
    val tags: List<String> = emptyList(),
    val status: String? = null,
    @SerialName("audio_url") val audioUrl: String? = null,
    val error: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

// Response from the `tts` Edge Function (camelCase).
@Serializable
data class TtsResponse(
    val jobId: String? = null,
    val message: String? = null,
    val audioUrl: String? = null,
)

// Response from the `clone` Edge Function (camelCase).
@Serializable
data class CloneResponse(
    val jobId: String? = null,
    val message: String? = null,
    val voiceId: Long? = null,
    val fishModelId: String? = null,
)

@Serializable
data class CloneRequest(
    val name: String,
    val referenceAudioBase64: String,
)

// =====================================================================
// Auth (Supabase GoTrue REST)
// =====================================================================

@Serializable
data class AuthSession(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    val user: AuthUser? = null,
)

@Serializable
data class AuthUser(
    val id: String,
    val email: String? = null,
)

// =====================================================================
// Credits / premium (read from PostgREST `profiles` + function responses)
// =====================================================================

@Serializable
data class Profile(
    val id: String? = null,
    val email: String? = null,
    val premium: Boolean = false,
    val credits: Int = 0,
    @SerialName("used_credits") val usedCredits: Int = 0,
    @SerialName("credit_limit") val creditLimit: Int = 0,
    @SerialName("reset_days") val resetDays: Int? = null,
    @SerialName("last_reset_at") val lastResetAt: String? = null,
    @SerialName("next_reset_at") val nextResetAt: String? = null,
    @SerialName("rc_app_user_id") val rcAppUserId: String? = null,
) {
    val remainingCredits: Int get() = credits - usedCredits
}

@Serializable
data class CreditTransaction(
    val id: Long? = null,
    val delta: Int = 0,
    val reason: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class RewardClaimRow(@SerialName("next_available_at") val nextAvailableAt: String? = null)

@Serializable
data class CalculateCostRequest(val characterCount: Int)

@Serializable
data class CalculateCostResponse(
    val characterCount: Int? = null,
    val creditCost: Int? = null,
)

@Serializable
data class RewardAdClaimResponse(
    val success: Boolean? = null,
    val eligible: Boolean? = null,
    val creditsGranted: Int? = null,
    val newBalance: Int? = null,
    val cooldownSeconds: Int? = null,
    val nextAvailableAt: String? = null,
)

@Serializable
data class SyncPremiumRequest(val rcAppUserId: String? = null)

@Serializable
data class SyncPremiumResponse(val isPremium: Boolean? = null)

// =====================================================================
// Remote config + generic responses
// =====================================================================

@Serializable
data class BaseConfig(
    val title: String? = null,
    val message: String? = null,
    val cancelable: Boolean? = null,
    val confirmText: String? = null,
    val dismissText: String? = null,
    val action: String? = null,
    val version: String? = null,
    val enabled: Boolean? = null,
)

@Serializable
data class GeneralResponse(val message: String? = null)

@Serializable
data class GeneralErrorResponse(
    val error: String? = null,
    val detail: String? = null,
    val msg: String? = null,
    val message: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
)
