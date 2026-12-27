package com.voicecloner.celebritycloner.platform

import com.voicecloner.celebritycloner.shared.BuildConfig

// Values come from local.properties (supabase.url, supabase.anonKey); see shared/build.gradle.kts.
actual val defaultSupabaseBaseUrl: String = BuildConfig.SUPABASE_URL
actual val defaultSupabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY
