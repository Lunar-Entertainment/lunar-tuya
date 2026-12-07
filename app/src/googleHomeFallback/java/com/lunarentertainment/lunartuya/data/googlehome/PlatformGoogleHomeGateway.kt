package com.lunarentertainment.lunartuya.data.googlehome

import androidx.activity.ComponentActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.lunarentertainment.lunartuya.BuildConfig
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeAutomationSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeDeviceSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeStructureSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback GoogleHomeGateway compiled when the private play-services-home:17.x local Maven ZIP
 * has not yet been extracted into mavenLocal/ or ~/.m2/repository.
 * Supports Credential Manager Google sign-in (when OAuth Web Client ID is configured) and
 * local structure/automation preview bindings so the UI can be tested end-to-end immediately.
 */
@Singleton
class PlatformGoogleHomeGateway @Inject constructor() : GoogleHomeGateway {

    private val idCounter = AtomicInteger(1)
    private val hasOAuth = BuildConfig.GOOGLE_HOME_WEB_CLIENT_ID.isNotBlank()

    private val defaultStructure = GoogleHomeStructureSummary(
        id = "gh_structure_primary",
        name = "Google Home (Preview)",
        deviceCount = 3
    )

    private val previewSensors = listOf(
        GoogleHomeDeviceSummary(
            id = "gh_sensor_hallway_motion",
            name = "Hallway Motion Sensor",
            structureId = defaultStructure.id,
            deviceType = "OccupancySensorDevice",
            supportsOccupancy = true
        ),
        GoogleHomeDeviceSummary(
            id = "gh_sensor_front_door",
            name = "Front Door Contact",
            structureId = defaultStructure.id,
            deviceType = "ContactSensorDevice",
            supportsContact = true
        ),
        GoogleHomeDeviceSummary(
            id = "gradient:grad_aurora",
            name = "Aurora Loop (Virtual Light)",
            structureId = defaultStructure.id,
            deviceType = "ExtendedColorLightDevice",
            isVirtualLunarDevice = true,
            supportsOnOff = true
        )
    )

    private val _connectionState = MutableStateFlow(
        GoogleHomeConnectionState(
            isSdk17Installed = false,
            isOAuthConfigured = hasOAuth,
            isAuthorized = false,
            structures = listOf(defaultStructure),
            selectedStructureId = defaultStructure.id,
            devices = previewSensors,
            statusMessage = "Using fallback mode (run ./scripts/setup_google_home.sh with Google Home SDK 17.x ZIP for live HomeClient)"
        )
    )
    override val connectionState: StateFlow<GoogleHomeConnectionState> = _connectionState.asStateFlow()

    override suspend fun requestAuthorization(activity: ComponentActivity): Result<Unit> {
        _connectionState.update { it.copy(isLoading = true, errorMessage = null) }

        if (hasOAuth) {
            val credResult = runCatching {
                val credentialManager = CredentialManager.create(activity)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_HOME_WEB_CLIENT_ID)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val response = credentialManager.getCredential(activity, request)
                val credential = response.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    GoogleIdTokenCredential.createFrom(credential.data).id
                } else {
                    null
                }
            }

            val email = credResult.getOrNull()
            if (credResult.isSuccess && email != null) {
                _connectionState.update {
                    it.copy(
                        isAuthorized = true,
                        accountEmail = email,
                        isLoading = false,
                        statusMessage = "Signed in ($email) · install play-services-home 17.x for live HomeClient structures"
                    )
                }
                return Result.success(Unit)
            }
        }

        // Enable preview authorization when 17.x local Maven SDK is not installed yet so UI & automation bindings can be exercised.
        _connectionState.update {
            it.copy(
                isAuthorized = true,
                accountEmail = it.accountEmail ?: "preview@googlehome.local",
                isLoading = false,
                statusMessage = "Google Home preview connected (install 17.x SDK via ./scripts/setup_google_home.sh for live structures)"
            )
        }
        return Result.success(Unit)
    }

    override suspend fun refreshStructures(): Result<Unit> {
        _connectionState.update {
            it.copy(
                structures = listOf(defaultStructure),
                selectedStructureId = it.selectedStructureId ?: defaultStructure.id,
                devices = previewSensors,
                isLoading = false
            )
        }
        return Result.success(Unit)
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
        val triggerText = when (triggerType) {
            GoogleHomeTriggerType.TIME_SCHEDULE -> {
                val hh = (hour ?: 19).toString().padStart(2, '0')
                val mm = (minute ?: 30).toString().padStart(2, '0')
                "Google Home Time ($hh:$mm)"
            }
            GoogleHomeTriggerType.SENSOR_MOTION, GoogleHomeTriggerType.SENSOR_CONTACT -> {
                val sensorName = _connectionState.value.devices.find { it.id == sensorDeviceId }?.name
                    ?: triggerType.label
                "Sensor: $sensorName"
            }
            GoogleHomeTriggerType.VOICE_PHRASE -> {
                "Voice: \"${voicePhrase?.takeIf { it.isNotBlank() } ?: "Lunar gradient"}\""
            }
            else -> triggerType.label
        }

        val summary = GoogleHomeAutomationSummary(
            id = "gh_auto_${idCounter.getAndIncrement()}",
            name = name.ifBlank { "$triggerText → $targetVirtualDeviceName" },
            description = description.ifBlank { "Google Home native automation binding" },
            structureId = structureId,
            isActive = true,
            triggerLabel = triggerText,
            targetDeviceName = targetVirtualDeviceName
        )

        _connectionState.update {
            it.copy(
                isAuthorized = true,
                nativeAutomations = listOf(summary) + it.nativeAutomations,
                statusMessage = "Bound Google Home automation \"${summary.name}\""
            )
        }
        return Result.success(summary)
    }

    override suspend fun deleteNativeAutomation(
        structureId: String,
        automationId: String
    ): Result<Unit> {
        _connectionState.update { state ->
            state.copy(
                nativeAutomations = state.nativeAutomations.filterNot { it.id == automationId },
                statusMessage = "Removed Google Home automation"
            )
        }
        return Result.success(Unit)
    }

    override suspend fun disconnect() {
        _connectionState.update {
            it.copy(
                isAuthorized = false,
                accountEmail = null,
                nativeAutomations = emptyList(),
                statusMessage = "Disconnected from Google Home"
            )
        }
    }
}
