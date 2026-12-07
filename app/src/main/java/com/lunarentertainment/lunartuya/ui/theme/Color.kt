package com.lunarentertainment.lunartuya.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF070912)
val SurfaceNight = Color(0xFF0F1322)
val SurfaceElevated = Color(0xFF171D33)
val SurfaceVariantDark = Color(0xFF1F2640)

val LunarViolet = Color(0xFF8B7CFF)
val LunarCyan = Color(0xFF4DE2FF)
val LunarMagenta = Color(0xFFFF5CA8)
val LunarAmber = Color(0xFFFFB86B)
val LunarEmerald = Color(0xFF39E5B6)

val TextPrimary = Color(0xFFF3F5FF)
val TextSecondary = Color(0xFF9BA4C4)
val TextMuted = Color(0xFF6B7496)

val GlassSurfaceTop = Color(0x24FFFFFF)
val GlassSurfaceBottom = Color(0x0DFFFFFF)
val GlassBorderHighlight = Color(0x47FFFFFF)
val GlassBorderSoft = Color(0x18FFFFFF)

fun Long.toComposeColor(): Color = Color(this)
