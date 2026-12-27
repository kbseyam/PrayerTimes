package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import android.text.BidiFormatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val methodName = stringResource(recommendedPreset.method.displayNameResId)
    val madhabName = stringResource(recommendedPreset.madhab.displayNameResId)
    val wrappedCountryName = remember(countryName, isRtl) {
        BidiFormatter.getInstance(isRtl).unicodeWrap(countryName)
    }
    val wrappedMethodName = remember(methodName, isRtl) {
        BidiFormatter.getInstance(isRtl).unicodeWrap(methodName)
    }
    val wrappedMadhabName = remember(madhabName, isRtl) {
        BidiFormatter.getInstance(isRtl).unicodeWrap(madhabName)
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.preset_prompt_dialog_title, wrappedCountryName),
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.preset_prompt_dialog_desc, wrappedCountryName),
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
                            text = stringResource(R.string.preset_prompt_method_label, wrappedMethodName),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.preset_prompt_madhab_label, wrappedMadhabName),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmLabel = stringResource(R.string.preset_prompt_btn_apply),
        dismissLabel = stringResource(R.string.preset_prompt_btn_keep),
        onConfirm = onApply,
        onDismiss = onDismiss,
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
