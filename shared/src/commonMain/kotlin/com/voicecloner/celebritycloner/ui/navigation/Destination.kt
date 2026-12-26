package com.voicecloner.celebritycloner.ui.navigation

// Phase 0 navigation shell. The full type-safe NavGraph (with args for voice/job detail)
// is added in Phase 3.
sealed class Destination(val route: String, val label: String) {
    data object Home : Destination("home", "Home")
    data object Voices : Destination("voices", "Voices")
    data object Settings : Destination("settings", "Settings")
}
