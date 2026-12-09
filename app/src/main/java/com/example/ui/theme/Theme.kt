package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KyudoDojoColorScheme = lightColorScheme(
    primary = VermilionRed,
    onPrimary = WashiCream,
    primaryContainer = VermilionSoft,
    onPrimaryContainer = SumiInk,
    secondary = CedarWood,
    onSecondary = WashiCream,
    secondaryContainer = WashiSurfaceVariant,
    onSecondaryContainer = CedarWoodDark,
    tertiary = ZanshinGold,
    onTertiary = SumiInk,
    background = WashiCream,
    onBackground = SumiInk,
    surface = WashiCream,
    onSurface = SumiInk,
    surfaceVariant = WashiPaperCard,
    onSurfaceVariant = SumiCharcoal,
    outline = CedarWood,
    outlineVariant = CedarWoodLight,
    error = Color(0xFFB3261E),
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KyudoDojoColorScheme,
        typography = Typography,
        content = content
    )
}
