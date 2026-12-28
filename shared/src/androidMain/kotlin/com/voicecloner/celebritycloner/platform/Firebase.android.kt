package com.voicecloner.celebritycloner.platform

import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.voicecloner.celebritycloner.shared.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** True only when google-services.json was present at build time (the plugin then auto-initializes Firebase). */
fun firebaseAvailable(): Boolean = FirebaseApp.getApps(AppContextHolder.context).isNotEmpty()

/** Call once from Application.onCreate, after AppContextHolder is set. */
fun installFirebase() {
    if (!firebaseAvailable()) {
        Log.i("Firebase", "No google-services.json: analytics, crash reports, push and App Check are off.")
        return
    }
    // Debug builds print a debug token to logcat; register it in the Firebase console to pass App Check.
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance() else PlayIntegrityAppCheckProviderFactory.getInstance(),
    )
}

actual fun createTelemetrySink(): TelemetrySink =
    if (firebaseAvailable()) FirebaseTelemetrySink() else NoOpTelemetrySink

private object NoOpTelemetrySink : TelemetrySink {
    override fun log(name: String, params: Map<String, Any>) = Unit
    override fun setUserId(id: String?) = Unit
    override fun setEnabled(enabled: Boolean) = Unit
}

private class FirebaseTelemetrySink : TelemetrySink {
    private val analytics = FirebaseAnalytics.getInstance(AppContextHolder.context)
    private val crashlytics = FirebaseCrashlytics.getInstance()

    override fun log(name: String, params: Map<String, Any>) {
        val bundle = Bundle()
        params.forEach { (k, v) ->
            when (v) {
                is Long -> bundle.putLong(k, v)
                is Int -> bundle.putLong(k, v.toLong())
                is Double -> bundle.putDouble(k, v)
                else -> bundle.putString(k, v.toString())
            }
        }
        analytics.logEvent(name, bundle)
    }

    override fun setUserId(id: String?) {
        analytics.setUserId(id)
        crashlytics.setUserId(id ?: "")
    }

    override fun setEnabled(enabled: Boolean) {
        analytics.setAnalyticsCollectionEnabled(enabled)
        crashlytics.setCrashlyticsCollectionEnabled(enabled && !BuildConfig.DEBUG)
    }
}

actual suspend fun appCheckToken(): String? {
    if (!firebaseAvailable()) return null
    // A slow or failing App Check must not block the request; the server decides whether to accept it.
    return withTimeoutOrNull(5_000) {
        suspendCancellableCoroutine { cont ->
            FirebaseAppCheck.getInstance().getAppCheckToken(false)
                .addOnSuccessListener { cont.resume(it.token) }
                .addOnFailureListener { e ->
                    Log.w("AppCheck", "Token request failed", e)
                    cont.resume(null)
                }
        }
    }
}
