package com.kbseyam.prayertimes.feature.settings.presentation.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveDropdownMenuGroup
import com.kbseyam.prayertimes.core.ui.components.ExpressiveDropdownMenuPopup
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSelectableDropdownMenuItem
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveMenuGroupShapes
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveMenuItemShapes

@Composable
internal fun <T> SettingsDropdownCard(
    @StringRes labelResId: Int,
    @StringRes descriptionResId: Int,
    entries: List<T>,
    selectedEntry: T,
    entryLabelResId: (T) -> Int,
    onSelectEntry: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val selectedText = stringResource(entryLabelResId(selectedEntry))
    val textFieldState = rememberTextFieldState(initialText = selectedText)
    LaunchedEffect(selectedText) {
        if (textFieldState.text.toString() != selectedText) {
            textFieldState.setTextAndPlaceCursorAtEnd(selectedText)
        }
    }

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
                    text = stringResource(labelResId),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(descriptionResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
            ) {
                OutlinedTextField(
                    state = textFieldState,
                    readOnly = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .pointerHoverIcon(PointerIcon.Hand, overrideDescendants = true),
                    shape = MaterialTheme.shapes.medium,
                )

                val menuScrollState = rememberScrollState()
                ExpressiveDropdownMenuPopup(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.exposedDropdownSize(),
                ) {
                    ExpressiveDropdownMenuGroup(
                        shapes = rememberExpressiveMenuGroupShapes(index = 0, count = 1),
                        modifier = Modifier.verticalScroll(menuScrollState),
                    ) {
                        entries.forEachIndexed { index, entry ->
                            val isSelected = entry == selectedEntry
                            ExpressiveSelectableDropdownMenuItem(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        onSelectEntry(entry)
                                    }
                                    expanded = false
                                },
                                text = {
                                    Text(
                                        text = stringResource(entryLabelResId(entry)),
                                        style = if (isSelected) {
                                            MaterialTheme.typography.bodyLargeEmphasized
                                        } else {
                                            MaterialTheme.typography.bodyLarge
                                        },
                                    )
                                },
                                shapes = rememberExpressiveMenuItemShapes(
                                    index = index,
                                    count = entries.size,
                                ),
                                selectedLeadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.selected_icon_desc),
                                    )
                                },
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            )
                        }
                    }
                }
            }
        }
    }
}
