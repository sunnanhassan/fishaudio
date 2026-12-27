package com.voicecloner.celebritycloner.platform

// 10.0.2.2 reaches the host's local Supabase stack from the Android emulator.
// For a physical device, use your machine's LAN IP. Replace the key with the
// one from `supabase status` (or your hosted project's publishable key).
actual val defaultSupabaseBaseUrl: String = "http://10.0.2.2:54321"
actual val defaultSupabaseAnonKey: String = "sb_publishable_ACJWlzQHlYj0kEguHvfOxg_3BJgxAaH"
