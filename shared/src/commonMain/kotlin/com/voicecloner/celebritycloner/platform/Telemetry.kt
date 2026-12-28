package com.voicecloner.celebritycloner.platform

/** Firebase Analytics + Crashlytics on Android; a no-op when Firebase isn't configured. */
interface TelemetrySink {
    fun log(name: String, params: Map<String, Any>)
    fun setUserId(id: String?)
    /** Turns analytics and crash reporting on or off (crash reports stay off in debug builds). */
    fun setEnabled(enabled: Boolean)
}

expect fun createTelemetrySink(): TelemetrySink

/** Firebase App Check token for Edge Function calls; null when App Check isn't available. */
expect suspend fun appCheckToken(): String?

private const val KEY_OPT_OUT = "telemetry_opt_out"
private val NAME = Regex("^[a-z][a-z0-9_]{0,39}$") // Firebase: <= 40 chars, letters/digits/underscore

/**
 * The only way the app reports usage. Events carry counts and choices, never the user's text,
 * audio, or voice names. Respects the Settings opt-out, which is stored on the device.
 */
class Telemetry(private val sink: TelemetrySink, private val store: KeyValueStore) {
    init {
        sink.setEnabled(enabled)
    }

    var enabled: Boolean
        get() = store.get(KEY_OPT_OUT) != "1"
        set(value) {
            store.put(KEY_OPT_OUT, if (value) null else "1")
            sink.setEnabled(value)
        }

    fun setUserId(id: String?) = sink.setUserId(id)

    fun onboardingStep(step: String) = log("onboarding_step", "step" to step)
    fun onboardingComplete(goal: String?, plan: String) = log("onboarding_complete", "goal" to (goal ?: "none"), "plan" to plan)
    fun paywallView(source: String) = log("paywall_view", "source" to source)
    fun planSelect(plan: String, source: String) = log("plan_select", "plan" to plan, "source" to source)

    /** [result] is "ok", "no_credits" or "error". Length is bucketed so the text can't be guessed. */
    fun ttsGenerate(chars: Int, speed: Float, format: String, result: String) =
        log("tts_generate", "length" to lengthBucket(chars), "speed" to speed.toString(), "format" to format, "result" to result)

    fun cloneStart(seconds: Int) = log("clone_start", "seconds" to seconds.toLong())
    fun cloneResult(result: String) = log("clone_result", "result" to result)
    fun rewardClaim(result: String) = log("ad_reward", "result" to result)

    private fun log(name: String, vararg params: Pair<String, Any>) {
        require(NAME.matches(name)) { "Invalid analytics event name: $name" }
        params.forEach { (k, _) -> require(NAME.matches(k)) { "Invalid analytics param name: $k" } }
        if (!enabled) return
        sink.log(name, params.associate { (k, v) -> k to (if (v is String) v.take(100) else v) })
    }
}

fun lengthBucket(chars: Int): String = when {
    chars <= 50 -> "1-50"
    chars <= 200 -> "51-200"
    chars <= 500 -> "201-500"
    else -> "501-1000"
}
