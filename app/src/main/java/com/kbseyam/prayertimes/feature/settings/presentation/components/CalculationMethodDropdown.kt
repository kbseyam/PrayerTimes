package com.kbseyam.prayertimes.feature.settings.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.ui.model.displayNameResId

@Composable
fun CalculationMethodDropdown(
    selectedMethod: CalculationMethod,
    onSelectMethod: (CalculationMethod) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsDropdownCard(
        labelResId = R.string.settings_calc_method_label,
        descriptionResId = R.string.settings_calc_method_desc,
        entries = CalculationMethod.entries,
        selectedEntry = selectedMethod,
        entryLabelResId = { it.displayNameResId },
        onSelectEntry = onSelectMethod,
        modifier = modifier,
    )
}
