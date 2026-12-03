package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.location.openAppSettings

@Composable
fun LocationPermissionDialog(
    isPermanentlyDenied: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.location_permission_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = if (isPermanentlyDenied) {
                    stringResource(R.string.location_permission_settings_desc)
                } else {
                    stringResource(R.string.location_permission_dialog_desc)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isPermanentlyDenied) {
                        openAppSettings(context)
                        onDismiss()
                    } else {
                        onConfirm()
                    }
                },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = if (isPermanentlyDenied) {
                        stringResource(R.string.location_permission_btn_settings)
                    } else {
                        stringResource(R.string.location_permission_btn_grant)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = stringResource(R.string.location_permission_btn_cancel),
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
