package com.kbseyam.prayertimes.feature.settings.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.HighLatitudeRule
import com.kbseyam.prayertimes.core.ui.model.displayNameResId

@Composable
fun HighLatitudeRuleDropdown(
    selectedRule: HighLatitudeRule,
    onSelectRule: (HighLatitudeRule) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsDropdownCard(
        labelResId = R.string.settings_high_latitude_label,
        descriptionResId = R.string.settings_high_latitude_desc,
        entries = HighLatitudeRule.entries,
        selectedEntry = selectedRule,
        entryLabelResId = { it.displayNameResId },
        onSelectEntry = onSelectRule,
        modifier = modifier,
    )
}
