package com.voicecloner.celebritycloner.platform

import kotlinx.coroutines.flow.StateFlow

/** True while the device has a validated internet connection. */
interface NetworkMonitor {
    val isOnline: StateFlow<Boolean>
}

expect fun createNetworkMonitor(): NetworkMonitor
