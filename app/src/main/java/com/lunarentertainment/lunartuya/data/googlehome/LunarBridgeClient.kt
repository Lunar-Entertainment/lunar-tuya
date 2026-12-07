package com.lunarentertainment.lunartuya.data.googlehome

import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.BridgeConnectionState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.PreShortcut
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LunarBridgeClient {
    val bridgeState: StateFlow<BridgeConnectionState>
    val incomingCommands: Flow<BridgeCommand>

    fun configure(bridgeUrl: String, bearerToken: String)
    fun connect()
    fun disconnect()

    suspend fun pushCatalog(
        shortcuts: List<PreShortcut>,
        gradients: List<GradientLoop>,
        activeLoop: ActiveGradientLoopState?
    ): Result<Unit>

    suspend fun reportState(
        activeLoop: ActiveGradientLoopState?,
        gradients: List<GradientLoop>
    ): Result<Unit>
}
