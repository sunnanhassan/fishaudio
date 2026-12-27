package com.voicecloner.celebritycloner.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class Navigator {
    private val _backStack = MutableStateFlow<List<Route>>(listOf(Route.Splash))
    val backStack: StateFlow<List<Route>> = _backStack.asStateFlow()
    val current: Route get() = _backStack.value.last()

    fun navigate(route: Route) {
        _backStack.value = _backStack.value + route
    }

    fun replace(route: Route) {
        _backStack.value = _backStack.value.dropLast(1) + route
    }

    fun resetTo(route: Route) {
        _backStack.value = listOf(route)
    }

    /** Tabs replace the stack; everything else is pushed. */
    fun go(route: Route) = if (route.isTab) resetTo(route) else navigate(route)

    fun pop() {
        if (_backStack.value.size > 1) _backStack.value = _backStack.value.dropLast(1)
    }
}

