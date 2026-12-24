package com.kbseyam.prayertimes.feature.qibla.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        dragHandle = {
            Box(
                modifier = Modifier.pointerHoverIcon(
                    PointerIcon(android.view.PointerIcon.TYPE_GRAB),
                ),
            ) {
                BottomSheetDefaults.DragHandle()
            }
        },
    ) {
        CalibrationSheetContent(
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        )
    }
}

@Composable
private fun CalibrationSheetContent(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = rememberCookie9SidedBadgeShape(),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CompassCalibration,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.qibla_calibration_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.qibla_calibration_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ExpressiveSegmentedListGap),
        ) {
            CalibrationStepCard(
                icon = Icons.Rounded.SensorsOff,
                title = stringResource(R.string.qibla_calibration_step_1_title),
                description = stringResource(R.string.qibla_calibration_step_1_desc),
                index = 0,
                count = 3,
            )
            CalibrationStepCard(
                icon = Icons.Rounded.AllInclusive,
                title = stringResource(R.string.qibla_calibration_step_2_title),
                description = stringResource(R.string.qibla_calibration_step_2_desc),
                index = 1,
                count = 3,
            )
            CalibrationStepCard(
                icon = Icons.Rounded.ScreenRotation,
                title = stringResource(R.string.qibla_calibration_step_3_title),
                description = stringResource(R.string.qibla_calibration_step_3_desc),
                index = 2,
                count = 3,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onDismiss,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand),
        ) {
            Text(
                text = stringResource(R.string.qibla_calibration_done),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun CalibrationStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    ExpressiveSegmentedListItem(
        shapes = rememberExpressiveSegmentedShapes(index = index, count = count),
        colors = expressiveSegmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        verticalAlignment = Alignment.Top,
        leadingContent = {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun CalibrationSheetContentLightPreview() {
    PrayerTimesTheme {
        Surface {
            CalibrationSheetContent(
                onDismiss = {},
                modifier = Modifier.padding(24.dp),
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalibrationSheetContentDarkPreview() {
    PrayerTimesTheme(darkTheme = true) {
        Surface {
            CalibrationSheetContent(
                onDismiss = {},
                modifier = Modifier.padding(24.dp),
            )
        }
    }
}
