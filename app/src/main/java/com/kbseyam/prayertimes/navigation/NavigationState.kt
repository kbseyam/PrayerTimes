package com.kbseyam.prayertimes.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * Creates a Navigation 3 [NavigationState] that persists across configuration changes
 * and process death using [rememberSerializable] and [rememberNavBackStack].
 */
@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>,
): NavigationState {
    val orderedTopLevelRoutes = remember(topLevelRoutes) { topLevelRoutes.toList() }

    val topLevelRoute = rememberSerializable(
        startRoute,
        orderedTopLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer()),
    ) {
        mutableStateOf(startRoute)
    }

    val stackList = orderedTopLevelRoutes.map { topLevelKey ->
        key(topLevelKey) {
            rememberNavBackStack(topLevelKey)
        }
    }

    val backStacks: Map<NavKey, NavBackStack<NavKey>> = remember(orderedTopLevelRoutes, stackList) {
        orderedTopLevelRoutes.zip(stackList).toMap()
    }

    return remember(startRoute, topLevelRoute, backStacks) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

/**
 * State holder for multi-stack Navigation 3 navigation.
 */
class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var topLevelRoute: NavKey by topLevelRoute

    val currentRoute: NavKey
        get() = backStacks[topLevelRoute]?.lastOrNull() ?: topLevelRoute

    val stacksInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }
}

/**
 * Converts [NavigationState] into decorated [NavEntry] instances with both saved state
 * and per-entry ViewModelStore scoping.
 */
@Composable
fun NavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val decorators = remember(saveableDecorator, viewModelDecorator) {
        listOf(saveableDecorator, viewModelDecorator)
    }

    val currentTopLevel = topLevelRoute
    var startEntries: List<NavEntry<NavKey>> = emptyList()
    var currentEntries: List<NavEntry<NavKey>> = emptyList()

    backStacks.forEach { [topLevelKey, stack] ->
        val entries = key(topLevelKey) {
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = decorators,
                entryProvider = entryProvider,
            )
        }
        if (topLevelKey == startRoute) {
            startEntries = entries
        } else if (topLevelKey == currentTopLevel) {
            currentEntries = entries
        }
    }

    return remember(startEntries, currentEntries) {
        if (currentEntries.isEmpty()) {
            startEntries
        } else {
            startEntries + currentEntries
        }
    }
}
