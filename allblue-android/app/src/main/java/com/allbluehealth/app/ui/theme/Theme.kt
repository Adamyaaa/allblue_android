package com.allbluehealth.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AllblueLightColorScheme = lightColorScheme(
    primary = AllbluePrimary,
    onPrimary = Color.White,
    primaryContainer = AllbluePastel,
    onPrimaryContainer = AllblueInk,
    secondary = AllblueBrand,
    onSecondary = Color.White,
    secondaryContainer = AllblueIce,
    onSecondaryContainer = AllblueInk,
    background = AllblueGround,
    onBackground = AllblueInk,
    surface = AllblueCard,
    onSurface = AllblueInk,
    surfaceVariant = AllblueIce,
    onSurfaceVariant = AllblueMuted,
    outline = AllblueBorder,
    error = AllblueSos,
    onError = Color.White
)

@Composable
fun AllblueTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AllblueLightColorScheme,
        typography = AllblueTypography,
        content = content
    )
}
