package com.lunarentertainment.lunartuya.data.googlehome

import androidx.activity.ComponentActivity
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeAutomationSummary
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GoogleHomeTriggerType
import kotlinx.coroutines.flow.StateFlow

interface GoogleHomeGateway {
    val connectionState: StateFlow<GoogleHomeConnectionState>

    fun registerActivity(activity: ComponentActivity) {}
    suspend fun requestAuthorization(activity: ComponentActivity): Result<Unit>
    suspend fun refreshStructures(): Result<Unit>
    fun selectStructure(structureId: String)

    suspend fun createNativeAutomation(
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
    ): Result<GoogleHomeAutomationSummary>

    suspend fun deleteNativeAutomation(structureId: String, automationId: String): Result<Unit>
    suspend fun disconnect()
}
