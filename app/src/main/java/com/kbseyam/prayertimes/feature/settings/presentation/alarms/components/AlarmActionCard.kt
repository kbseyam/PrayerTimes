package com.kbseyam.prayertimes.feature.settings.presentation.alarms.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@Composable
fun AlarmActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    buttonLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    isErrorTone: Boolean = true,
) {
    val containerColor = if (isErrorTone) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isErrorTone) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconTint = if (isErrorTone) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val descriptionColor = if (isErrorTone) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val buttonContainerColor = if (isErrorTone) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val buttonContentColor = if (isErrorTone) {
        MaterialTheme.colorScheme.onError
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = descriptionColor,
            )

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onActionClick,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = buttonContainerColor,
                    contentColor = buttonContentColor,
                ),
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(name = "Error Tone Light", showBackground = true)
@Composable
private fun AlarmActionCardErrorPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        AlarmActionCard(
            icon = Icons.Rounded.NotificationsOff,
            title = stringResource(R.string.notification_permission_title),
            description = stringResource(R.string.notification_permission_desc),
            buttonLabel = stringResource(R.string.notification_permission_button),
            onActionClick = {},
            isErrorTone = true,
        )
    }
}

@Preview(name = "Error Tone Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AlarmActionCardErrorPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        AlarmActionCard(
            icon = Icons.Rounded.NotificationsOff,
            title = stringResource(R.string.notification_permission_title),
            description = stringResource(R.string.notification_permission_desc),
            buttonLabel = stringResource(R.string.notification_permission_button),
            onActionClick = {},
            isErrorTone = true,
        )
    }
}

@Preview(name = "Standard Tone", showBackground = true)
@Composable
private fun AlarmActionCardStandardPreview() {
    PrayerTimesTheme(darkTheme = false) {
        AlarmActionCard(
            icon = Icons.Rounded.BatteryAlert,
            title = stringResource(R.string.battery_optimization_title),
            description = stringResource(R.string.battery_optimization_desc),
            buttonLabel = stringResource(R.string.battery_optimization_button),
            onActionClick = {},
            isErrorTone = false,
        )
    }
}
