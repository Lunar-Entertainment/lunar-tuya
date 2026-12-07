package com.lunarentertainment.lunartuya.ui.automations

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lunarentertainment.lunartuya.BuildConfig
import com.lunarentertainment.lunartuya.domain.model.AutomationEngine
import com.lunarentertainment.lunartuya.domain.model.AutomationRule
import com.lunarentertainment.lunartuya.domain.model.AutomationTrigger
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeAutomationSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeDeviceSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.ui.components.GlassCard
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

private val CadenceOptions = listOf("Every day", "Weekdays", "Weekends")
private val SunOffsetOptions = listOf(-30, 0, 15, 30)
private val GooglePhrasePresets = listOf(
    "Hey Google, cinema lights",
    "Hey Google, focus mode",
    "Hey Google, evening glow"
)

@Composable
fun AutomationsRoute(
    onAmbientColorsChanged: (List<Color>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AutomationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.builderAmbientColors) {
        onAmbientColorsChanged(uiState.builderAmbientColors.map { it.toComposeColor() })
    }

    AutomationsScreen(
        uiState = uiState,
        onConnectGoogleHome = viewModel::connectGoogleHome,
        onRefreshGoogleHome = viewModel::refreshGoogleHome,
        onSelectGoogleHomeStructure = viewModel::selectGoogleHomeStructure,
        onConfigureBridge = viewModel::configureBridge,
        onSyncToGoogleHome = viewModel::syncToGoogleHome,
        onSelectEngine = viewModel::selectEngine,
        onSelectGoogleHomeTrigger = viewModel::selectGoogleHomeTrigger,
        onSelectSensorDevice = viewModel::selectSensorDevice,
        onDeleteGoogleHomeAutomation = viewModel::deleteGoogleHomeAutomation,
        onSelectTriggerKind = viewModel::selectTriggerKind,
        onAdjustTime = viewModel::adjustTime,
        onSelectDaysLabel = viewModel::setDaysLabel,
        onSelectSunOffset = viewModel::setSunOffset,
        onGooglePhraseChanged = viewModel::setGooglePhrase,
        onSelectActionKind = viewModel::selectActionKind,
        onSelectShortcut = viewModel::selectShortcut,
        onSelectGradient = viewModel::selectGradient,
        onSelectTarget = viewModel::selectTarget,
        onCustomNameChanged = viewModel::setCustomName,
        onCreateRule = viewModel::createRule,
        onToggleRule = viewModel::toggleRule,
        onDeleteRule = viewModel::deleteRule,
        onTriggerNow = viewModel::triggerNow,
        onDismissFeedback = viewModel::clearFeedback,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationsScreen(
    uiState: AutomationsUiState,
    onConnectGoogleHome: (ComponentActivity) -> Unit,
    onRefreshGoogleHome: () -> Unit,
    onSelectGoogleHomeStructure: (String) -> Unit,
    onConfigureBridge: (String, String) -> Unit,
    onSyncToGoogleHome: () -> Unit,
    onSelectEngine: (AutomationEngine) -> Unit,
    onSelectGoogleHomeTrigger: (GoogleHomeTriggerType) -> Unit,
    onSelectSensorDevice: (String) -> Unit,
    onDeleteGoogleHomeAutomation: (String, String) -> Unit,
    onSelectTriggerKind: (TriggerKind) -> Unit,
    onAdjustTime: (hourDelta: Int, minuteDelta: Int) -> Unit,
    onSelectDaysLabel: (String) -> Unit,
    onSelectSunOffset: (Int) -> Unit,
    onGooglePhraseChanged: (String) -> Unit,
    onSelectActionKind: (ActionKind) -> Unit,
    onSelectShortcut: (String) -> Unit,
    onSelectGradient: (String) -> Unit,
    onSelectTarget: (LightTarget) -> Unit,
    onCustomNameChanged: (String) -> Unit,
    onCreateRule: () -> Unit,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onTriggerNow: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val builderGlow = uiState.builderAmbientColors.map { it.toComposeColor() }
    val activity = LocalContext.current as? ComponentActivity
    var showBridgeDialog by remember { mutableStateOf(false) }
    var bridgeToken by remember { mutableStateOf(BuildConfig.LUNAR_BRIDGE_TOKEN) }

    if (showBridgeDialog) {
        BridgeConfigDialog(
            initialUrl = uiState.bridgeState.bridgeUrl,
            initialToken = bridgeToken,
            onDismiss = { showBridgeDialog = false },
            onSave = { url, token ->
                bridgeToken = token
                onConfigureBridge(url, token)
                showBridgeDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Easy Automations",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Visual triggers for shortcuts & rotating gradients",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LunarViolet.copy(alpha = 0.22f))
                        .border(1.dp, LunarViolet.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${uiState.rules.count { it.isEnabled }} active",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = uiState.feedbackMessage != null) {
                uiState.feedbackMessage?.let { msg ->
                    GlassCard(
                        glowColors = listOf(LunarEmerald),
                        isActive = true,
                        cornerRadius = 16.dp,
                        onClick = onDismissFeedback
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
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        item {
            GoogleHomeBridgeCard(
                googleHomeState = uiState.googleHomeState,
                bridgeState = uiState.bridgeState,
                canAuthorize = activity != null,
                onConnectGoogleHome = { activity?.let(onConnectGoogleHome) },
                onRefreshGoogleHome = onRefreshGoogleHome,
                onSelectStructure = onSelectGoogleHomeStructure,
                onOpenBridgeConfig = { showBridgeDialog = true },
                onSyncCatalog = onSyncToGoogleHome
            )
        }

        item {
            GlassCard(
                glowColors = builderGlow,
                isActive = builderGlow.isNotEmpty(),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AutomationEngine.entries.forEach { engine ->
                            val selected = uiState.selectedEngine == engine
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) LunarViolet.copy(alpha = 0.34f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectEngine(engine) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = engine.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }

                    SectionStepLabel(
                        step = "WHEN",
                        subtitle = if (uiState.selectedEngine == AutomationEngine.GOOGLE_HOME) {
                            "Choose a Google Home trigger"
                        } else {
                            "Choose a trigger"
                        }
                    )

                    if (uiState.selectedEngine == AutomationEngine.LOCAL) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TriggerKind.entries.forEach { kind ->
                                TriggerKindChip(
                                    kind = kind,
                                    selected = uiState.triggerKind == kind,
                                    onClick = { onSelectTriggerKind(kind) }
                                )
                            }
                        }

                        when (uiState.triggerKind) {
                            TriggerKind.TIME -> {
                                TimeTriggerEditor(
                                    hour = uiState.hour,
                                    minute = uiState.minute,
                                    daysLabel = uiState.daysLabel,
                                    onAdjustTime = onAdjustTime,
                                    onSelectDaysLabel = onSelectDaysLabel
                                )
                            }
                            TriggerKind.SUNRISE, TriggerKind.SUNSET -> {
                                SunOffsetEditor(
                                    eventName = uiState.triggerKind.label,
                                    selectedOffset = uiState.sunOffsetMinutes,
                                    onSelectOffset = onSelectSunOffset
                                )
                            }
                            TriggerKind.GOOGLE_HOME -> {
                                GoogleHomeTriggerEditor(
                                    phrase = uiState.googlePhrase,
                                    onPhraseChanged = onGooglePhraseChanged
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoogleHomeTriggerType.entries.forEach { gTrigger ->
                                val selected = uiState.googleHomeTriggerType == gTrigger
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) LunarCyan.copy(alpha = 0.26f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) LunarCyan.copy(alpha = 0.72f) else GlassBorderSoft,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectGoogleHomeTrigger(gTrigger) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val gIcon = when (gTrigger) {
                                        GoogleHomeTriggerType.PRESENCE_HOME,
                                        GoogleHomeTriggerType.PRESENCE_AWAY -> Icons.Rounded.Home
                                        GoogleHomeTriggerType.TIME_SCHEDULE -> Icons.Rounded.Schedule
                                        GoogleHomeTriggerType.SENSOR_MOTION,
                                        GoogleHomeTriggerType.SENSOR_CONTACT -> Icons.Rounded.Sensors
                                        GoogleHomeTriggerType.VOICE_PHRASE -> Icons.Rounded.Mic
                                    }
                                    Icon(
                                        imageVector = gIcon,
                                        contentDescription = null,
                                        tint = if (selected) LunarCyan else TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = gTrigger.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) TextPrimary else TextSecondary
                                    )
                                }
                            }
                        }

                        when (uiState.googleHomeTriggerType) {
                            GoogleHomeTriggerType.TIME_SCHEDULE -> {
                                TimeTriggerEditor(
                                    hour = uiState.hour,
                                    minute = uiState.minute,
                                    daysLabel = uiState.daysLabel,
                                    onAdjustTime = onAdjustTime,
                                    onSelectDaysLabel = onSelectDaysLabel
                                )
                            }
                            GoogleHomeTriggerType.VOICE_PHRASE -> {
                                GoogleHomeTriggerEditor(
                                    phrase = uiState.googlePhrase,
                                    onPhraseChanged = onGooglePhraseChanged
                                )
                            }
                            GoogleHomeTriggerType.SENSOR_MOTION,
                            GoogleHomeTriggerType.SENSOR_CONTACT -> {
                                SensorPickerRow(
                                    triggerType = uiState.googleHomeTriggerType,
                                    devices = uiState.googleHomeState.devices,
                                    selectedSensorId = uiState.selectedSensorDeviceId,
                                    onSelectSensor = onSelectSensorDevice
                                )
                            }
                            GoogleHomeTriggerType.PRESENCE_HOME,
                            GoogleHomeTriggerType.PRESENCE_AWAY -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .border(1.dp, GlassBorderSoft, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Uses HomeClient Structure Home/Away presence events.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    ConnectorDivider(label = "THEN RUN")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ActionKind.entries.forEach { kind ->
                            val selected = uiState.actionKind == kind
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) LunarCyan.copy(alpha = 0.28f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectActionKind(kind) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.actionKind == ActionKind.PRE_SHORTCUT) {
                            items(uiState.availableShortcuts, key = { it.id }) { shortcut ->
                                ActionOptionChip(
                                    label = shortcut.name,
                                    colors = shortcut.previewColors.map { it.toComposeColor() },
                                    selected = shortcut.id == uiState.selectedShortcutId,
                                    onClick = { onSelectShortcut(shortcut.id) }
                                )
                            }
                        } else {
                            items(uiState.availableGradients, key = { it.id }) { gradient ->
                                ActionOptionChip(
                                    label = gradient.name,
                                    colors = gradient.colors.map { it.toComposeColor() },
                                    selected = gradient.id == uiState.selectedGradientId,
                                    onClick = { onSelectGradient(gradient.id) }
                                )
                            }
                        }
                    }

                    ConnectorDivider(
                        label = if (uiState.selectedEngine == AutomationEngine.GOOGLE_HOME) {
                            "VIRTUAL DEVICE"
                        } else {
                            "ON TARGET"
                        }
                    )

                    if (uiState.selectedEngine == AutomationEngine.GOOGLE_HOME) {
                        val virtualLabel = if (uiState.actionKind == ActionKind.PRE_SHORTCUT) {
                            "scene:${uiState.selectedShortcutId ?: "none"}"
                        } else {
                            "gradient:${uiState.selectedGradientId ?: "none"}"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LunarCyan.copy(alpha = 0.12f))
                                .border(1.dp, LunarCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = LunarCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Google Home target: $virtualLabel → Lunar Tuya Bridge",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.availableTargets, key = { it.id }) { target ->
                                val selected = target.id == uiState.selectedTarget?.id
                                val text = when (target) {
                                    is LightTarget.RoomGroup -> "${target.displayName} (${target.deviceCount})"
                                    is LightTarget.SingleDevice -> target.displayName
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) LunarViolet.copy(alpha = 0.30f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) LunarViolet.copy(alpha = 0.75f) else GlassBorderSoft,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectTarget(target) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) TextPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.customName,
                        onValueChange = onCustomNameChanged,
                        label = { Text("Rule name (optional)") },
                        placeholder = { Text("Auto-generated if left blank") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = onCreateRule,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunarCyan,
                            contentColor = Color(0xFF061018)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.selectedEngine == AutomationEngine.GOOGLE_HOME) {
                                "Bind Google Home Rule"
                            } else {
                                "Create Automation"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        if (uiState.googleHomeState.nativeAutomations.isNotEmpty()) {
            item {
                Text(
                    text = "Google Home Native Automations",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(uiState.googleHomeState.nativeAutomations, key = { "gh_${it.id}" }) { ghRule ->
                GoogleHomeAutomationCard(
                    automation = ghRule,
                    onDelete = { onDeleteGoogleHomeAutomation(ghRule.structureId, ghRule.id) }
                )
            }
        }

        item {
            Text(
                text = "Saved Rules",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(uiState.rules, key = { it.id }) { rule ->
            AutomationRuleCard(
                rule = rule,
                onToggle = { onToggleRule(rule.id) },
                onTriggerNow = { onTriggerNow(rule.id) },
                onDelete = { onDeleteRule(rule.id) }
            )
        }
    }
}

@Composable
private fun SectionStepLabel(step: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(LunarCyan.copy(alpha = 0.22f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = step,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = LunarCyan
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
    }
}

@Composable
private fun ConnectorDivider(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = GlassBorderSoft
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = LunarViolet,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = GlassBorderSoft
        )
    }
}

@Composable
private fun TriggerKindChip(
    kind: TriggerKind,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (kind) {
        TriggerKind.TIME -> Icons.Rounded.Schedule
        TriggerKind.SUNRISE -> Icons.Rounded.WbSunny
        TriggerKind.SUNSET -> Icons.Rounded.NightsStay
        TriggerKind.GOOGLE_HOME -> Icons.Rounded.Mic
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) LunarViolet.copy(alpha = 0.28f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 1.dp,
                color = if (selected) LunarViolet.copy(alpha = 0.75f) else GlassBorderSoft,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) LunarCyan else TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = kind.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun TimeTriggerEditor(
    hour: Int,
    minute: Int,
    daysLabel: String,
    onAdjustTime: (hourDelta: Int, minuteDelta: Int) -> Unit,
    onSelectDaysLabel: (String) -> Unit
) {
    val hh = hour.toString().padStart(2, '0')
    val mm = minute.toString().padStart(2, '0')
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepButton(icon = Icons.Rounded.Remove, contentDesc = "Subtract 15m") {
                    onAdjustTime(0, -15)
                }
                Text(
                    text = "$hh:$mm",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                StepButton(icon = Icons.Rounded.Add, contentDesc = "Add 15m") {
                    onAdjustTime(0, 15)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CadenceOptions.forEach { option ->
                    val selected = option == daysLabel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) LunarCyan.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.06f)
                            )
                            .clickable { onSelectDaysLabel(option) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) TextPrimary else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, GlassBorderSoft, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = TextPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SunOffsetEditor(
    eventName: String,
    selectedOffset: Int,
    onSelectOffset: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SunOffsetOptions.forEach { offset ->
            val label = when {
                offset == 0 -> "At $eventName"
                offset > 0 -> "+${offset}m"
                else -> "${offset}m"
            }
            val selected = offset == selectedOffset
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) LunarAmber.copy(alpha = 0.24f)
                        else Color.White.copy(alpha = 0.06f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) LunarAmber.copy(alpha = 0.7f) else GlassBorderSoft,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectOffset(offset) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TextPrimary else TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoogleHomeTriggerEditor(
    phrase: String,
    onPhraseChanged: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GooglePhrasePresets.forEach { preset ->
                val selected = preset == phrase
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) LunarMagenta.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) LunarMagenta.copy(alpha = 0.6f) else GlassBorderSoft,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onPhraseChanged(preset) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) TextPrimary else TextSecondary
                    )
                }
            }
        }
        OutlinedTextField(
            value = phrase,
            onValueChange = onPhraseChanged,
            label = { Text("Google Home voice command") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ActionOptionChip(
    label: String,
    colors: List<Color>,
    selected: Boolean,
    onClick: () -> Unit
) {
    val swatchBrush = if (colors.size >= 2) {
        Brush.sweepGradient(colors + colors.first())
    } else {
        val c = colors.firstOrNull() ?: LunarViolet
        Brush.linearGradient(listOf(c, c.copy(alpha = 0.7f)))
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Color.White.copy(alpha = 0.14f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 1.dp,
                color = if (selected) LunarCyan.copy(alpha = 0.7f) else GlassBorderSoft,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(swatchBrush)
                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun AutomationRuleCard(
    rule: AutomationRule,
    onToggle: () -> Unit,
    onTriggerNow: () -> Unit,
    onDelete: () -> Unit
) {
    val glowColors = rule.action.previewColors.map { it.toComposeColor() }
    val primaryAccent = glowColors.firstOrNull() ?: LunarViolet

    GlassCard(
        glowColors = glowColors,
        isActive = rule.isEnabled,
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val triggerIcon = when (rule.trigger) {
                        is AutomationTrigger.ScheduledTime -> Icons.Rounded.Schedule
                        is AutomationTrigger.Sunrise -> Icons.Rounded.WbSunny
                        is AutomationTrigger.Sunset -> Icons.Rounded.NightsStay
                        is AutomationTrigger.GoogleHomePhrase -> Icons.Rounded.Mic
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(primaryAccent.copy(alpha = if (rule.isEnabled) 0.28f else 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = triggerIcon,
                            contentDescription = null,
                            tint = if (rule.isEnabled) primaryAccent else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = rule.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = rule.trigger.summaryLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = primaryAccent.copy(alpha = 0.78f),
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
                        uncheckedBorderColor = GlassBorderSoft
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Run: ${rule.action.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "On: ${rule.target.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onTriggerNow) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = LunarCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Test Run",
                            style = MaterialTheme.typography.labelMedium,
                            color = LunarCyan
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete automation",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            rule.lastTriggeredLabel?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = LunarEmerald
                )
            }
        }
    }
}

@Composable
private fun GoogleHomeBridgeCard(
    googleHomeState: GoogleHomeConnectionState,
    bridgeState: BridgeConnectionState,
    canAuthorize: Boolean,
    onConnectGoogleHome: () -> Unit,
    onRefreshGoogleHome: () -> Unit,
    onSelectStructure: (String) -> Unit,
    onOpenBridgeConfig: () -> Unit,
    onSyncCatalog: () -> Unit
) {
    val accent = when {
        bridgeState.isConnected -> LunarEmerald
        googleHomeState.isAuthorized -> LunarCyan
        else -> LunarViolet
    }

    GlassCard(
        glowColors = listOf(accent, LunarMagenta),
        isActive = googleHomeState.isAuthorized || bridgeState.isConnected,
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = LunarCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Google Home & Virtual Bridge",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (googleHomeState.isSdk17Installed) {
                                "Home APIs SDK 17 active"
                            } else {
                                "Fallback mode · run setup_google_home.sh for SDK 17"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (googleHomeState.isAuthorized) LunarEmerald.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (googleHomeState.isAuthorized) LunarEmerald.copy(alpha = 0.55f) else GlassBorderSoft,
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (googleHomeState.isAuthorized) {
                            googleHomeState.accountEmail ?: "Connected"
                        } else {
                            "Offline"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (googleHomeState.isAuthorized) LunarEmerald else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (googleHomeState.structures.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(googleHomeState.structures, key = { it.id }) { structure ->
                        val selected = structure.id == googleHomeState.selectedStructureId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) LunarCyan.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) LunarCyan.copy(alpha = 0.65f) else GlassBorderSoft,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectStructure(structure.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${structure.name} (${structure.deviceCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onConnectGoogleHome,
                    enabled = canAuthorize && !googleHomeState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (googleHomeState.isAuthorized) "Re-authorize" else "Connect Google Home",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshGoogleHome,
                    enabled = !googleHomeState.isLoading
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Google Home structures",
                        tint = LunarCyan
                    )
                }
            }

            HorizontalDivider(color = GlassBorderSoft)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dotColor = when {
                        bridgeState.isConnected -> LunarEmerald
                        bridgeState.bridgeUrl.isNotBlank() -> LunarAmber
                        else -> TextMuted
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column {
                        Text(
                            text = when {
                                bridgeState.isConnected -> "Bridge Live"
                                bridgeState.bridgeUrl.isNotBlank() -> "Bridge Offline (Reconnecting)"
                                else -> "Fulfillment Bridge Unconfigured"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        val detail = bridgeState.errorMessage
                            ?: bridgeState.lastCommandLabel
                            ?: bridgeState.lastSyncLabel
                            ?: bridgeState.bridgeUrl.ifBlank { "Point to your Node fulfillment server" }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bridgeState.errorMessage != null) LunarMagenta else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpenBridgeConfig) {
                        Text(
                            text = "Configure",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                    TextButton(onClick = onSyncCatalog) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = LunarCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sync",
                            style = MaterialTheme.typography.labelMedium,
                            color = LunarCyan
                        )
                    }
                }
            }

            googleHomeState.statusMessage?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            googleHomeState.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = LunarMagenta
                )
            }
        }
    }
}

@Composable
private fun SensorPickerRow(
    triggerType: GoogleHomeTriggerType,
    devices: List<GoogleHomeDeviceSummary>,
    selectedSensorId: String?,
    onSelectSensor: (String) -> Unit
) {
    val matchingSensors = devices.filter { device ->
        when (triggerType) {
            GoogleHomeTriggerType.SENSOR_MOTION -> device.supportsOccupancy
            GoogleHomeTriggerType.SENSOR_CONTACT -> device.supportsContact
            else -> false
        }
    }

    if (matchingSensors.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, GlassBorderSoft, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = "No matching Google Home sensors found yet — connect Google Home and refresh.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matchingSensors, key = { it.id }) { sensor ->
                val selected = sensor.id == selectedSensorId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) LunarCyan.copy(alpha = 0.24f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) LunarCyan.copy(alpha = 0.7f) else GlassBorderSoft,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectSensor(sensor.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = sensor.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) TextPrimary else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleHomeAutomationCard(
    automation: GoogleHomeAutomationSummary,
    onDelete: () -> Unit
) {
    GlassCard(
        glowColors = listOf(LunarCyan, LunarMagenta),
        isActive = automation.isActive,
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = automation.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${automation.triggerLabel} → ${automation.targetDeviceName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LunarCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = automation.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete Google Home automation",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BridgeConfigDialog(
    initialUrl: String,
    initialToken: String,
    onDismiss: () -> Unit,
    onSave: (url: String, token: String) -> Unit
) {
    var urlText by remember(initialUrl) {
        mutableStateOf(initialUrl.ifBlank { "http://10.0.2.2:8080" })
    }
    var tokenText by remember(initialToken) { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Fulfillment Bridge") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Connect this device to your self-hosted Lunar Tuya Google Home fulfillment server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("Bridge URL") },
                    placeholder = { Text("http://10.0.2.2:8080") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it },
                    label = { Text("Bridge Secret Token") },
                    placeholder = { Text("Optional bearer token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(urlText.trim(), tokenText.trim()) }) {
                Text("Save & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

