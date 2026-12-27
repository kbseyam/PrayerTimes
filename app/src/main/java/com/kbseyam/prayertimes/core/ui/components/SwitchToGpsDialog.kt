package com.kbseyam.prayertimes.core.ui.components

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@Composable
fun SwitchToGpsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        icon = Icons.Rounded.MyLocation,
        title = stringResource(R.string.switch_to_gps_dialog_title),
        text = {
            Text(
                text = stringResource(R.string.switch_to_gps_dialog_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmLabel = stringResource(R.string.switch_to_gps_dialog_confirm),
        dismissLabel = stringResource(R.string.switch_to_gps_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Preview(name = "Light Theme", showBackground = true)
@Composable
private fun SwitchToGpsDialogPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        SwitchToGpsDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwitchToGpsDialogPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        SwitchToGpsDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Arabic RTL", locale = "ar", showBackground = true)
@Composable
private fun SwitchToGpsDialogPreviewArabicRtl() {
    PrayerTimesTheme(darkTheme = false) {
        SwitchToGpsDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}
