package com.lunarentertainment.lunartuya.domain.model

enum class GoogleHomeTriggerType(val label: String) {
    PRESENCE_HOME("Someone Arrives"),
    PRESENCE_AWAY("Everyone Leaves"),
    TIME_SCHEDULE("Scheduled Time"),
    SENSOR_MOTION("Motion Sensor"),
    SENSOR_CONTACT("Contact Sensor"),
    VOICE_PHRASE("Google Assistant Voice")
}

enum class AutomationEngine(val label: String) {
    LOCAL("Local Rule"),
    GOOGLE_HOME("Google Home Native")
}

data class GoogleHomeStructureSummary(
    val id: String,
    val name: String,
    val deviceCount: Int
)

data class GoogleHomeDeviceSummary(
    val id: String,
    val name: String,
    val structureId: String,
    val deviceType: String,
    val isVirtualLunarDevice: Boolean = false,
    val supportsOnOff: Boolean = false,
    val supportsOccupancy: Boolean = false,
    val supportsContact: Boolean = false
)

data class GoogleHomeAutomationSummary(
    val id: String,
    val name: String,
    val description: String,
    val structureId: String,
    val isActive: Boolean = true,
    val triggerLabel: String,
    val targetDeviceName: String
)

data class GoogleHomeConnectionState(
    val isSdk17Installed: Boolean = false,
    val isOAuthConfigured: Boolean = false,
    val isAuthorized: Boolean = false,
    val accountEmail: String? = null,
    val structures: List<GoogleHomeStructureSummary> = emptyList(),
    val selectedStructureId: String? = null,
    val devices: List<GoogleHomeDeviceSummary> = emptyList(),
    val nativeAutomations: List<GoogleHomeAutomationSummary> = emptyList(),
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class BridgeConnectionState(
    val bridgeUrl: String = "",
    val isConnected: Boolean = false,
    val lastSyncLabel: String? = null,
    val lastCommandLabel: String? = null,
    val errorMessage: String? = null
)
