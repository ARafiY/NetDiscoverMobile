package com.netdiscover.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0D1117)
val SurfaceDark = Color(0xFF161B22)
val SurfaceVariantDark = Color(0xFF21262D)
val BorderDark = Color(0xFF30363D)
val AccentGreen = Color(0xFF3FB950)
val AccentGreenContainer = Color(0xFF1B3A24)
val AccentCyan = Color(0xFF58A6FF)
val AccentAmber = Color(0xFFD29922)
val AccentRed = Color(0xFFF85149)
val TextPrimary = Color(0xFFE6EDF3)
val TextSecondary = Color(0xFF8B949E)

private val NetDiscoverDarkScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = Color(0xFF041409),
    primaryContainer = AccentGreenContainer,
    onPrimaryContainer = AccentGreen,
    secondary = AccentCyan,
    onSecondary = Color(0xFF061529),
    tertiary = AccentAmber,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    outline = BorderDark,
    error = AccentRed
)

@Composable
fun NetDiscoverTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NetDiscoverDarkScheme,
        content = content
    )
}
