package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@Composable
fun AutoConfigurationCard(
    countryName: String,
    recommendedPreset: CountryPreset,
    isPresetMatched: Boolean,
    onAutoConfigure: () -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    val resolvedCountryName = countryName.ifBlank { stringResource(R.string.unknown_country) }
    val methodName = stringResource(recommendedPreset.method.displayNameResId)
    val madhabName = stringResource(recommendedPreset.madhab.displayNameResId)

    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { heading() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_auto_configure_title),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_auto_configure_desc, resolvedCountryName),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.preset_prompt_method_label, methodName),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.preset_prompt_madhab_label, madhabName),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = isPresetMatched,
                transitionSpec = {
                    val springSpec = spring<Float>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                    (fadeIn(animationSpec = springSpec) + scaleIn(initialScale = 0.92f, animationSpec = springSpec))
                        .togetherWith(
                            fadeOut(animationSpec = springSpec) + scaleOut(targetScale = 0.92f, animationSpec = springSpec)
                        )
                        .using(SizeTransform(clip = false))
                },
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxWidth(),
                label = "AutoConfigStateTransition",
            ) { matched ->
                if (matched) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_preset_matched, resolvedCountryName),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAutoConfigure()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_auto_configure_button, resolvedCountryName),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private val samplePakistanPreset = CountryPreset(
    method = CalculationMethod.KARACHI,
    madhab = AsrJuristic.HANAFI,
)

@Preview(name = "Light Theme - Unmatched", showBackground = true)
@Composable
private fun AutoConfigurationCardPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Dark Theme - Unmatched", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AutoConfigurationCardPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Light Theme - Static Fallback", showBackground = true)
@Composable
private fun AutoConfigurationCardStaticLightPreview() {
    PrayerTimesTheme(darkTheme = false, dynamicColor = false) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Dark Theme - Static Fallback", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AutoConfigurationCardStaticDarkPreview() {
    PrayerTimesTheme(darkTheme = true, dynamicColor = false) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Light Theme - Matched", showBackground = true)
@Composable
private fun AutoConfigurationCardMatchedPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = true,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Dark Theme - Matched", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AutoConfigurationCardMatchedPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = true,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Large Font - Long Country", showBackground = true, fontScale = 1.5f)
@Composable
private fun AutoConfigurationCardLargeFontPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "United Arab Emirates",
            recommendedPreset = CountryPreset(CalculationMethod.DUBAI, AsrJuristic.SHAFI),
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Arabic RTL", showBackground = true, locale = "ar")
@Composable
private fun AutoConfigurationCardArabicPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "المملكة العربية السعودية",
            recommendedPreset = CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI),
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Expanded Viewport", showBackground = true, widthDp = 840)
@Composable
private fun AutoConfigurationCardExpandedPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "Pakistan",
            recommendedPreset = samplePakistanPreset,
            isPresetMatched = true,
            onAutoConfigure = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        )
    }
}

@Preview(name = "Blank Country Fallback", showBackground = true)
@Composable
private fun AutoConfigurationCardUnknownCountryPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AutoConfigurationCard(
            countryName = "",
            recommendedPreset = CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI),
            isPresetMatched = false,
            onAutoConfigure = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
