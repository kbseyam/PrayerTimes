package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.model.shortNameResId
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.rememberPrayerTimesColorScheme

@Composable
fun ThemeSelectionCard(
    selectedTheme: DarkThemeConfig,
    onSelectTheme: (DarkThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    val themes = DarkThemeConfig.entries
    val lightPreviewScheme = rememberPrayerTimesColorScheme(darkTheme = false)
    val darkPreviewScheme = rememberPrayerTimesColorScheme(darkTheme = true)

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_theme_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val outerCorner = 16.dp
            val innerCorner = 6.dp
            val pressedCorner = 10.dp
            val checkedShape = MaterialTheme.shapes.large
            val pressedShape = RoundedCornerShape(pressedCorner)
            val themeItems = themes.mapIndexed { index, theme ->
                val fullName = stringResource(theme.displayNameResId)
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(
                        shape = RoundedCornerShape(
                            topStart = outerCorner,
                            bottomStart = outerCorner,
                            topEnd = innerCorner,
                            bottomEnd = innerCorner,
                        ),
                        pressedShape = pressedShape,
                        checkedShape = checkedShape,
                    )
                    themes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes(
                        shape = RoundedCornerShape(
                            topStart = innerCorner,
                            bottomStart = innerCorner,
                            topEnd = outerCorner,
                            bottomEnd = outerCorner,
                        ),
                        pressedShape = pressedShape,
                        checkedShape = checkedShape,
                    )
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes(
                        shape = RoundedCornerShape(innerCorner),
                        pressedShape = pressedShape,
                        checkedShape = checkedShape,
                    )
                }
                Triple(theme, fullName, shapes)
            }

            ButtonGroup(
                overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                themeItems.forEach { item ->
                    val theme = item.first
                    val fullName = item.second
                    val buttonShapes = item.third
                    val isSelected = theme == selectedTheme
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            ThemeOptionCard(
                                theme = theme,
                                isSelected = isSelected,
                                shapes = buttonShapes,
                                interactionSource = interactionSource,
                                lightPreviewScheme = lightPreviewScheme,
                                darkPreviewScheme = darkPreviewScheme,
                                onSelect = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTheme(theme)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(
                                        interactionSource = interactionSource,
                                        compressionLimit = 8.dp,
                                    ),
                            )
                        },
                        menuContent = { menuState ->
                            DropdownMenuItem(
                                text = { Text(text = fullName) },
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTheme(theme)
                                    }
                                    menuState.dismiss()
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    theme: DarkThemeConfig,
    isSelected: Boolean,
    shapes: ToggleButtonShapes,
    interactionSource: MutableInteractionSource,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullName = stringResource(theme.displayNameResId)
    val shortName = stringResource(theme.shortNameResId)

    ToggleButton(
        checked = isSelected,
        onCheckedChange = { onSelect() },
        shapes = shapes,
        interactionSource = interactionSource,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        contentPadding = PaddingValues(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics {
                contentDescription = fullName
                role = Role.RadioButton
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ThemeMiniPreview(
                theme = theme,
                isSelected = isSelected,
                lightPreviewScheme = lightPreviewScheme,
                darkPreviewScheme = darkPreviewScheme,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = shortName,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun ThemeMiniPreview(
    theme: DarkThemeConfig,
    isSelected: Boolean,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val themeIcon = when (theme) {
        DarkThemeConfig.SYSTEM -> Icons.Rounded.BrightnessAuto
        DarkThemeConfig.LIGHT -> Icons.Rounded.LightMode
        DarkThemeConfig.DARK -> Icons.Rounded.DarkMode
    }

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small),
    ) {
        when (theme) {
            DarkThemeConfig.LIGHT -> {
                MiniScreenMockup(
                    colorScheme = lightPreviewScheme,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            DarkThemeConfig.DARK -> {
                MiniScreenMockup(
                    colorScheme = darkPreviewScheme,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            DarkThemeConfig.SYSTEM -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    MiniScreenMockup(
                        colorScheme = lightPreviewScheme,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MiniScreenMockup(
                        colorScheme = darkPreviewScheme,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        ThemeModeBadge(
            icon = themeIcon,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp),
        )

        val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val spatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val checkBadgeShape = rememberCookie9SidedBadgeShape()
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(animationSpec = effectsFloatSpec) +
                scaleIn(animationSpec = spatialFloatSpec),
            exit = fadeOut(animationSpec = effectsFloatSpec) +
                scaleOut(animationSpec = spatialFloatSpec),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
        ) {
            Surface(
                shape = checkBadgeShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniScreenMockup(
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(colorScheme.surface)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.primaryContainer),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceContainerHigh)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(colorScheme.onSurfaceVariant),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceContainerHigh),
        )
    }
}

@Composable
private fun ThemeModeBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.size(24.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Preview(name = "Light - System Selected", showBackground = true, widthDp = 360)
@Composable
private fun ThemeSelectionCardPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.SYSTEM,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Dark - Dark Selected",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ThemeSelectionCardPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.DARK,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Arabic RTL - Font Scale 1.5x",
    showBackground = true,
    widthDp = 360,
    locale = "ar",
    fontScale = 1.5f,
)
@Composable
private fun ThemeSelectionCardPreviewArabicLargeFont() {
    PrayerTimesTheme(darkTheme = false) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.LIGHT,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
