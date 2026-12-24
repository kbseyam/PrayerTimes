package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSunnyBadgeShape(): Shape = MaterialShapes.Sunny.toShape()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberCookie9SidedBadgeShape(): Shape = MaterialShapes.Cookie9Sided.toShape()
