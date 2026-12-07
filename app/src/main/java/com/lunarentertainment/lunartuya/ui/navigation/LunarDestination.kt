package com.lunarentertainment.lunartuya.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.ui.graphics.vector.ImageVector

enum class LunarDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Rounded.Lightbulb),
    STUDIO("studio", "Studio", Icons.Rounded.Palette),
    AUTOMATIONS("automations", "Automations", Icons.Rounded.AutoAwesome)
}
