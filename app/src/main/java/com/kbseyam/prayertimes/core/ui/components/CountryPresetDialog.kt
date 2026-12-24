package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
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
fun CountryPresetDialog(
    countryName: String,
    recommendedPreset: CountryPreset,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val methodName = stringResource(recommendedPreset.method.displayNameResId)
    val madhabName = stringResource(recommendedPreset.madhab.displayNameResId)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = rememberCookie9SidedBadgeShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = stringResource(R.string.preset_prompt_dialog_title, countryName),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.preset_prompt_dialog_desc, countryName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onApply()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = stringResource(R.string.preset_prompt_btn_apply),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = stringResource(R.string.preset_prompt_btn_keep),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier,
    )
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun CountryPresetDialogPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        CountryPresetDialog(
            countryName = "Pakistan",
            recommendedPreset = CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI),
            onApply = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CountryPresetDialogPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        CountryPresetDialog(
            countryName = "Pakistan",
            recommendedPreset = CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI),
            onApply = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Arabic RTL", locale = "ar", showBackground = true)
@Composable
private fun CountryPresetDialogPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        CountryPresetDialog(
            countryName = "باكستان",
            recommendedPreset = CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI),
            onApply = {},
            onDismiss = {},
        )
    }
}
