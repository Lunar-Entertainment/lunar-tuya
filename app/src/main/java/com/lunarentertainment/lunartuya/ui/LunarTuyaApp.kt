package com.lunarentertainment.lunartuya.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lunarentertainment.lunartuya.ui.automations.AutomationsRoute
import com.lunarentertainment.lunartuya.ui.components.AuroraBackground
import com.lunarentertainment.lunartuya.ui.dashboard.DashboardRoute
import com.lunarentertainment.lunartuya.ui.navigation.LunarDestination
import com.lunarentertainment.lunartuya.ui.studio.StudioRoute
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderHighlight
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderSoft
import com.lunarentertainment.lunartuya.ui.theme.LunarCyan
import com.lunarentertainment.lunartuya.ui.theme.LunarViolet
import com.lunarentertainment.lunartuya.ui.theme.TextPrimary
import com.lunarentertainment.lunartuya.ui.theme.TextSecondary

@Composable
fun LunarTuyaApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LunarDestination.DASHBOARD.route

    var dashboardAmbient by remember { mutableStateOf(emptyList<Color>()) }
    var studioAmbient by remember { mutableStateOf(emptyList<Color>()) }
    var automationsAmbient by remember { mutableStateOf(emptyList<Color>()) }

    val activeAmbientColors = when (currentRoute) {
        LunarDestination.STUDIO.route -> studioAmbient
        LunarDestination.AUTOMATIONS.route -> automationsAmbient
        else -> dashboardAmbient
    }

    AuroraBackground(
        ambientColors = activeAmbientColors,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = LunarDestination.DASHBOARD.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(LunarDestination.DASHBOARD.route) {
                    DashboardRoute(
                        onAmbientColorsChanged = { dashboardAmbient = it }
                    )
                }
                composable(LunarDestination.STUDIO.route) {
                    StudioRoute(
                        onAmbientColorsChanged = { studioAmbient = it }
                    )
                }
                composable(LunarDestination.AUTOMATIONS.route) {
                    AutomationsRoute(
                        onAmbientColorsChanged = { automationsAmbient = it }
                    )
                }
            }

            GlassBottomNavBar(
                currentRoute = currentRoute,
                accentColor = activeAmbientColors.firstOrNull() ?: LunarCyan,
                onSelectDestination = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun GlassBottomNavBar(
    currentRoute: String,
    accentColor: Color,
    onSelectDestination: (LunarDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0B0F1D).copy(alpha = 0.86f))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.04f),
                        LunarViolet.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(GlassBorderHighlight, GlassBorderSoft)
                ),
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LunarDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            val pillShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(pillShape)
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.25f),
                                    LunarViolet.copy(alpha = 0.22f)
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            )
                        }
                    )
                    .clickable { onSelectDestination(destination) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = if (selected) TextPrimary else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TextPrimary else TextSecondary
                )
            }
        }
    }
}
