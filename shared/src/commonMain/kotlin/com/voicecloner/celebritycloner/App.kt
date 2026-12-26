package com.voicecloner.celebritycloner

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import com.voicecloner.celebritycloner.ui.navigation.Destination
import com.voicecloner.celebritycloner.ui.screens.HomeScreen
import com.voicecloner.celebritycloner.ui.screens.SettingsScreen
import com.voicecloner.celebritycloner.ui.screens.VoicesScreen
import com.voicecloner.celebritycloner.ui.theme.AppTheme

@Composable
fun App() {
    AppTheme {
        var current by remember { mutableStateOf<Destination>(Destination.Home) }
        val tabs = listOf(
            Destination.Home to Icons.Filled.Home,
            Destination.Voices to Icons.Filled.Mic,
            Destination.Settings to Icons.Filled.Settings,
        )
        Scaffold(
            bottomBar = {
                NavigationBar {
                    tabs.forEach { (dest, icon) ->
                        NavigationBarItem(
                            selected = current == dest,
                            onClick = { current = dest },
                            icon = { Icon(icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            },
        ) { padding ->
            val contentModifier = Modifier.padding(padding)
            when (current) {
                Destination.Home -> HomeScreen(contentModifier)
                Destination.Voices -> VoicesScreen(contentModifier)
                Destination.Settings -> SettingsScreen(contentModifier)
            }
        }
    }
}
