package com.lunarentertainment.lunartuya.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val ObsidianColorScheme = darkColorScheme(
    primary = LunarViolet,
    onPrimary = Color(0xFF0A0B14),
    primaryContainer = Color(0xFF282252),
    onPrimaryContainer = TextPrimary,
    secondary = LunarCyan,
    onSecondary = Color(0xFF051319),
    secondaryContainer = Color(0xFF102E3D),
    onSecondaryContainer = TextPrimary,
    tertiary = LunarMagenta,
    onTertiary = Color(0xFF1C0512),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceNight,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = SurfaceElevated,
    outline = GlassBorderHighlight,
    outlineVariant = GlassBorderSoft
)

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF5344D6),
    secondary = Color(0xFF007EA7),
    tertiary = Color(0xFFD6327C)
)

@Composable
fun LunarTuyaTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ObsidianColorScheme
        else -> FallbackLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
