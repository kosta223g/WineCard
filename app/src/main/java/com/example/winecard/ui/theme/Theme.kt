package com.example.winecard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF76283B), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4D9DF), onPrimaryContainer = Color(0xFF471322),
    secondary = Color(0xFF70574F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF0E1D6), onSecondaryContainer = Color(0xFF38251F),
    tertiary = Color(0xFF84591D), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F3ED), onBackground = Color(0xFF2B2021),
    surface = Color(0xFFFFFCF8), onSurface = Color(0xFF2B2021),
    surfaceVariant = Color(0xFFEFE4DC), onSurfaceVariant = Color(0xFF655650),
    outline = Color(0xFF85736C), error = Color(0xFFBA1A1A), onError = Color.White
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9D2340), onPrimary = Color(0xFFFFE7DD),
    primaryContainer = Color(0xFF591126), onPrimaryContainer = Color(0xFFFFDCE3),
    secondary = Color(0xFFB47A70), onSecondary = Color(0xFF2A0B12),
    secondaryContainer = Color(0xFF35101A), onSecondaryContainer = Color(0xFFF2D8D0),
    tertiary = Color(0xFFE7BE82), onTertiary = Color(0xFF38200B),
    background = Color(0xFF100408), onBackground = Color(0xFFF4E2CC),
    surface = Color(0xFF1B070D), onSurface = Color(0xFFF4E2CC),
    surfaceVariant = Color(0xFF2B0C16), onSurfaceVariant = Color(0xFFC7A09B),
    outline = Color(0xFF81515A), error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

@Composable
fun WineCardTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Dark else Light, typography = Typography, content = content)
}
