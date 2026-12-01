package com.trippocket.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val lightColors = lightColorScheme(
    primary = Color(0xFF1559D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF122F63),
    background = Color(0xFFF3F6FC),
    onBackground = Color(0xFF17243A),
    surface = Color.White,
    onSurface = Color(0xFF17243A),
    surfaceVariant = Color(0xFFE5ECF7),
    onSurfaceVariant = Color(0xFF465772),
    surfaceContainerHigh = Color(0xFFF0F4FA),
    surfaceContainerHighest = Color(0xFFE5ECF7),
    outline = Color(0xFF6F8099),
    outlineVariant = Color(0xFFCCD7E7),
    surfaceTint = Color(0xFF1559D6)
)

private val darkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF09285C),
    primaryContainer = Color(0xFF1C3D76),
    onPrimaryContainer = Color(0xFFDCE9FF),
    background = Color(0xFF101722),
    onBackground = Color(0xFFE6EEFC),
    surface = Color(0xFF172131),
    onSurface = Color(0xFFE6EEFC),
    surfaceVariant = Color(0xFF28364B),
    onSurfaceVariant = Color(0xFFC2CEE2),
    surfaceContainerHigh = Color(0xFF202D40),
    surfaceContainerHighest = Color(0xFF28364B),
    outline = Color(0xFF91A3BF),
    outlineVariant = Color(0xFF3C4D66),
    surfaceTint = Color(0xFFA9C7FF)
)

@Composable
fun TripPocketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors,
        content = content
    )
}