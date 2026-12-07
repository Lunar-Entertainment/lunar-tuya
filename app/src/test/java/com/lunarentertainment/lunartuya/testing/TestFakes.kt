package com.lunarentertainment.lunartuya.testing

import androidx.activity.ComponentActivity
import com.lunarentertainment.lunartuya.data.googlehome.BridgeCommand
import com.lunarentertainment.lunartuya.data.googlehome.GoogleHomeGateway
import com.lunarentertainment.lunartuya.data.googlehome.LunarBridgeClient
import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.data.tuya.TuyaDeviceEvent
import com.lunarentertainment.lunartuya.data.tuya.TuyaHomeSnapshot
import com.lunarentertainment.lunartuya.data.tuya.TuyaSdkGateway
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.DeviceType
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeAutomationSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeDeviceSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeStructureSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import com.lunarentertainment.lunartuya.domain.model.TuyaHomeSummary
import com.lunarentertainment.lunartuya.service.GradientInterpolator
import com.lunarentertainment.lunartuya.service.GradientLoopController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TestTuyaSdkGateway(
    configured: Boolean = true
) : TuyaSdkGateway {

    override var isSdkConfigured: Boolean = configured
    override var isLoggedIn: Boolean = false
    override var currentUserLabel: String? = null

    private val _deviceEvents = MutableSharedFlow<TuyaDeviceEvent>(extraBufferCapacity = 32)
    override val deviceEvents: Flow<TuyaDeviceEvent> = _deviceEvents.asSharedFlow()

    val publishedDeviceDps = mutableListOf<Pair<String, String>>()
    val publishedGroupDps = mutableListOf<Pair<Long, String>>()

    private val sampleDevices = listOf(
        LightDevice(
            id = "dev_1",
            name = "Living Lamp",
            roomId = "room_101",
            roomName = "Living Room",
            type = DeviceType.FLOOR_LAMP,
            isOn = true,
            brightness = 0.85f,
            kelvin = 3500,
            colorArgb = ColorUtils.kelvinToArgb(3500),
            mode = LightColorMode.WHITE_KELVIN
        ),
        LightDevice(
            id = "dev_2",
            name = "Desk Strip",
            roomId = "room_102",
            roomName = "Studio",
            type = DeviceType.LIGHT_STRIP,
            isOn = false,
            brightness = 0.6f,
            kelvin = 4500,
            colorArgb = 0xFF00E5FFL,
            mode = LightColorMode.COLOR
        )
    )

    private val sampleGroups = listOf(
        LightGroup(id = "group_all", name = "All Lights", deviceIds = listOf("dev_1", "dev_2")),
        LightGroup(id = "room_101", name = "Living Room", deviceIds = listOf("dev_1")),
        LightGroup(id = "tuya_group_99", name = "Studio Group", deviceIds = listOf("dev_2"), tuyaGroupId = 99L)
    )

    override suspend fun loginWithEmail(
        countryCode: String,
        email: String,
        password: String
    ): Result<String> {
        isLoggedIn = true
        currentUserLabel = email
        return Result.success(email)
    }

    override suspend fun loginWithPhone(
        countryCode: String,
        phone: String,
        password: String
    ): Result<String> {
        isLoggedIn = true
        currentUserLabel = phone
        return Result.success(phone)
    }

    override suspend fun logout(): Result<Unit> {
        isLoggedIn = false
        currentUserLabel = null
        return Result.success(Unit)
    }

    override suspend fun queryHomeList(): Result<List<TuyaHomeSummary>> =
        Result.success(listOf(TuyaHomeSummary(homeId = 1L, name = "Main Home")))

    override suspend fun loadHomeDetail(homeId: Long): Result<TuyaHomeSnapshot> =
        Result.success(
            TuyaHomeSnapshot(
                homeId = homeId,
                homeName = "Main Home",
                devices = sampleDevices,
                groups = sampleGroups,
                deviceMappings = sampleDevices.associate { it.id to DeviceDpMapping() }
            )
        )

    override suspend fun publishDeviceDps(deviceId: String, dpsJson: String): Result<Unit> {
        publishedDeviceDps.add(deviceId to dpsJson)
        return Result.success(Unit)
    }

    override suspend fun publishGroupDps(groupId: Long, dpsJson: String): Result<Unit> {
        publishedGroupDps.add(groupId to dpsJson)
        return Result.success(Unit)
    }

    override fun release() = Unit

    fun emitEvent(event: TuyaDeviceEvent) {
        _deviceEvents.tryEmit(event)
    }
}

class TestGradientLoopController : GradientLoopController {
    private val _activeLoop = MutableStateFlow<ActiveGradientLoopState?>(null)
    override val activeLoop: StateFlow<ActiveGradientLoopState?> = _activeLoop.asStateFlow()

    var lastStartedDeviceIds: List<String> = emptyList()
    var lastStartedTarget: LightTarget? = null
    var stopCount = 0

    override fun startLoop(
        gradient: GradientLoop,
        target: LightTarget,
        deviceIds: List<String>,
        brightness: Float,
        dpMappings: Map<String, DeviceDpMapping>
    ) {
        lastStartedDeviceIds = deviceIds
        lastStartedTarget = target
        _activeLoop.value = ActiveGradientLoopState(
            gradient = gradient,
            target = target,
            isRunning = true,
            isPaused = false,
            currentColorArgb = gradient.colors.first(),
            intervalMs = GradientInterpolator.computeThrottleIntervalMs(gradient.speed),
            brightness = brightness
        )
    }

    override fun togglePause() {
        val current = _activeLoop.value ?: return
        _activeLoop.value = current.copy(isPaused = !current.isPaused)
    }

    override fun stopLoop() {
        stopCount += 1
        _activeLoop.value = null
    }
}

class TestLunarBridgeClient : LunarBridgeClient {
    private val _bridgeState = MutableStateFlow(BridgeConnectionState())
    override val bridgeState: StateFlow<BridgeConnectionState> = _bridgeState.asStateFlow()

    private val _incomingCommands = MutableSharedFlow<BridgeCommand>(extraBufferCapacity = 32)
    override val incomingCommands: Flow<BridgeCommand> = _incomingCommands.asSharedFlow()

    var pushedCatalogCount = 0
    var reportStateCount = 0
    var lastPushedShortcuts: List<PreShortcut> = emptyList()
    var lastPushedGradients: List<GradientLoop> = emptyList()

    override fun configure(bridgeUrl: String, bearerToken: String) {
        val clean = bridgeUrl.trim().trimEnd('/')
        _bridgeState.value = BridgeConnectionState(
            bridgeUrl = clean,
            isConnected = clean.isNotBlank()
        )
    }

    override fun connect() {
        _bridgeState.update { it.copy(isConnected = it.bridgeUrl.isNotBlank()) }
    }

    override fun disconnect() {
        _bridgeState.update { it.copy(isConnected = false) }
    }

    override suspend fun pushCatalog(
        shortcuts: List<PreShortcut>,
        gradients: List<GradientLoop>,
        activeLoop: ActiveGradientLoopState?
    ): Result<Unit> {
        pushedCatalogCount += 1
        lastPushedShortcuts = shortcuts
        lastPushedGradients = gradients
        return Result.success(Unit)
    }

    override suspend fun reportState(
        activeLoop: ActiveGradientLoopState?,
        gradients: List<GradientLoop>
    ): Result<Unit> {
        reportStateCount += 1
        return Result.success(Unit)
    }

    fun emitCommand(command: BridgeCommand) {
        _incomingCommands.tryEmit(command)
    }
}

class TestGoogleHomeGateway : GoogleHomeGateway {
    private val defaultStructure = GoogleHomeStructureSummary(
        id = "gh_home_1",
        name = "Test Home",
        deviceCount = 2
    )
    private val defaultDevices = listOf(
        GoogleHomeDeviceSummary(
            id = "gh_motion_1",
            name = "Hall Motion",
            structureId = "gh_home_1",
            deviceType = "OccupancySensorDevice",
            supportsOccupancy = true
        ),
        GoogleHomeDeviceSummary(
            id = "gh_contact_1",
            name = "Door Contact",
            structureId = "gh_home_1",
            deviceType = "ContactSensorDevice",
            supportsContact = true
        )
    )

    private val _connectionState = MutableStateFlow(
        GoogleHomeConnectionState(
            isSdk17Installed = false,
            isOAuthConfigured = true,
            isAuthorized = true,
            accountEmail = "tester@example.com",
            structures = listOf(defaultStructure),
            selectedStructureId = defaultStructure.id,
            devices = defaultDevices
        )
    )
    override val connectionState: StateFlow<GoogleHomeConnectionState> = _connectionState.asStateFlow()

    override suspend fun requestAuthorization(activity: ComponentActivity): Result<Unit> {
        _connectionState.update { it.copy(isAuthorized = true) }
        return Result.success(Unit)
    }

    override suspend fun refreshStructures(): Result<Unit> = Result.success(Unit)

    override fun selectStructure(structureId: String) {
        _connectionState.update { it.copy(selectedStructureId = structureId) }
    }

    override suspend fun createNativeAutomation(
        name: String,
        description: String,
        structureId: String,
        triggerType: GoogleHomeTriggerType,
        sensorDeviceId: String?,
        hour: Int?,
        minute: Int?,
        voicePhrase: String?,
        targetVirtualDeviceId: String,
        targetVirtualDeviceName: String
    ): Result<GoogleHomeAutomationSummary> {
        val summary = GoogleHomeAutomationSummary(
            id = "gh_rule_${_connectionState.value.nativeAutomations.size + 1}",
            name = name,
            description = description,
            structureId = structureId,
            isActive = true,
            triggerLabel = triggerType.label,
            targetDeviceName = targetVirtualDeviceName
        )
        _connectionState.update {
            it.copy(nativeAutomations = listOf(summary) + it.nativeAutomations)
        }
        return Result.success(summary)
    }

    override suspend fun deleteNativeAutomation(
        structureId: String,
        automationId: String
    ): Result<Unit> {
        _connectionState.update { state ->
            state.copy(nativeAutomations = state.nativeAutomations.filterNot { it.id == automationId })
        }
        return Result.success(Unit)
    }

    override suspend fun disconnect() {
        _connectionState.update { it.copy(isAuthorized = false, nativeAutomations = emptyList()) }
    }
}

