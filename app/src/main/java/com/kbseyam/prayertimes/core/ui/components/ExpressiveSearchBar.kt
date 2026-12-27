package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AppBarWithSearchColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarColors
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val SearchBarAsTopBarPadding = 8.dp
private val AppBarWithSearchHorizontalPadding = 4.dp
private val AppBarWithSearchVerticalPadding = 4.dp
private val SearchBarMaxWidth = 720.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun expressiveSearchBarColors(
    containerColor: Color = Color.Unspecified,
    dividerColor: Color = Color.Unspecified,
    inputFieldColors: TextFieldColors? = null,
): SearchBarColors {
    val defaults = SearchBarDefaults.colors()
    return SearchBarDefaults.colors(
        containerColor = containerColor.takeOrElse { defaults.containerColor },
        dividerColor = dividerColor.takeOrElse { defaults.dividerColor },
        inputFieldColors = inputFieldColors ?: defaults.inputFieldColors,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun expressiveAppBarWithSearchColors(
    searchBarColors: SearchBarColors = expressiveSearchBarColors(),
    scrolledSearchBarContainerColor: Color = Color.Unspecified,
    appBarContainerColor: Color = Color.Unspecified,
    scrolledAppBarContainerColor: Color = Color.Unspecified,
    appBarNavigationIconColor: Color = Color.Unspecified,
    appBarActionIconColor: Color = Color.Unspecified,
): AppBarWithSearchColors {
    val defaults = SearchBarDefaults.appBarWithSearchColors()
    return SearchBarDefaults.appBarWithSearchColors(
        searchBarColors = searchBarColors,
        scrolledSearchBarContainerColor = scrolledSearchBarContainerColor.takeOrElse {
            defaults.scrolledSearchBarContainerColor
        },
        appBarContainerColor = appBarContainerColor.takeOrElse { defaults.appBarContainerColor },
        scrolledAppBarContainerColor = scrolledAppBarContainerColor.takeOrElse {
            defaults.scrolledAppBarContainerColor
        },
        appBarNavigationIconColor = appBarNavigationIconColor.takeOrElse {
            defaults.appBarNavigationIconColor
        },
        appBarActionIconColor = appBarActionIconColor.takeOrElse {
            defaults.appBarActionIconColor
        },
    )
}

@Composable
fun rememberExpressiveSearchBarState(
    initialExpanded: Boolean = true,
): SearchBarState = rememberSearchBarState(
    initialValue = if (initialExpanded) SearchBarValue.Expanded else SearchBarValue.Collapsed,
)

/**
 * Inline search top bar styled with [SearchBarDefaults] without wrapping [inputField] in
 * `AppBarWithSearch`'s internal `DisableSoftKeyboard` interceptor, so users can type directly
 * into a dedicated search screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveAppBarWithSearch(
    inputField: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
    shape: Shape = SearchBarDefaults.inputFieldShape,
    colors: AppBarWithSearchColors = expressiveAppBarWithSearchColors(),
    contentPadding: PaddingValues = SearchBarDefaults.AppBarContentPadding,
    windowInsets: WindowInsets = SearchBarDefaults.windowInsets,
) {
    val appBarContainerColor by animateColorAsState(
        targetValue = colors.appBarContainerColor,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "ExpressiveSearchAppBarContainer",
    )
    val searchBarContainerColor = colors.searchBarColors.containerColor

    Surface(
        color = appBarContainerColor,
        modifier = modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true },
    ) {
        Row(
            modifier = Modifier
                .windowInsetsPadding(windowInsets)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon?.let {
                Box(Modifier.padding(start = AppBarWithSearchHorizontalPadding)) {
                    CompositionLocalProvider(
                        LocalContentColor provides colors.appBarNavigationIconColor,
                        content = it,
                    )
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    modifier = Modifier
                        .padding(
                            horizontal = SearchBarAsTopBarPadding,
                            vertical = AppBarWithSearchVerticalPadding,
                        )
                        .widthIn(max = SearchBarMaxWidth)
                        .align(Alignment.Center),
                    shape = shape,
                    color = searchBarContainerColor,
                    contentColor = contentColorFor(searchBarContainerColor),
                    content = inputField,
                )
            }
            actions?.let {
                Box(Modifier.padding(end = AppBarWithSearchHorizontalPadding)) {
                    CompositionLocalProvider(
                        LocalContentColor provides colors.appBarActionIconColor,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            content = it,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveSearchInputField(
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    colors: TextFieldColors = SearchBarDefaults.inputFieldColors(),
) {
    SearchBarDefaults.InputField(
        textFieldState = textFieldState,
        searchBarState = searchBarState,
        onSearch = onSearch,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        colors = colors,
    )
}
