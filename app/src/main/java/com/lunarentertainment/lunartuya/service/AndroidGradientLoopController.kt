package com.lunarentertainment.lunartuya.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.GradientLoop
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidGradientLoopController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stateHolder: GradientLoopStateHolder
) : GradientLoopController {

    override val activeLoop: StateFlow<ActiveGradientLoopState?> = stateHolder.activeLoop

    override fun startLoop(
        gradient: GradientLoop,
        target: LightTarget,
        deviceIds: List<String>,
        brightness: Float,
        dpMappings: Map<String, DeviceDpMapping>
    ) {
        val intervalMs = GradientInterpolator.computeThrottleIntervalMs(gradient.speed)
        stateHolder.currentConfig = GradientLoopRunConfig(
            gradient = gradient,
            target = target,
            deviceIds = deviceIds,
            brightness = brightness,
            dpMappings = dpMappings
        )
        stateHolder.updateState(
            ActiveGradientLoopState(
                gradient = gradient,
                target = target,
                isRunning = true,
                isPaused = false,
                currentColorArgb = gradient.colors.first(),
                intervalMs = intervalMs,
                brightness = brightness
            )
        )
        runCatching {
            val intent = Intent(context, GradientLoopService::class.java).apply {
                action = GradientLoopService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            stateHolder.currentConfig = null
            stateHolder.updateState(null)
        }
    }

    override fun togglePause() {
        val current = stateHolder.activeLoop.value ?: return
        val toggled = current.copy(isPaused = !current.isPaused)
        stateHolder.updateState(toggled)
        runCatching {
            val intent = Intent(context, GradientLoopService::class.java).apply {
                action = GradientLoopService.ACTION_SET_PAUSED
                putExtra(GradientLoopService.EXTRA_IS_PAUSED, toggled.isPaused)
            }
            context.startService(intent)
        }
    }

    override fun stopLoop() {
        stateHolder.currentConfig = null
        stateHolder.updateState(null)
        runCatching {
            context.stopService(Intent(context, GradientLoopService::class.java))
        }
    }
}
