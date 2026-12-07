package com.lunarentertainment.lunartuya.data.tuya

import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.TuyaHomeSummary
import kotlinx.coroutines.flow.Flow

data class TuyaHomeSnapshot(
    val homeId: Long,
    val homeName: String,
    val devices: List<LightDevice>,
    val groups: List<LightGroup>,
    val deviceMappings: Map<String, DeviceDpMapping>
)

sealed interface TuyaDeviceEvent {
    data class DpUpdated(
        val deviceId: String,
        val dps: Map<String, Any?>
    ) : TuyaDeviceEvent

    data class StatusChanged(
        val deviceId: String,
        val isOnline: Boolean
    ) : TuyaDeviceEvent

    data class DeviceRemoved(
        val deviceId: String
    ) : TuyaDeviceEvent
}

interface TuyaSdkGateway {
    val isSdkConfigured: Boolean
    val isLoggedIn: Boolean
    val currentUserLabel: String?
    val deviceEvents: Flow<TuyaDeviceEvent>

    suspend fun loginWithEmail(countryCode: String, email: String, password: String): Result<String>
    suspend fun loginWithPhone(countryCode: String, phone: String, password: String): Result<String>
    suspend fun logout(): Result<Unit>
    suspend fun queryHomeList(): Result<List<TuyaHomeSummary>>
    suspend fun loadHomeDetail(homeId: Long): Result<TuyaHomeSnapshot>
    suspend fun publishDeviceDps(deviceId: String, dpsJson: String): Result<Unit>
    suspend fun publishGroupDps(groupId: Long, dpsJson: String): Result<Unit>
    fun release()
}
