package com.kbseyam.prayertimes.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Handles navigation events (forward, back, and widget/notification reset) by updating [NavigationState].
 */
class Navigator(val state: NavigationState) {

    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            if (state.topLevelRoute == route) {
                val activeStack = state.backStacks[route] ?: return
                while (activeStack.size > 1) {
                    activeStack.removeLastOrNull()
                }
            } else {
                state.topLevelRoute = route
            }
        } else {
            val activeStack = state.backStacks[state.topLevelRoute] ?: return
            if (activeStack.lastOrNull() != route) {
                activeStack.add(route)
            }
        }
    }

    fun openSavedCityDetail(cityId: Int) {
        val activeStack = state.backStacks[state.topLevelRoute] ?: return
        val target = SavedCityDetailDestination(cityId = cityId)
        val last = activeStack.lastOrNull()
        if (last is SavedCityDetailDestination) {
            if (last != target) {
                activeStack[activeStack.lastIndex] = target
            }
        } else {
            activeStack.add(target)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute]
            ?: error("Stack for ${state.topLevelRoute} not found")
        val currentRoute = currentStack.lastOrNull() ?: state.topLevelRoute

        if (currentRoute == state.topLevelRoute) {
            state.topLevelRoute = state.startRoute
        } else {
            currentStack.removeLastOrNull()
        }
    }

    fun resetToStart() {
        state.backStacks.values.forEach { stack ->
            while (stack.size > 1) {
                stack.removeLastOrNull()
            }
        }
        state.topLevelRoute = state.startRoute
    }
}
