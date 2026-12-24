package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.Morph

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSunnyBadgeShape(): Shape = MaterialShapes.Sunny.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberCookie9SidedBadgeShape(): Shape = MaterialShapes.Cookie9Sided.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMorphingCircleSunnyBadge(
    progress: () -> Float,
    color: () -> Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Sunny) }
    val workPath = remember { Path() }
    val scaleMatrix = remember { Matrix() }

    Box(
        modifier = modifier.drawBehind {
            val clampedProgress = progress().coerceIn(0f, 1f)
            workPath.rewind()
            morph.toPath(
                progress = clampedProgress,
                path = workPath,
                startAngle = 0,
            )
            scaleMatrix.reset()
            scaleMatrix.scale(x = size.width, y = size.height)
            workPath.transform(scaleMatrix)
            workPath.translate(size.center - workPath.getBounds().center)
            drawPath(path = workPath, color = color())
        },
        contentAlignment = contentAlignment,
        content = content,
    )
}
