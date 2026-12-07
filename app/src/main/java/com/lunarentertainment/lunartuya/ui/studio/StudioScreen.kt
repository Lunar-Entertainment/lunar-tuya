package com.lunarentertainment.lunartuya.ui.studio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.ui.components.AnimatedGradientRing
import com.lunarentertainment.lunartuya.ui.components.ColorWheelPicker
import com.lunarentertainment.lunartuya.ui.components.GlassCard
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderHighlight
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderSoft
import com.lunarentertainment.lunartuya.ui.theme.LunarCyan
import com.lunarentertainment.lunartuya.ui.theme.LunarEmerald
import com.lunarentertainment.lunartuya.ui.theme.LunarMagenta
import com.lunarentertainment.lunartuya.ui.theme.LunarViolet
import com.lunarentertainment.lunartuya.ui.theme.SurfaceNight
import com.lunarentertainment.lunartuya.ui.theme.TextPrimary
import com.lunarentertainment.lunartuya.ui.theme.TextSecondary
import com.lunarentertainment.lunartuya.ui.theme.toComposeColor
import kotlin.math.roundToInt

private data class GradientPreset(
    val name: String,
    val colors: List<Long>
)

private val StudioPresets = listOf(
    GradientPreset("Aurora", listOf(0xFF7B61FFL, 0xFF00E5FFL, 0xFF00FFA3L)),
    GradientPreset("Sunset", listOf(0xFFFF5E62L, 0xFFFF9966L, 0xFFFF3CACL)),
    GradientPreset("Cyber", listOf(0xFF00F5D4L, 0xFF00BBF9L, 0xFF9B5DE5L, 0xFFF15BB5L)),
    GradientPreset("Ocean", listOf(0xFF0077B6L, 0xFF00B4D8L, 0xFF90E0EFL))
)

@Composable
fun StudioRoute(
    onAmbientColorsChanged: (List<Color>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StudioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.applyLive()
    }

    LaunchedEffect(uiState.colors) {
        onAmbientColorsChanged(uiState.colors.map { it.toComposeColor() })
    }

    StudioScreen(
        uiState = uiState,
        onSelectStop = viewModel::selectStop,
        onColorChanged = viewModel::updateStopColor,
        onAddStop = viewModel::addColorStop,
        onRemoveStop = viewModel::removeColorStop,
        onSpeedChange = viewModel::updateSpeed,
        onSmoothnessChange = viewModel::updateSmoothness,
        onApplyPreset = viewModel::applyPreset,
        onSetTargetMode = viewModel::setTargetMode,
        onSelectTarget = viewModel::selectTarget,
        onApplyLive = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.applyLive()
            }
        },
        onStopLoop = viewModel::stopActiveLoop,
        onSaveShortcut = viewModel::saveAsShortcut,
        onDismissStatus = viewModel::clearStatusMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onSelectStop: (Int) -> Unit,
    onColorChanged: (Int, Long) -> Unit,
    onAddStop: () -> Unit,
    onRemoveStop: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSmoothnessChange: (Float) -> Unit,
    onApplyPreset: (List<Long>) -> Unit,
    onSetTargetMode: (Boolean) -> Unit,
    onSelectTarget: (LightTarget) -> Unit,
    onApplyLive: () -> Unit,
    onStopLoop: () -> Unit,
    onSaveShortcut: (String) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var shortcutNameInput by remember { mutableStateOf("") }
    val glowColors = uiState.colors.map { it.toComposeColor() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "Gradient Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Design rotating 2–6 color loops for rooms or individual bulbs",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioPresets.forEach { preset ->
                val active = preset.colors == uiState.colors
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) Color.White.copy(alpha = 0.14f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (active) LunarCyan.copy(alpha = 0.65f) else GlassBorderSoft,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onApplyPreset(preset.colors) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Brush.sweepGradient(preset.colors.map { it.toComposeColor() }))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) TextPrimary else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        GlassCard(
            glowColors = glowColors,
            isActive = true,
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val cycleSeconds = 360f / (24f + uiState.speed * 180f)
                val roundedTenths = (cycleSeconds * 10f).roundToInt() / 10f
                AnimatedGradientRing(
                    colors = uiState.colors,
                    speed = uiState.speed,
                    smoothness = uiState.smoothness
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${roundedTenths}s",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${uiState.colors.size} stops · Live",
                            style = MaterialTheme.typography.labelSmall,
                            color = LunarCyan
                        )
                    }
                }

                ColorWheelPicker(
                    colors = uiState.colors,
                    selectedIndex = uiState.selectedStopIndex,
                    onSelectStop = onSelectStop,
                    onColorChanged = onColorChanged,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                val selectedColor = uiState.colors.getOrElse(uiState.selectedStopIndex) { uiState.colors.first() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stop #${uiState.selectedStopIndex + 1} · ${ColorUtils.formatHex(selectedColor)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${uiState.colors.size} / 6 colors",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.colors.forEachIndexed { index, argb ->
                        val isSelected = index == uiState.selectedStopIndex
                        val stopColor = argb.toComposeColor()
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) stopColor.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.75f) else GlassBorderSoft,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { onSelectStop(index) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(stopColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            if (uiState.colors.size > 2) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove stop ${index + 1}",
                                    tint = TextSecondary,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { onRemoveStop(index) }
                                )
                            }
                        }
                    }

                    if (uiState.colors.size < 6) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(LunarViolet.copy(alpha = 0.20f))
                                .border(
                                    width = 1.dp,
                                    color = LunarViolet.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable(onClick = onAddStop)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add color stop",
                                tint = TextPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        GlassCard(
            glowColors = glowColors,
            isActive = false,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = LunarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Transition Speed",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${(uiState.speed * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = LunarCyan
                    )
                }

                Slider(
                    value = uiState.speed,
                    onValueChange = onSpeedChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LunarCyan,
                        activeTrackColor = LunarCyan,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = LunarViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Blend Smoothness",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = if (uiState.smoothness > 0.65f) "Silk" else if (uiState.smoothness > 0.3f) "Balanced" else "Crisp",
                        style = MaterialTheme.typography.labelMedium,
                        color = LunarViolet
                    )
                }

                Slider(
                    value = uiState.smoothness,
                    onValueChange = onSmoothnessChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LunarViolet,
                        activeTrackColor = LunarViolet,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )
            }
        }

        GlassCard(
            glowColors = glowColors,
            isActive = false,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Target Destination",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TargetModeTab(
                        title = "Rooms & Groups",
                        selected = uiState.targetFilterIsGroups,
                        onClick = { onSetTargetMode(true) },
                        modifier = Modifier.weight(1f)
                    )
                    TargetModeTab(
                        title = "Single Bulbs",
                        selected = !uiState.targetFilterIsGroups,
                        onClick = { onSetTargetMode(false) },
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.activeTargets.forEach { target ->
                        val isSelected = target.id == uiState.selectedTarget?.id
                        val badgeText = when (target) {
                            is LightTarget.RoomGroup -> "${target.displayName} (${target.deviceCount})"
                            is LightTarget.SingleDevice -> target.displayName
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) LunarCyan.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) LunarCyan.copy(alpha = 0.7f) else GlassBorderSoft,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectTarget(target) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.activeGradientLoop != null) {
            uiState.activeGradientLoop?.let { activeLoop ->
                val liveColor = activeLoop.currentColorArgb.toComposeColor()
                GlassCard(
                    glowColors = listOf(liveColor) + glowColors,
                    isActive = !activeLoop.isPaused,
                    cornerRadius = 16.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(liveColor)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Column {
                                Text(
                                    text = "Service ${if (activeLoop.isPaused) "Paused" else "Active"} · ${activeLoop.target.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Updating Tuya DP every ${activeLoop.intervalMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(onClick = onStopLoop) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop live gradient loop",
                                tint = LunarMagenta
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = uiState.statusMessage != null) {
            uiState.statusMessage?.let { message ->
                GlassCard(
                    glowColors = listOf(LunarEmerald),
                    isActive = true,
                    cornerRadius = 16.dp,
                    onClick = onDismissStatus
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = LunarEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    shortcutNameInput = ""
                    showSaveDialog = true
                },
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderHighlight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save Shortcut",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onApplyLive,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunarCyan,
                    contentColor = Color(0xFF061018)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Apply Live",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = SurfaceNight,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Save Gradient Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Adds this ${uiState.colors.size}-color loop to your Dashboard Pre-Shortcuts.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = shortcutNameInput,
                        onValueChange = { shortcutNameInput = it },
                        label = { Text("Shortcut name") },
                        placeholder = { Text("e.g. Midnight Prism") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveShortcut(shortcutNameInput)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunarCyan,
                        contentColor = Color(0xFF061018)
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TargetModeTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) LunarViolet.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}
