package com.lunarentertainment.lunartuya.data.googlehome

import android.content.Context
import androidx.activity.ComponentActivity
import com.google.home.FactoryRegistry
import com.google.home.Home
import com.google.home.HomeClient
import com.google.home.HomeConfig
import com.google.home.HomeDevice
import com.google.home.PermissionsResultStatus
import com.google.home.PermissionsState
import com.google.home.Structure
import com.google.home.automation.DraftAutomation
import com.google.home.automation.automation
import com.google.home.automation.equals
import com.google.home.google.AreaPresenceState
import com.google.home.google.AreaPresenceStateTrait
import com.google.home.google.Time
import com.google.home.google.VoiceStarter
import com.google.home.matter.standard.BooleanState
import com.google.home.matter.standard.ColorTemperatureLightDevice
import com.google.home.matter.standard.ContactSensorDevice
import com.google.home.matter.standard.DimmableLightDevice
import com.google.home.matter.standard.ExtendedColorLightDevice
import com.google.home.matter.standard.GenericSwitchDevice
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.OccupancySensing
import com.google.home.matter.standard.OccupancySensorDevice
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.OnOffLightDevice
import com.lunarentertainment.lunartuya.BuildConfig
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeAutomationSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeDeviceSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeStructureSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlatformGoogleHomeGateway @Inject constructor(
    @ApplicationContext private val context: Context
) : GoogleHomeGateway {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val factoryRegistry = FactoryRegistry(
        types = listOf(
            OnOffLightDevice,
            DimmableLightDevice,
            ColorTemperatureLightDevice,
            ExtendedColorLightDevice,
            OccupancySensorDevice,
            ContactSensorDevice,
            GenericSwitchDevice
        ),
        traits = listOf(
            OnOff,
            LevelControl,
            AreaPresenceState,
            OccupancySensing,
            BooleanState,
            Time,
            VoiceStarter
        )
    )

    private val homeClient: HomeClient by lazy {
        val config = HomeConfig(
            coroutineContext = Dispatchers.IO,
            factoryRegistry = factoryRegistry,
            serverClientId = BuildConfig.GOOGLE_HOME_WEB_CLIENT_ID
        )
        Home.getClient(context, config)
    }

    private val cachedStructures = mutableMapOf<String, Structure>()
    private val cachedDevices = mutableMapOf<String, HomeDevice>()

    @Volatile
    private var registeredActivityHash: Int? = null

    private val _connectionState = MutableStateFlow(
        GoogleHomeConnectionState(
            isSdk17Installed = true,
            isOAuthConfigured = BuildConfig.GOOGLE_HOME_WEB_CLIENT_ID.isNotBlank() &&
                BuildConfig.GOOGLE_HOME_CLOUD_PROJECT_ID.isNotBlank(),
            statusMessage = "Google Home APIs SDK active"
        )
    )
    override val connectionState: StateFlow<GoogleHomeConnectionState> = _connectionState.asStateFlow()

    override fun registerActivity(activity: ComponentActivity) {
        val hash = System.identityHashCode(activity)
        if (registeredActivityHash == hash) return
        runCatching {
            homeClient.registerActivityResultCallerForPermissions(activity)
            registeredActivityHash = hash
        }
    }

    override suspend fun requestAuthorization(activity: ComponentActivity): Result<Unit> {
        _connectionState.update { it.copy(isLoading = true, errorMessage = null) }
        return runCatching {
            val hash = System.identityHashCode(activity)
            if (registeredActivityHash != hash) {
                homeClient.registerActivityResultCallerForPermissions(activity)
                registeredActivityHash = hash
            }
            val currentPerm = homeClient.hasPermissions().first {
                it != PermissionsState.PERMISSIONS_STATE_UNINITIALIZED
            }
            if (currentPerm != PermissionsState.GRANTED) {
                val result = homeClient.requestPermissions(forceLaunch = true)
                if (result.status != PermissionsResultStatus.SUCCESS) {
                    error("Google Home permission denied (${result.status})")
                }
            }
            _connectionState.update {
                it.copy(
                    isAuthorized = true,
                    isLoading = false,
                    statusMessage = "Connected to Google Home APIs"
                )
            }
            refreshStructures().getOrThrow()
        }.onFailure { err ->
            _connectionState.update {
                it.copy(isLoading = false, errorMessage = err.message ?: "Google Home auth failed")
            }
        }
    }

    override suspend fun refreshStructures(): Result<Unit> {
        _connectionState.update { it.copy(isLoading = true, errorMessage = null) }
        return runCatching {
            val structures = homeClient.structures().list()
            cachedStructures.clear()
            cachedDevices.clear()

            val structureSummaries = mutableListOf<GoogleHomeStructureSummary>()
            val deviceSummaries = mutableListOf<GoogleHomeDeviceSummary>()
            val automationSummaries = mutableListOf<GoogleHomeAutomationSummary>()

            for (structure in structures) {
                val sId = structure.id.id
                cachedStructures[sId] = structure
                val devices = structure.devices().list()
                structureSummaries += GoogleHomeStructureSummary(
                    id = sId,
                    name = structure.name,
                    deviceCount = devices.size
                )
                for (device in devices) {
                    val dId = device.id.id
                    cachedDevices[dId] = device
                    deviceSummaries += GoogleHomeDeviceSummary(
                        id = dId,
                        name = device.name,
                        structureId = sId,
                        deviceType = device.type().first().metadata.typeName,
                        isVirtualLunarDevice = dId.startsWith("gradient:") || dId.startsWith("scene:"),
                        supportsOnOff = device.has(OnOff),
                        supportsOccupancy = device.has(OccupancySensing),
                        supportsContact = device.has(BooleanState)
                    )
                }
                val automations = structure.automations().list()
                for (auto in automations) {
                    automationSummaries += GoogleHomeAutomationSummary(
                        id = auto.id.id,
                        name = auto.name,
                        description = auto.description,
                        structureId = sId,
                        isActive = auto.isActive,
                        triggerLabel = "Google Home Automation",
                        targetDeviceName = structure.name
                    )
                }
            }

            val selectedId = _connectionState.value.selectedStructureId
                ?.takeIf { existing -> structureSummaries.any { it.id == existing } }
                ?: structureSummaries.firstOrNull()?.id

            _connectionState.update {
                it.copy(
                    isAuthorized = true,
                    structures = structureSummaries,
                    selectedStructureId = selectedId,
                    devices = deviceSummaries,
                    nativeAutomations = automationSummaries,
                    isLoading = false,
                    statusMessage = "Loaded ${structureSummaries.size} home(s) & ${deviceSummaries.size} device(s)"
                )
            }
        }.onFailure { err ->
            _connectionState.update {
                it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load Google Home structures")
            }
        }
    }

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
        val structure = cachedStructures[structureId]
            ?: return Result.failure(IllegalStateException("Google Home structure not found: $structureId"))
        val targetDevice = cachedDevices[targetVirtualDeviceId]
            ?: cachedDevices.values.firstOrNull { it.has(OnOff) }
            ?: return Result.failure(
                IllegalStateException("Target virtual device $targetVirtualDeviceName not found in Google Home structure yet. Sync fulfillment catalog first.")
            )

        return runCatching {
            val draft: DraftAutomation = automation {
                this.name = name
                this.description = description
                this.isActive = true

                sequential {
                    select {
                        when (triggerType) {
                            GoogleHomeTriggerType.PRESENCE_HOME -> {
                                val presenceStarter = starter(structure, AreaPresenceState)
                                condition {
                                    expression = presenceStarter.presenceState equals AreaPresenceStateTrait.PresenceState.Occupied
                                }
                            }
                            GoogleHomeTriggerType.PRESENCE_AWAY -> {
                                val presenceStarter = starter(structure, AreaPresenceState)
                                condition {
                                    expression = presenceStarter.presenceState equals AreaPresenceStateTrait.PresenceState.Vacant
                                }
                            }
                            GoogleHomeTriggerType.TIME_SCHEDULE -> {
                                starter(structure, Time.ScheduledTimeEvent) {
                                    parameter(
                                        Time.ScheduledTimeEvent.clockTime(
                                            java.time.LocalTime.of(
                                                (hour ?: 19).coerceIn(0, 23),
                                                (minute ?: 30).coerceIn(0, 59)
                                            )
                                        )
                                    )
                                }
                            }
                            GoogleHomeTriggerType.SENSOR_MOTION -> {
                                val sensor = sensorDeviceId?.let { cachedDevices[it] }
                                    ?: cachedDevices.values.firstOrNull { it.has(OccupancySensing) }
                                    ?: error("Select or refresh a Google Home motion sensor first.")
                                starter(sensor, OccupancySensorDevice, OccupancySensing)
                            }
                            GoogleHomeTriggerType.SENSOR_CONTACT -> {
                                val sensor = sensorDeviceId?.let { cachedDevices[it] }
                                    ?: cachedDevices.values.firstOrNull { it.has(BooleanState) }
                                    ?: error("Select or refresh a Google Home contact sensor first.")
                                starter(sensor, ContactSensorDevice, BooleanState)
                            }
                            GoogleHomeTriggerType.VOICE_PHRASE -> {
                                starter(structure, VoiceStarter.OkGoogleEvent) {
                                    parameter(
                                        VoiceStarter.OkGoogleEvent.query(
                                            voicePhrase?.takeIf { it.isNotBlank() } ?: "Lunar gradient"
                                        )
                                    )
                                }
                            }
                        }
                        manualStarter()
                    }

                    parallel {
                        action(targetDevice, ExtendedColorLightDevice) {
                            command(OnOff.on())
                        }
                    }
                }
            }

            val created = structure.createAutomation(draft)
            val summary = GoogleHomeAutomationSummary(
                id = created.id.id,
                name = created.name,
                description = created.description,
                structureId = structureId,
                isActive = created.isActive,
                triggerLabel = triggerType.label,
                targetDeviceName = targetVirtualDeviceName
            )
            _connectionState.update {
                it.copy(
                    nativeAutomations = listOf(summary) + it.nativeAutomations,
                    statusMessage = "Created Google Home automation \"${summary.name}\""
                )
            }
            summary
        }
    }

    override suspend fun deleteNativeAutomation(
        structureId: String,
        automationId: String
    ): Result<Unit> {
        val structure = cachedStructures[structureId]
            ?: return Result.failure(IllegalStateException("Structure not found: $structureId"))
        return runCatching {
            val target = structure.automations().list().firstOrNull { it.id.id == automationId }
                ?: error("Automation $automationId not found")
            structure.deleteAutomation(target)
            _connectionState.update { state ->
                state.copy(
                    nativeAutomations = state.nativeAutomations.filterNot { it.id == automationId },
                    statusMessage = "Deleted Google Home automation"
                )
            }
        }
    }

    override suspend fun disconnect() {
        cachedStructures.clear()
        cachedDevices.clear()
        _connectionState.update {
            it.copy(
                isAuthorized = false,
                structures = emptyList(),
                devices = emptyList(),
                nativeAutomations = emptyList(),
                statusMessage = "Disconnected from Google Home"
            )
        }
    }
}
