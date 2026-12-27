package com.voicecloner.celebritycloner.ui.navigation

sealed interface Route {
    data object Splash : Route
    data object Onboarding : Route
    data object Auth : Route
    data object Home : Route
    data object VoiceList : Route
    data class VoiceDetail(val voiceId: Long, val name: String) : Route
    data object Tts : Route
    data object Clone : Route
    data object Library : Route
    data object Credits : Route
    data object Paywall : Route
    data object Settings : Route
}
