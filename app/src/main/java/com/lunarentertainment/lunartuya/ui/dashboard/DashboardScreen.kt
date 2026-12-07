package com.lunarentertainment.lunartuya.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Light
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.DeviceType
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState
import com.lunarentertainment.lunartuya.ui.components.GlassCard
import com.lunarentertainment.lunartuya.ui.components.TuyaAccountDialog
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderHighlight
import com.lunarentertainment.lunartuya.ui.theme.GlassBorderSoft
import com.lunarentertainment.lunartuya.ui.theme.LunarAmber
import com.lunarentertainment.lunartuya.ui.theme.LunarCyan
import com.lunarentertainment.lunartuya.ui.theme.LunarEmerald
import com.lunarentertainment.lunartuya.ui.theme.LunarMagenta
import com.lunarentertainment.lunartuya.ui.theme.LunarViolet
import com.lunarentertainment.lunartuya.ui.theme.TextMuted
import com.lunarentertainment.lunartuya.ui.theme.TextPrimary
import com.lunarentertainment.lunartuya.ui.theme.TextSecondary
import com.lunarentertainment.lunartuya.ui.theme.toComposeColor
import kotlin.math.roundToInt

@Composable
fun DashboardRoute(
    onAmbientColorsChanged: (List<Color>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.ambientGlowColors) {
        onAmbientColorsChanged(uiState.ambientGlowColors.map { it.toComposeColor() })
    }

    DashboardScreen(
        uiState = uiState,
        onSelectRoom = viewModel::selectRoom,
        onTogglePower = viewModel::togglePower,
        onSetAllPower = viewModel::setAllPower,
        onSetBrightness = viewModel::setBrightness,
        onSetKelvin = viewModel::setKelvin,
        onApplyPreShortcut = viewModel::applyPreShortcut,
        onLoginWithEmail = viewModel::loginWithEmail,
        onLoginWithPhone = viewModel::loginWithPhone,
        onSelectHome = viewModel::selectHome,
        onRefreshTuya = viewModel::refreshTuya,
        onLogout = viewModel::logout,
        onToggleGradientPause = viewModel::toggleGradientPause,
        onStopGradientLoop = viewModel::stopGradientLoop,
        modifier = modifier
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onSelectRoom: (String?) -> Unit,
    onTogglePower: (String) -> Unit,
    onSetAllPower: (Boolean) -> Unit,
    onSetBrightness: (String, Float) -> Unit,
    onSetKelvin: (String, Int) -> Unit,
    onApplyPreShortcut: (String) -> Unit,
    onLoginWithEmail: (String, String, String) -> Unit,
    onLoginWithPhone: (String, String, String) -> Unit,
    onSelectHome: (Long) -> Unit,
    onRefreshTuya: () -> Unit,
    onLogout: () -> Unit,
    onToggleGradientPause: () -> Unit,
    onStopGradientLoop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAccountDialog by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 112.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            DashboardHeader(
                onCount = uiState.onCount,
                totalCount = uiState.totalCount,
                accountState = uiState.accountState,
                onOpenAccount = { showAccountDialog = true },
                onToggleAll = { onSetAllPower(uiState.onCount == 0) }
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            TuyaConnectionBanner(
                accountState = uiState.accountState,
                onOpenAccount = { showAccountDialog = true },
                onRefresh = onRefreshTuya
            )
        }

        uiState.activeGradientLoop?.let { activeLoop ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                ActiveGradientLoopBanner(
                    loop = activeLoop,
                    onTogglePause = onToggleGradientPause,
                    onStop = onStopGradientLoop
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = LunarCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Pre-Shortcuts",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.preShortcuts, key = { it.id }) { shortcut ->
                        PreShortcutChip(
                            shortcut = shortcut,
                            isSelected = shortcut.id == uiState.activeShortcutId,
                            onClick = { onApplyPreShortcut(shortcut.id) }
                        )
                    }
                }
            }
        }

        if (uiState.groups.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    items(uiState.groups, key = { it.id }) { group ->
                        val isSelected = if (group.id == "group_all") {
                            uiState.selectedRoomId == null || uiState.selectedRoomId == "group_all"
                        } else {
                            uiState.selectedRoomId == group.id
                        }
                        RoomFilterPill(
                            label = group.name,
                            count = group.deviceIds.size,
                            isSelected = isSelected,
                            onClick = {
                                onSelectRoom(if (group.id == "group_all") null else group.id)
                            }
                        )
                    }
                }
            }
        }

        if (uiState.filteredDevices.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyDevicesCard(
                    accountState = uiState.accountState,
                    onOpenAccount = { showAccountDialog = true },
                    onRefresh = onRefreshTuya
                )
            }
        } else {
            items(uiState.filteredDevices, key = { it.id }) { device ->
                DeviceControlCard(
                    device = device,
                    onTogglePower = { onTogglePower(device.id) },
                    onBrightnessChange = { onSetBrightness(device.id, it) },
                    onKelvinChange = { onSetKelvin(device.id, it) }
                )
            }
        }
    }

    if (showAccountDialog) {
        TuyaAccountDialog(
            accountState = uiState.accountState,
            onLoginWithEmail = onLoginWithEmail,
            onLoginWithPhone = onLoginWithPhone,
            onSelectHome = onSelectHome,
            onRefresh = onRefreshTuya,
            onLogout = onLogout,
            onDismiss = { showAccountDialog = false }
        )
    }
}

@Composable
private fun DashboardHeader(
    onCount: Int,
    totalCount: Int,
    accountState: TuyaAccountState,
    onOpenAccount: () -> Unit,
    onToggleAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Lunar Tuya",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = if (totalCount > 0) {
                    "$onCount of $totalCount lights active"
                } else {
                    accountState.currentHomeName ?: "Tuya Smart Lighting"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(
                        1.dp,
                        if (accountState.isLoggedIn) LunarEmerald.copy(alpha = 0.65f) else GlassBorderSoft,
                        CircleShape
                    )
                    .clickable(onClick = onOpenAccount),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Tuya Account",
                    tint = if (accountState.isLoggedIn) LunarEmerald else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (totalCount > 0) {
                val allOff = onCount == 0
                val pillColors = if (!allOff) {
                    listOf(LunarViolet.copy(alpha = 0.25f), LunarCyan.copy(alpha = 0.20f))
                } else {
                    listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f))
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(pillColors))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(listOf(GlassBorderHighlight, GlassBorderSoft)),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(onClick = onToggleAll)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        tint = if (!allOff) LunarCyan else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (!allOff) "All Off" else "All On",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TuyaConnectionBanner(
    accountState: TuyaAccountState,
    onOpenAccount: () -> Unit,
    onRefresh: () -> Unit
) {
    val accent = when {
        !accountState.isSdkConfigured -> LunarAmber
        accountState.isLoggedIn -> LunarEmerald
        else -> LunarCyan
    }
    GlassCard(
        glowColors = listOf(accent),
        isActive = !accountState.isSdkConfigured || accountState.isLoggedIn,
        cornerRadius = 18.dp,
        onClick = onOpenAccount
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
                Icon(
                    imageVector = when {
                        !accountState.isSdkConfigured -> Icons.Rounded.WarningAmber
                        accountState.isLoggedIn -> Icons.Rounded.Home
                        else -> Icons.Rounded.Person
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = when {
                            !accountState.isSdkConfigured -> "Tuya SDK setup pending"
                            accountState.isLoggedIn -> accountState.currentHomeName ?: "Tuya Connected"
                            else -> "Sign in to Tuya Cloud"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = when {
                            !accountState.isSdkConfigured -> "Add keys to local.properties & run scripts/setup_tuya.sh"
                            accountState.isLoggedIn -> accountState.userLabel ?: "Tap to switch homes"
                            else -> "Tap to sign in and discover your bulbs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (accountState.isLoggedIn) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Tuya devices",
                        tint = LunarCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveGradientLoopBanner(
    loop: ActiveGradientLoopState,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val liveColor = loop.currentColorArgb.toComposeColor()
    GlassCard(
        glowColors = listOf(liveColor) + loop.gradient.colors.map { it.toComposeColor() },
        isActive = !loop.isPaused,
        cornerRadius = 18.dp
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
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(liveColor)
                        .border(1.5.dp, Color.White, CircleShape)
                )
                Column {
                    Text(
                        text = "${loop.gradient.name} · ${if (loop.isPaused) "Paused" else "Live"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${loop.target.displayName} · ${loop.intervalMs}ms throttle",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (loop.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (loop.isPaused) "Resume gradient" else "Pause gradient",
                        tint = LunarCyan
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop gradient",
                        tint = LunarMagenta
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDevicesCard(
    accountState: TuyaAccountState,
    onOpenAccount: () -> Unit,
    onRefresh: () -> Unit
) {
    GlassCard(
        glowColors = listOf(LunarViolet, LunarCyan),
        isActive = false,
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = LunarCyan,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = if (accountState.isLoggedIn) {
                    "No smart lights found in this home"
                } else {
                    "Connect your Tuya Smart Life account"
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = if (accountState.isLoggedIn) {
                    "Make sure bulbs are paired in your Tuya home, or tap Refresh to reload."
                } else {
                    "Sign in with your Tuya account to load homes, rooms, groups, and live DP control."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Button(
                onClick = if (accountState.isLoggedIn) onRefresh else onOpenAccount,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunarCyan,
                    contentColor = Color(0xFF061018)
                )
            ) {
                Text(
                    text = if (accountState.isLoggedIn) "Refresh Home" else "Sign in with Tuya",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun PreShortcutChip(
    shortcut: PreShortcut,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val swatchColors = shortcut.previewColors.map { it.toComposeColor() }
    GlassCard(
        glowColors = swatchColors,
        isActive = isSelected,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val swatchBrush = if (swatchColors.size >= 2) {
                Brush.sweepGradient(swatchColors + swatchColors.first())
            } else {
                val c = swatchColors.firstOrNull() ?: LunarViolet
                Brush.linearGradient(listOf(c, c.copy(alpha = 0.7f)))
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(swatchBrush)
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )

            Column {
                Text(
                    text = shortcut.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = shortcut.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) LunarCyan else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RoomFilterPill(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (isSelected) {
                    Brush.horizontalGradient(
                        listOf(
                            LunarViolet.copy(alpha = 0.35f),
                            LunarCyan.copy(alpha = 0.25f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) LunarCyan.copy(alpha = 0.55f) else GlassBorderSoft,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) TextPrimary else TextSecondary
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) LunarCyan else TextMuted
        )
    }
}

@Composable
private fun DeviceControlCard(
    device: LightDevice,
    onTogglePower: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onKelvinChange: (Int) -> Unit
) {
    val glowColors = device.effectiveGlowColors.map { it.toComposeColor() }
    val primaryAccent = glowColors.firstOrNull() ?: TextMuted

    GlassCard(
        glowColors = glowColors,
        isActive = device.isOn,
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeBrush = if (device.isOn && glowColors.size >= 2) {
                    Brush.linearGradient(glowColors)
                } else if (device.isOn) {
                    Brush.linearGradient(listOf(primaryAccent, primaryAccent.copy(alpha = 0.65f)))
                } else {
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.05f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = deviceIcon(device.type),
                        contentDescription = null,
                        tint = if (device.isOn) Color(0xFF070912) else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Switch(
                    checked = device.isOn,
                    onCheckedChange = { onTogglePower() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = primaryAccent.copy(alpha = 0.8f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                        uncheckedBorderColor = GlassBorderSoft
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = device.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${device.roomName} · ${modeLabel(device)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (device.isOn) primaryAccent else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            var sliderBrightness by remember(device.id, device.brightness) {
                mutableFloatStateOf(device.brightness)
            }
            var sliderKelvin by remember(device.id, device.kelvin) {
                mutableFloatStateOf(device.kelvin.toFloat())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Bright",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "${(sliderBrightness * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }

            Slider(
                value = sliderBrightness,
                onValueChange = { sliderBrightness = it },
                onValueChangeFinished = { onBrightnessChange(sliderBrightness) },
                valueRange = 0.05f..1f,
                enabled = device.isOn,
                colors = SliderDefaults.colors(
                    thumbColor = if (device.isOn) primaryAccent else TextMuted,
                    activeTrackColor = primaryAccent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.height(30.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = LunarAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Kelvin",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "${sliderKelvin.roundToInt()}K",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF9B42),
                                Color(0xFFFFE4C4),
                                Color(0xFFD6EAFF)
                            )
                        )
                    )
            )

            Slider(
                value = sliderKelvin,
                onValueChange = { sliderKelvin = it },
                onValueChangeFinished = { onKelvinChange(sliderKelvin.roundToInt()) },
                valueRange = 2000f..6500f,
                enabled = device.isOn,
                colors = SliderDefaults.colors(
                    thumbColor = ColorUtils.kelvinToArgb(sliderKelvin.roundToInt()).toComposeColor(),
                    activeTrackColor = ColorUtils.kelvinToArgb(sliderKelvin.roundToInt()).toComposeColor(),
                    inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.height(30.dp)
            )
        }
    }
}

private fun modeLabel(device: LightDevice): String = when {
    !device.isOn -> "Off"
    device.mode == LightColorMode.GRADIENT_LOOP -> device.activeGradient?.name ?: "Gradient"
    device.mode == LightColorMode.WHITE_KELVIN -> "${device.kelvin}K"
    else -> ColorUtils.formatHex(device.colorArgb)
}

private fun deviceIcon(type: DeviceType): ImageVector = when (type) {
    DeviceType.BULB -> Icons.Rounded.Lightbulb
    DeviceType.LIGHT_STRIP -> Icons.Rounded.LinearScale
    DeviceType.FLOOR_LAMP -> Icons.Rounded.Weekend
    DeviceType.CEILING_LIGHT -> Icons.Rounded.Light
}
