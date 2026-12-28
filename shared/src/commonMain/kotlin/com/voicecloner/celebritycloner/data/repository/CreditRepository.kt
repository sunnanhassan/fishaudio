package com.voicecloner.celebritycloner.data.repository

import com.voicecloner.celebritycloner.data.remote.ApiClient
import com.voicecloner.celebritycloner.data.remote.models.CalculateCostResponse
import com.voicecloner.celebritycloner.data.remote.models.CreditTransaction
import com.voicecloner.celebritycloner.data.remote.models.Profile
import com.voicecloner.celebritycloner.data.remote.models.RewardAdClaimResponse
import com.voicecloner.celebritycloner.data.remote.models.SyncPremiumResponse
import com.voicecloner.celebritycloner.domain.ApiResult
import com.voicecloner.celebritycloner.domain.apiCall

class CreditRepository(private val api: ApiClient) {
    suspend fun balance(): ApiResult<Profile?> = apiCall { api.getProfile() }

    suspend fun calculateCost(characterCount: Int): ApiResult<CalculateCostResponse> =
        apiCall { api.calculateCost(characterCount) }

    suspend fun claimReward(): ApiResult<RewardAdClaimResponse> =
        apiCall { api.rewardClaim() }

    suspend fun transactions(): ApiResult<List<CreditTransaction>> = apiCall { api.listTransactions() }

    suspend fun rewardAvailableAt(): ApiResult<String?> = apiCall { api.lastRewardClaim()?.nextAvailableAt }

    suspend fun syncPremium(rcAppUserId: String?): ApiResult<SyncPremiumResponse> =
        apiCall { api.syncPremium(rcAppUserId) }
}
