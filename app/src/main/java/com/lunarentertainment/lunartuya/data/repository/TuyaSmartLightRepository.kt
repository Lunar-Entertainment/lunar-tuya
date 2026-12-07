package com.lunarentertainment.lunartuya.data.repository

import com.lunarentertainment.lunartuya.data.googlehome.BridgeCommand
import com.lunarentertainment.lunartuya.data.googlehome.LunarBridgeClient
import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.data.tuya.TuyaDeviceEvent
import com.lunarentertainment.lunartuya.data.tuya.TuyaDpCodec
import com.lunarentertainment.lunartuya.data.tuya.TuyaSdkGateway
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.AutomationAction
import com.lunarentertainment.lunartuya.domain.model.AutomationRule
import com.lunarentertainment.lunartuya.domain.model.AutomationTrigger
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.ShortcutAction
import com.lunarentertainment.lunartuya.domain.model.TuyaAccountState
import com.lunarentertainment.lunartuya.domain.repository.SmartLightRepository
import com.lunarentertainment.lunartuya.service.GradientLoopController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TuyaSmartLightRepository internal constructor(
    private val sdkGateway: TuyaSdkGateway,
    private val gradientLoopController: GradientLoopController,
    private val bridgeClient: LunarBridgeClient,
    eventDispatcher: CoroutineDispatcher
) : SmartLightRepository {

    @Inject
    constructor(
        sdkGateway: TuyaSdkGateway,
        gradientLoopController: GradientLoopController,
        bridgeClient: LunarBridgeClient
    ) : this(sdkGateway, gradientLoopController, bridgeClient, Dispatchers.IO)

    private val idCounter = AtomicInteger(100)
    private val repoScope = CoroutineScope(SupervisorJob() + eventDispatcher)
    private val deviceMappings = MutableStateFlow<Map<String, DeviceDpMapping>>(emptyMap())

    private val auroraLoop = GradientLoop(
        id = "grad_aurora",
        name = "Aurora Loop",
        colors = listOf(0xFF7B61FFL, 0xFF00E5FFL, 0xFF00FFA3L),
        speed = 0.45f,
        smoothness = 0.88f
    )

    private val sunsetEmber = GradientLoop(
        id = "grad_sunset",
        name = "Sunset Ember",
        colors = listOf(0xFFFF5E62L, 0xFFFF9966L, 0xFFFF3CACL),
        speed = 0.35f,
        smoothness = 0.85f
    )

    private val lunarNebula = GradientLoop(
        id = "grad_nebula",
        name = "Lunar Nebula",
        colors = listOf(0xFF8E2DE2L, 0xFF4A00E0L, 0xFF00D2FFL, 0xFFFF4B8BL),
        speed = 0.55f,
        smoothness = 0.92f
    )

    private val _accountState = MutableStateFlow(
        TuyaAccountState(
            isSdkConfigured = sdkGateway.isSdkConfigured,
            isLoggedIn = sdkGateway.isLoggedIn,
            userLabel = sdkGateway.currentUserLabel
        )
    )

    private val _devices = MutableStateFlow<List<LightDevice>>(emptyList())
    private val _groups = MutableStateFlow<List<LightGroup>>(emptyList())
    private val _savedGradients = MutableStateFlow(listOf(auroraLoop, sunsetEmber, lunarNebula))
    private val _preShortcuts = MutableStateFlow(
        listOf(
            PreShortcut(
                id = "sc_aurora",
                name = "Aurora Loop",
                subtitle = "Gradient",
                action = ShortcutAction.GradientScene(auroraLoop, brightness = 0.88f),
                previewColors = auroraLoop.colors
            ),
            PreShortcut(
                id = "sc_sunset",
                name = "Sunset Ember",
                subtitle = "Gradient",
                action = ShortcutAction.GradientScene(sunsetEmber, brightness = 0.82f),
                previewColors = sunsetEmber.colors
            ),
            PreShortcut(
                id = "sc_focus",
                name = "Crisp Focus",
                subtitle = "5400K",
                action = ShortcutAction.WhiteScene(kelvin = 5400, brightness = 0.95f),
                previewColors = listOf(0xFFF3F7FFL)
            ),
            PreShortcut(
                id = "sc_cyber",
                name = "Cyber Pulse",
                subtitle = "Color",
                action = ShortcutAction.SolidColor(argb = 0xFF00E5FFL, brightness = 0.85f),
                previewColors = listOf(0xFF00E5FFL)
            ),
            PreShortcut(
                id = "sc_lounge",
                name = "Warm Lounge",
                subtitle = "2400K",
                action = ShortcutAction.WhiteScene(kelvin = 2400, brightness = 0.62f),
                previewColors = listOf(0xFFFFB469L)
            ),
            PreShortcut(
                id = "sc_nebula",
                name = "Lunar Nebula",
                subtitle = "Gradient",
                action = ShortcutAction.GradientScene(lunarNebula, brightness = 0.90f),
                previewColors = lunarNebula.colors
            )
        )
    )
    private val _automations = MutableStateFlow<List<AutomationRule>>(emptyList())
    private val _activeShortcutId = MutableStateFlow<String?>(null)

    override val accountState: Flow<TuyaAccountState> = _accountState.asStateFlow()
    override val bridgeState: Flow<BridgeConnectionState> = bridgeClient.bridgeState
    override val activeGradientLoop: Flow<ActiveGradientLoopState?> = gradientLoopController.activeLoop
    override val devices: Flow<List<LightDevice>> = _devices.asStateFlow()
    override val groups: Flow<List<LightGroup>> = _groups.asStateFlow()
    override val preShortcuts: Flow<List<PreShortcut>> = _preShortcuts.asStateFlow()
    override val savedGradients: Flow<List<GradientLoop>> = _savedGradients.asStateFlow()
    override val automations: Flow<List<AutomationRule>> = _automations.asStateFlow()
    override val activeShortcutId: Flow<String?> = _activeShortcutId.asStateFlow()

    init {
        observeSdkDeviceEvents()
        observeBridgeCommands()
        observeLoopForBridgeReport()
        if (sdkGateway.isSdkConfigured && sdkGateway.isLoggedIn) {
            repoScope.launch {
                refreshHomesAndDevices()
            }
        }
    }

    private fun observeSdkDeviceEvents() {
        repoScope.launch {
            sdkGateway.deviceEvents.collect { event ->
                when (event) {
                    is TuyaDeviceEvent.DpUpdated -> {
                        val mapping = deviceMappings.value[event.deviceId] ?: DeviceDpMapping()
                        _devices.update { list ->
                            list.map { device ->
                                if (device.id == event.deviceId) {
                                    TuyaDpCodec.applyDpsToDevice(device, event.dps, mapping)
                                } else {
                                    device
                                }
                            }
                        }
                    }
                    is TuyaDeviceEvent.StatusChanged -> {
                        _devices.update { list ->
                            list.map { device ->
                                if (device.id == event.deviceId) {
                                    device.copy(isOnline = event.isOnline)
                                } else {
                                    device
                                }
                            }
                        }
                    }
                    is TuyaDeviceEvent.DeviceRemoved -> {
                        _devices.update { list -> list.filterNot { it.id == event.deviceId } }
                    }
                }
            }
        }
    }

    override suspend fun loginWithEmail(
        countryCode: String,
        email: String,
        password: String
    ): Result<Unit> {
        _accountState.update { it.copy(isLoading = true, errorMessage = null) }
        val result = sdkGateway.loginWithEmail(countryCode, email, password)
        return result.fold(
            onSuccess = { label ->
                _accountState.update {
                    it.copy(
                        isSdkConfigured = sdkGateway.isSdkConfigured,
                        isLoggedIn = true,
                        userLabel = label,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                refreshHomesAndDevices()
            },
            onFailure = { error ->
                _accountState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Tuya login failed"
                    )
                }
                Result.failure(error)
            }
        )
    }

    override suspend fun loginWithPhone(
        countryCode: String,
        phone: String,
        password: String
    ): Result<Unit> {
        _accountState.update { it.copy(isLoading = true, errorMessage = null) }
        val result = sdkGateway.loginWithPhone(countryCode, phone, password)
        return result.fold(
            onSuccess = { label ->
                _accountState.update {
                    it.copy(
                        isSdkConfigured = sdkGateway.isSdkConfigured,
                        isLoggedIn = true,
                        userLabel = label,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                refreshHomesAndDevices()
            },
            onFailure = { error ->
                _accountState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Tuya login failed"
                    )
                }
                Result.failure(error)
            }
        )
    }

    override suspend fun logout(): Result<Unit> {
        gradientLoopController.stopLoop()
        val result = sdkGateway.logout()
        _devices.value = emptyList()
        _groups.value = emptyList()
        deviceMappings.value = emptyMap()
        _activeShortcutId.value = null
        _accountState.value = TuyaAccountState(
            isSdkConfigured = sdkGateway.isSdkConfigured,
            isLoggedIn = false,
            userLabel = null
        )
        return result
    }

    override suspend fun refreshHomesAndDevices(): Result<Unit> {
        if (!sdkGateway.isSdkConfigured || !sdkGateway.isLoggedIn) {
            return Result.failure(IllegalStateException("Not signed in to Tuya"))
        }
        _accountState.update { it.copy(isLoading = true, errorMessage = null) }
        val homesResult = sdkGateway.queryHomeList()
        return homesResult.fold(
            onSuccess = { homes ->
                val targetHomeId = _accountState.value.currentHomeId
                    ?.takeIf { existing -> homes.any { it.homeId == existing } }
                    ?: homes.firstOrNull()?.homeId

                _accountState.update {
                    it.copy(
                        availableHomes = homes,
                        currentHomeId = targetHomeId,
                        currentHomeName = homes.find { h -> h.homeId == targetHomeId }?.name
                    )
                }

                if (targetHomeId != null) {
                    selectHome(targetHomeId)
                } else {
                    _devices.value = emptyList()
                    _groups.value = emptyList()
                    _accountState.update { it.copy(isLoading = false) }
                    Result.success(Unit)
                }
            },
            onFailure = { error ->
                _accountState.update {
                    it.copy(isLoading = false, errorMessage = error.message)
                }
                Result.failure(error)
            }
        )
    }

    override suspend fun selectHome(homeId: Long): Result<Unit> {
        val previousHomeId = _accountState.value.currentHomeId
        if (previousHomeId != null && previousHomeId != homeId) {
            stopActiveGradientLoop()
        }
        _accountState.update { it.copy(isLoading = true, errorMessage = null) }
        val detailResult = sdkGateway.loadHomeDetail(homeId)
        return detailResult.fold(
            onSuccess = { snapshot ->
                deviceMappings.value = snapshot.deviceMappings
                _devices.value = snapshot.devices
                _groups.value = snapshot.groups
                _accountState.update {
                    it.copy(
                        isSdkConfigured = sdkGateway.isSdkConfigured,
                        isLoggedIn = sdkGateway.isLoggedIn,
                        userLabel = sdkGateway.currentUserLabel ?: it.userLabel,
                        currentHomeId = snapshot.homeId,
                        currentHomeName = snapshot.homeName,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                Result.success(Unit)
            },
            onFailure = { error ->
                _accountState.update {
                    it.copy(isLoading = false, errorMessage = error.message)
                }
                Result.failure(error)
            }
        )
    }

    override suspend fun toggleDevicePower(deviceId: String) {
        val current = _devices.value.find { it.id == deviceId } ?: return
        setDevicePower(deviceId, !current.isOn)
    }

    override suspend fun setDevicePower(deviceId: String, isOn: Boolean) {
        if (!isOn) {
            stopLoopIfDeviceAffected(setOf(deviceId))
        }
        _devices.update { list ->
            list.map { device ->
                if (device.id == deviceId) device.copy(isOn = isOn) else device
            }
        }
        val mapping = deviceMappings.value[deviceId] ?: DeviceDpMapping()
        val dpsJson = TuyaDpCodec.buildPowerDpsJson(isOn = isOn, mapping = mapping)
        sdkGateway.publishDeviceDps(deviceId, dpsJson)
    }

    override suspend fun setAllPower(isOn: Boolean) {
        if (!isOn) {
            gradientLoopController.stopLoop()
            clearDeviceGradientMode(null)
            _activeShortcutId.value = null
        }
        val currentDevices = _devices.value
        if (currentDevices.isEmpty()) return
        _devices.update { list -> list.map { it.copy(isOn = isOn) } }

        val allGroup = _groups.value.firstOrNull { g ->
            g.tuyaGroupId != null && currentDevices.all { it.id in g.deviceIds }
        }
        if (allGroup != null) {
            val mapping = currentDevices.firstOrNull()?.let { deviceMappings.value[it.id] }
                ?: DeviceDpMapping()
            sdkGateway.publishGroupDps(
                allGroup.tuyaGroupId!!,
                TuyaDpCodec.buildPowerDpsJson(isOn, mapping)
            )
        } else {
            currentDevices.forEach { device ->
                val mapping = deviceMappings.value[device.id] ?: DeviceDpMapping()
                sdkGateway.publishDeviceDps(
                    device.id,
                    TuyaDpCodec.buildPowerDpsJson(isOn, mapping)
                )
            }
        }
    }

    override suspend fun setDeviceBrightness(deviceId: String, brightness: Float) {
        val clamped = brightness.coerceIn(0.05f, 1f)
        val device = _devices.value.find { it.id == deviceId }
        _devices.update { list ->
            list.map { item ->
                if (item.id == deviceId) item.copy(brightness = clamped) else item
            }
        }
        val mapping = deviceMappings.value[deviceId] ?: DeviceDpMapping()
        val dpsJson = if (device?.mode == LightColorMode.COLOR || device?.mode == LightColorMode.GRADIENT_LOOP) {
            TuyaDpCodec.buildColorDpsJsonFromArgb(
                argb = device.colorArgb,
                brightness = clamped,
                mapping = mapping,
                turnOn = false
            )
        } else {
            TuyaDpCodec.buildBrightnessDpsJson(
                brightness = clamped,
                mapping = mapping,
                turnOn = false
            )
        }
        sdkGateway.publishDeviceDps(deviceId, dpsJson)
    }

    override suspend fun setDeviceKelvin(deviceId: String, kelvin: Int) {
        stopLoopIfDeviceAffected(setOf(deviceId))
        val clamped = kelvin.coerceIn(2000, 6500)
        val existing = _devices.value.find { it.id == deviceId }
        _devices.update { list ->
            list.map { device ->
                if (device.id == deviceId) {
                    device.copy(
                        isOn = true,
                        kelvin = clamped,
                        mode = LightColorMode.WHITE_KELVIN,
                        activeGradient = null
                    )
                } else {
                    device
                }
            }
        }
        _activeShortcutId.value = null
        val mapping = deviceMappings.value[deviceId] ?: DeviceDpMapping()
        val dpsJson = TuyaDpCodec.buildKelvinDpsJson(
            kelvin = clamped,
            brightness = existing?.brightness,
            mapping = mapping,
            turnOn = true
        )
        sdkGateway.publishDeviceDps(deviceId, dpsJson)
    }

    override suspend fun setDeviceColor(deviceId: String, argb: Long) {
        stopLoopIfDeviceAffected(setOf(deviceId))
        val existing = _devices.value.find { it.id == deviceId }
        _devices.update { list ->
            list.map { device ->
                if (device.id == deviceId) {
                    device.copy(
                        isOn = true,
                        colorArgb = argb,
                        mode = LightColorMode.COLOR,
                        activeGradient = null
                    )
                } else {
                    device
                }
            }
        }
        _activeShortcutId.value = null
        val mapping = deviceMappings.value[deviceId] ?: DeviceDpMapping()
        val dpsJson = TuyaDpCodec.buildColorDpsJsonFromArgb(
            argb = argb,
            brightness = existing?.brightness ?: 0.85f,
            mapping = mapping,
            turnOn = true
        )
        sdkGateway.publishDeviceDps(deviceId, dpsJson)
    }

    override suspend fun applyPreShortcut(shortcutId: String, target: LightTarget?) {
        val shortcut = _preShortcuts.value.find { it.id == shortcutId } ?: return
        val targetDeviceIds = resolveTargetDeviceIds(target)

        if (shortcut.action is ShortcutAction.GradientScene) {
            val resolvedTarget = target ?: _groups.value.firstOrNull()?.let { group ->
                LightTarget.RoomGroup(
                    groupId = group.id,
                    displayName = group.name,
                    deviceCount = group.deviceIds.size,
                    tuyaGroupId = group.tuyaGroupId
                )
            } ?: defaultBridgeTarget()
            startBridgeGradientLoop(
                gradient = shortcut.action.gradient,
                target = resolvedTarget,
                brightness = shortcut.action.brightness
            )
            _activeShortcutId.value = shortcut.id
            return
        }

        stopLoopIfDeviceAffected(targetDeviceIds)

        _devices.update { list ->
            list.map { device ->
                if (device.id !in targetDeviceIds) {
                    device
                } else {
                    when (val action = shortcut.action) {
                        is ShortcutAction.SolidColor -> device.copy(
                            isOn = true,
                            brightness = action.brightness,
                            colorArgb = action.argb,
                            mode = LightColorMode.COLOR,
                            activeGradient = null
                        )
                        is ShortcutAction.WhiteScene -> device.copy(
                            isOn = true,
                            brightness = action.brightness,
                            kelvin = action.kelvin,
                            mode = LightColorMode.WHITE_KELVIN,
                            activeGradient = null
                        )
                        is ShortcutAction.GradientScene -> device
                    }
                }
            }
        }
        _activeShortcutId.value = shortcut.id

        val tuyaGroupId = (target as? LightTarget.RoomGroup)?.tuyaGroupId
        if (tuyaGroupId != null) {
            val mapping = targetDeviceIds.firstOrNull()?.let { deviceMappings.value[it] } ?: DeviceDpMapping()
            val dpsJson = buildShortcutDpsJson(shortcut.action, mapping)
            if (dpsJson != null) {
                sdkGateway.publishGroupDps(tuyaGroupId, dpsJson)
            }
        } else {
            targetDeviceIds.forEach { devId ->
                val mapping = deviceMappings.value[devId] ?: DeviceDpMapping()
                val dpsJson = buildShortcutDpsJson(shortcut.action, mapping)
                if (dpsJson != null) {
                    sdkGateway.publishDeviceDps(devId, dpsJson)
                }
            }
        }
    }

    override suspend fun applyGradientLoop(gradient: GradientLoop, target: LightTarget) {
        val targetDeviceIds = resolveTargetDeviceIds(target)
        _devices.update { list ->
            list.map { device ->
                if (device.id in targetDeviceIds) {
                    device.copy(
                        isOn = true,
                        mode = LightColorMode.GRADIENT_LOOP,
                        activeGradient = gradient,
                        colorArgb = gradient.colors.first()
                    )
                } else {
                    device
                }
            }
        }
        _activeShortcutId.value = null

        val avgBrightness = _devices.value
            .filter { it.id in targetDeviceIds }
            .map { it.brightness }
            .average()
            .takeIf { !it.isNaN() }
            ?.toFloat()
            ?: 0.85f

        gradientLoopController.startLoop(
            gradient = gradient,
            target = target,
            deviceIds = targetDeviceIds.toList(),
            brightness = avgBrightness,
            dpMappings = deviceMappings.value
        )
    }

    override suspend fun toggleActiveGradientLoopPause() {
        gradientLoopController.togglePause()
    }

    override suspend fun stopActiveGradientLoop() {
        val affectedIds = gradientLoopController.activeLoop.value?.target?.let(::resolveTargetDeviceIds)
        gradientLoopController.stopLoop()
        clearDeviceGradientMode(affectedIds)
    }

    override suspend fun saveGradientAsShortcut(
        name: String,
        gradient: GradientLoop
    ): PreShortcut {
        val cleanName = name.trim().ifEmpty { "Custom Loop" }
        val idSuffix = idCounter.incrementAndGet()
        val savedLoop = gradient.copy(
            id = "grad_custom_$idSuffix",
            name = cleanName
        )
        val shortcut = PreShortcut(
            id = "sc_custom_$idSuffix",
            name = cleanName,
            subtitle = "Gradient · ${savedLoop.colors.size} stops",
            action = ShortcutAction.GradientScene(savedLoop, brightness = 0.9f),
            previewColors = savedLoop.colors
        )
        _savedGradients.update { current -> listOf(savedLoop) + current }
        _preShortcuts.update { current -> listOf(shortcut) + current }
        if (bridgeClient.bridgeState.value.bridgeUrl.isNotBlank()) {
            repoScope.launch { syncCatalogToGoogleHome() }
        }
        return shortcut
    }

    override suspend fun createAutomation(
        name: String,
        trigger: AutomationTrigger,
        action: AutomationAction,
        target: LightTarget
    ): AutomationRule {
        val cleanName = name.trim().ifEmpty { "${action.label} · ${target.displayName}" }
        val rule = AutomationRule(
            id = "auto_${idCounter.incrementAndGet()}",
            name = cleanName,
            trigger = trigger,
            action = action,
            target = target,
            isEnabled = true
        )
        _automations.update { current -> listOf(rule) + current }
        return rule
    }

    override suspend fun toggleAutomation(ruleId: String) {
        _automations.update { list ->
            list.map { rule ->
                if (rule.id == ruleId) rule.copy(isEnabled = !rule.isEnabled) else rule
            }
        }
    }

    override suspend fun deleteAutomation(ruleId: String) {
        _automations.update { list -> list.filterNot { it.id == ruleId } }
    }

    override suspend fun triggerAutomationNow(ruleId: String) {
        val rule = _automations.value.find { it.id == ruleId } ?: return
        when (val action = rule.action) {
            is AutomationAction.RunPreShortcut -> {
                applyPreShortcut(action.shortcutId, rule.target)
            }
            is AutomationAction.RunGradientLoop -> {
                applyGradientLoop(action.gradient, rule.target)
            }
        }
        _automations.update { list ->
            list.map { item ->
                if (item.id == ruleId) {
                    item.copy(lastTriggeredLabel = "Triggered just now")
                } else {
                    item
                }
            }
        }
    }

    private fun buildShortcutDpsJson(
        action: ShortcutAction,
        mapping: DeviceDpMapping
    ): String? = when (action) {
        is ShortcutAction.SolidColor -> TuyaDpCodec.buildColorDpsJsonFromArgb(
            argb = action.argb,
            brightness = action.brightness,
            mapping = mapping,
            turnOn = true
        )
        is ShortcutAction.WhiteScene -> TuyaDpCodec.buildKelvinDpsJson(
            kelvin = action.kelvin,
            brightness = action.brightness,
            mapping = mapping,
            turnOn = true
        )
        is ShortcutAction.GradientScene -> null
    }

    private fun resolveTargetDeviceIds(target: LightTarget?): Set<String> = when (target) {
        null -> _devices.value.mapTo(mutableSetOf()) { it.id }
        is LightTarget.SingleDevice -> setOf(target.deviceId)
        is LightTarget.RoomGroup -> {
            _groups.value.find { it.id == target.groupId }?.deviceIds?.toSet()
                ?: emptySet()
        }
    }

    private fun stopLoopIfDeviceAffected(affectedIds: Set<String>) {
        val activeLoopTarget = gradientLoopController.activeLoop.value?.target ?: return
        val loopDeviceIds = resolveTargetDeviceIds(activeLoopTarget)
        if (affectedIds.any { it in loopDeviceIds } || _devices.value.isEmpty()) {
            gradientLoopController.stopLoop()
            clearDeviceGradientMode(loopDeviceIds)
        }
    }

    private fun clearDeviceGradientMode(affectedIds: Set<String>?) {
        _devices.update { list ->
            list.map { device ->
                if (affectedIds == null || device.id in affectedIds) {
                    device.copy(
                        activeGradient = null,
                        mode = if (device.mode == LightColorMode.GRADIENT_LOOP) {
                            LightColorMode.COLOR
                        } else {
                            device.mode
                        }
                    )
                } else {
                    device
                }
            }
        }
    }

    override fun configureBridge(bridgeUrl: String, bearerToken: String) {
        bridgeClient.configure(bridgeUrl, bearerToken)
    }

    override suspend fun syncCatalogToGoogleHome(): Result<Unit> {
        return bridgeClient.pushCatalog(
            shortcuts = _preShortcuts.value,
            gradients = _savedGradients.value,
            activeLoop = gradientLoopController.activeLoop.value
        )
    }

    private fun observeBridgeCommands() {
        repoScope.launch {
            bridgeClient.incomingCommands.collect { command ->
                when (command) {
                    is BridgeCommand.StartGradient -> {
                        val gradient = _savedGradients.value.find { it.id == command.gradientId }
                            ?: _preShortcuts.value
                                .mapNotNull { (it.action as? ShortcutAction.GradientScene)?.gradient }
                                .find { it.id == command.gradientId }
                            ?: return@collect
                        val target = gradientLoopController.activeLoop.value?.target ?: defaultBridgeTarget()
                        val brightness = command.brightness ?: 0.9f
                        startBridgeGradientLoop(gradient, target, brightness)
                    }
                    is BridgeCommand.StopGradient -> {
                        val active = gradientLoopController.activeLoop.value
                        if (command.gradientId.isBlank() || active?.gradient?.id == command.gradientId) {
                            stopActiveGradientLoop()
                        }
                    }
                    is BridgeCommand.SetGradientBrightness -> {
                        val gradient = gradientLoopController.activeLoop.value?.gradient
                            ?.takeIf { it.id == command.gradientId }
                            ?: _savedGradients.value.find { it.id == command.gradientId }
                            ?: return@collect
                        val target = gradientLoopController.activeLoop.value?.target ?: defaultBridgeTarget()
                        startBridgeGradientLoop(gradient, target, command.brightness)
                    }
                    is BridgeCommand.SetGradientColor -> {
                        val existing = gradientLoopController.activeLoop.value?.gradient
                            ?.takeIf { it.id == command.gradientId }
                            ?: _savedGradients.value.find { it.id == command.gradientId }
                            ?: return@collect
                        val primaryArgb = ColorUtils.hsvToArgb(
                            hue = command.hue,
                            saturation = command.saturation,
                            value = command.value
                        )
                        val updatedGradient = existing.copy(
                            colors = listOf(primaryArgb) + existing.colors.drop(1)
                        )
                        _savedGradients.update { list ->
                            list.map { if (it.id == updatedGradient.id) updatedGradient else it }
                        }
                        val target = gradientLoopController.activeLoop.value?.target ?: defaultBridgeTarget()
                        startBridgeGradientLoop(updatedGradient, target, command.value)
                    }
                    is BridgeCommand.ActivateScene -> {
                        val shortcut = _preShortcuts.value.find { it.id == command.shortcutId }
                            ?: return@collect
                        val target = if (shortcut.action is ShortcutAction.GradientScene) {
                            defaultBridgeTarget()
                        } else {
                            null
                        }
                        applyPreShortcut(command.shortcutId, target)
                    }
                }
            }
        }
    }

    private fun observeLoopForBridgeReport() {
        repoScope.launch {
            var lastReportedKey: Triple<String?, Boolean, Boolean>? = null
            gradientLoopController.activeLoop.collect { loop ->
                val key = Triple(loop?.gradient?.id, loop?.isRunning == true, loop?.isPaused == true)
                if (key == lastReportedKey) return@collect
                val hadPrevious = lastReportedKey != null
                lastReportedKey = key
                if (!hadPrevious && loop == null) return@collect
                if (bridgeClient.bridgeState.value.bridgeUrl.isNotBlank()) {
                    bridgeClient.reportState(loop, _savedGradients.value)
                }
            }
        }
    }

    private fun startBridgeGradientLoop(
        gradient: GradientLoop,
        target: LightTarget,
        brightness: Float
    ) {
        val clampedBrightness = brightness.coerceIn(0.05f, 1f)
        val deviceIds = resolveTargetDeviceIds(target).toList()
        _activeShortcutId.value = null
        _devices.update { list ->
            list.map { device ->
                if (device.id in deviceIds) {
                    device.copy(
                        isOn = true,
                        brightness = clampedBrightness,
                        mode = LightColorMode.GRADIENT_LOOP,
                        activeGradient = gradient
                    )
                } else {
                    device
                }
            }
        }
        gradientLoopController.startLoop(
            gradient = gradient,
            target = target,
            deviceIds = deviceIds,
            brightness = clampedBrightness,
            dpMappings = deviceMappings.value
        )
    }

    private fun defaultBridgeTarget(): LightTarget {
        val firstGroup = _groups.value.firstOrNull()
        if (firstGroup != null) {
            return LightTarget.RoomGroup(
                groupId = firstGroup.id,
                displayName = firstGroup.name,
                deviceCount = firstGroup.deviceIds.size,
                tuyaGroupId = firstGroup.tuyaGroupId
            )
        }
        return LightTarget.RoomGroup(
            groupId = "group_all",
            displayName = "All Lights",
            deviceCount = _devices.value.size
        )
    }
}
