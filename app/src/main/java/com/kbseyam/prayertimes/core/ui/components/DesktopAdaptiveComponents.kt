package com.kbseyam.prayertimes.core.ui.components

import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.window.core.layout.WindowSizeClass

@Composable
fun rememberIsDesktopEnvironment(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpandedWidth = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
    )
    val isPcFeature = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_PC)
    }
    val isDeskUiMode =
        (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_DESK
    val hasActiveHardwareKeyboard =
        (configuration.keyboard == Configuration.KEYBOARD_QWERTY ||
            configuration.keyboard == Configuration.KEYBOARD_12KEY) &&
            (configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO)

    return isPcFeature || isDeskUiMode || (isExpandedWidth && hasActiveHardwareKeyboard)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptivePlainTooltip(
    tooltipText: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tooltipState = rememberTooltipState()
    Box(
        modifier = modifier,
        propagateMinConstraints = true,
    ) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                positioning = TooltipAnchorPosition.Above,
            ),
            tooltip = {
                PlainTooltip {
                    Text(text = tooltipText)
                }
            },
            state = tooltipState,
            content = content,
        )
    }
}

@Composable
fun TooltipIconButton(
    tooltipText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pointerIcon: PointerIcon = if (enabled) PointerIcon.Hand else PointerIcon.Default,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    AdaptivePlainTooltip(
        tooltipText = tooltipText,
        modifier = modifier,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            colors = colors,
            interactionSource = interactionSource,
            modifier = Modifier.pointerHoverIcon(pointerIcon),
            content = content,
        )
    }
}
