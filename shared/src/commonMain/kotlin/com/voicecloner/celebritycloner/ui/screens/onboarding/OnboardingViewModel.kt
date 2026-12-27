package com.voicecloner.celebritycloner.ui.screens.onboarding

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

enum class OnboardingStep { Welcome, Goal, TryVoice, Synthesizing, Result, Paywall }

data class Goal(val id: String, val emoji: String, val title: String, val subtitle: String)
data class DemoVoice(val name: String, val tag: String)
data class Plan(val id: String, val title: String, val price: String, val note: String? = null, val badge: String? = null)

val goals = listOf(
    Goal("content", "🎬", "Videos & Content", "Shorts, Reels and YouTube voiceovers"),
    Goal("fun", "😂", "Fun & Memes", "Funny clips, voice notes and jokes"),
    Goal("pro", "🎙️", "Professional Narration", "Audiobooks, podcasts, ads and explainers"),
)

// Fictional personas only; no real-person likenesses.
val demoVoices = listOf(
    DemoVoice("Captain Viral", "Viral / Meme"),
    DemoVoice("Nova Tech", "Tech & Visionary"),
    DemoVoice("Morgan Echo", "Deep Narrator"),
)

// Placeholder prices until RevenueCat offerings are wired (phase 6).
val plans = listOf(
    Plan("yearly", "Yearly", "$39.99/yr", note = "Just $0.77 per week", badge = "BEST VALUE"),
    Plan("weekly", "Weekly", "$4.99/wk"),
    Plan("monthly", "Monthly", "$9.99/mo"),
)

const val DEFAULT_TEXT = "Welcome to my channel! Subscribe and hit the bell for more wild AI voices."
const val MAX_TEXT = 300

data class OnboardingState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val goalId: String? = null,
    val voiceIndex: Int = 0,
    val text: String = DEFAULT_TEXT,
    /** Cloud audio URL; null on Result means the preview plays with the device voice. */
    val audioUrl: String? = null,
    val planId: String = "yearly",
) {
    val canGenerate: Boolean get() = text.isNotBlank() && voiceIndex in demoVoices.indices
    val voice: DemoVoice get() = demoVoices[voiceIndex]

    /** 1..4 for the progress bar; 0 hides it. */
    val progressIndex: Int get() = when (step) {
        OnboardingStep.Goal -> 1
        OnboardingStep.TryVoice -> 2
        OnboardingStep.Synthesizing -> 3
        OnboardingStep.Result -> 4
        else -> 0
    }
}

/**
 * Step machine for the 6-step onboarding. [synthesize] returns an audio URL, or null when the cloud
 * call fails, so onboarding never dead-ends on a missing Fish Audio key or a network error.
 */
class OnboardingViewModel(
    private val synthesize: suspend (text: String) -> String?,
    private val onFinished: () -> Unit,
    private val minSynthMillis: Long = 2500,
) {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state

    fun start() = go(OnboardingStep.Goal)

    fun selectGoal(id: String) {
        _state.update { it.copy(goalId = id) }
        go(OnboardingStep.TryVoice)
    }

    fun selectVoice(index: Int) {
        if (index in demoVoices.indices) _state.update { it.copy(voiceIndex = index) }
    }

    fun updateText(value: String) = _state.update { it.copy(text = value.take(MAX_TEXT)) }

    suspend fun generate() {
        val s = _state.value
        if (s.step != OnboardingStep.TryVoice || !s.canGenerate) return // also blocks double taps
        _state.update { it.copy(step = OnboardingStep.Synthesizing, audioUrl = null) }
        val url = runCatching { synthesize(s.text.trim()) }.getOrNull()
        delay(minSynthMillis)
        // User pressed back during synthesis: drop the result.
        if (_state.value.step == OnboardingStep.Synthesizing) {
            _state.update { it.copy(step = OnboardingStep.Result, audioUrl = url) }
        }
    }

    fun openPaywall() = go(OnboardingStep.Paywall)

    fun selectPlan(id: String) {
        if (plans.any { it.id == id }) _state.update { it.copy(planId = id) }
    }

    /** Continue and close both finish onboarding until purchases exist. */
    fun finish() = onFinished()

    /** Returns false when back should leave the app (on Welcome). */
    fun back(): Boolean {
        val prev = when (_state.value.step) {
            OnboardingStep.Welcome -> return false
            OnboardingStep.Goal -> OnboardingStep.Welcome
            OnboardingStep.TryVoice -> OnboardingStep.Goal
            OnboardingStep.Synthesizing -> OnboardingStep.TryVoice
            OnboardingStep.Result -> OnboardingStep.TryVoice
            OnboardingStep.Paywall -> OnboardingStep.Result
        }
        go(prev)
        return true
    }

    private fun go(step: OnboardingStep) = _state.update { it.copy(step = step) }
}
