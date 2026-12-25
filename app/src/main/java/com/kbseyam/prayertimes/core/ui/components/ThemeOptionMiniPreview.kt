package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun ThemeOptionMiniPreview(
    isSystemSplit: Boolean,
    isDark: Boolean,
    modeIcon: ImageVector,
    isSelected: Boolean,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.clip(MaterialTheme.shapes.small),
    ) {
        if (isSystemSplit) {
            Row(modifier = Modifier.fillMaxSize()) {
                MiniThemeSwatchBody(
                    colorScheme = lightPreviewScheme,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MiniThemeSwatchBody(
                    colorScheme = darkPreviewScheme,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        } else {
            MiniThemeSwatchBody(
                colorScheme = if (isDark) darkPreviewScheme else lightPreviewScheme,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .size(24.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        val effectsFloatSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val spatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
        val checkBadgeShape = rememberCookie9SidedBadgeShape()
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(animationSpec = effectsFloatSpec) +
                scaleIn(animationSpec = spatialFloatSpec),
            exit = fadeOut(animationSpec = effectsFloatSpec) +
                scaleOut(animationSpec = spatialFloatSpec),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
        ) {
            Surface(
                shape = checkBadgeShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniThemeSwatchBody(
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(colorScheme.surface)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.primaryContainer),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceContainerHigh)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(colorScheme.onSurfaceVariant),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceContainerHigh),
        )
    }
}
