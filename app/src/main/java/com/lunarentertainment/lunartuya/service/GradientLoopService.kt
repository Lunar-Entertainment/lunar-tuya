package com.lunarentertainment.lunartuya.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.support.v4.media.session.MediaSessionCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.lunarentertainment.lunartuya.MainActivity
import com.lunarentertainment.lunartuya.R
import com.lunarentertainment.lunartuya.data.tuya.DeviceDpMapping
import com.lunarentertainment.lunartuya.data.tuya.TuyaDpCodec
import com.lunarentertainment.lunartuya.data.tuya.TuyaSdkGateway
import com.lunarentertainment.lunartuya.domain.model.ActiveGradientLoopState
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.LightTarget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GradientLoopService : Service() {

    @Inject
    lateinit var sdkGateway: TuyaSdkGateway

    @Inject
    lateinit var stateHolder: GradientLoopStateHolder

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null
    private var mediaSession: MediaSessionCompat? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        mediaSession = MediaSessionCompat(this, "LunarTuyaGradientSession").apply {
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLoopAndService()
                return START_NOT_STICKY
            }
            ACTION_SET_PAUSED -> {
                val current = stateHolder.activeLoop.value ?: return START_NOT_STICKY
                val targetPaused = intent.getBooleanExtra(EXTRA_IS_PAUSED, current.isPaused)
                val next = current.copy(isPaused = targetPaused)
                stateHolder.updateState(next)
                postNotification(next, viaStartForeground = true)
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                val current = stateHolder.activeLoop.value ?: return START_NOT_STICKY
                val next = current.copy(isPaused = !current.isPaused)
                stateHolder.updateState(next)
                postNotification(next, viaStartForeground = true)
                return START_NOT_STICKY
            }
            else -> {
                val current = stateHolder.activeLoop.value
                val config = stateHolder.currentConfig
                if (current == null || config == null) {
                    val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    } else {
                        0
                    }
                    val placeholder = NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification_light)
                        .setContentTitle("Lunar Tuya")
                        .setContentText("Stopping gradient service")
                        .setSilent(true)
                        .build()
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, placeholder, fgsType)
                    stopLoopAndService()
                    return START_NOT_STICKY
                }
                postNotification(current, viaStartForeground = true)
                startThrottledLoop()
                return START_NOT_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        loopJob?.cancel()
        loopJob = null
        stateHolder.currentConfig = null
        stateHolder.updateState(null)
        mediaSession?.release()
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startThrottledLoop() {
        loopJob?.cancel()
        loopJob = serviceScope.launch {
            var phase = 0f
            while (isActive) {
                val config = stateHolder.currentConfig ?: break
                val state = stateHolder.activeLoop.value ?: break
                val intervalMs = GradientInterpolator.computeThrottleIntervalMs(config.gradient.speed)

                if (!state.isPaused) {
                    val sample = GradientInterpolator.sample(
                        colors = config.gradient.colors,
                        phase = phase,
                        smoothness = config.gradient.smoothness,
                        brightness = config.brightness
                    )

                    val updatedState = state.copy(
                        currentColorArgb = sample.argb,
                        intervalMs = intervalMs,
                        brightness = config.brightness
                    )
                    stateHolder.updateState(updatedState)
                    postNotification(updatedState, viaStartForeground = false)

                    dispatchSampleToTarget(config, sample)

                    val step = GradientInterpolator.computePhaseStep(
                        speed = config.gradient.speed,
                        intervalMs = intervalMs
                    )
                    phase = (phase + step) % 1f
                }

                delay(intervalMs)
            }
        }
    }

    private suspend fun dispatchSampleToTarget(
        config: GradientLoopRunConfig,
        sample: GradientInterpolator.InterpolatedHsv
    ) {
        if (!sdkGateway.isSdkConfigured || !sdkGateway.isLoggedIn) return

        val target = config.target
        if (target is LightTarget.RoomGroup && target.tuyaGroupId != null) {
            val mapping = config.deviceIds.firstOrNull()?.let { config.dpMappings[it] } ?: DeviceDpMapping()
            val dpsJson = TuyaDpCodec.buildColorDpsJson(
                hue = sample.hue,
                saturation = sample.saturation,
                value = sample.value,
                mapping = mapping,
                turnOn = true
            )
            sdkGateway.publishGroupDps(target.tuyaGroupId, dpsJson)
        } else {
            config.deviceIds.forEach { devId ->
                val mapping = config.dpMappings[devId] ?: DeviceDpMapping()
                val dpsJson = TuyaDpCodec.buildColorDpsJson(
                    hue = sample.hue,
                    saturation = sample.saturation,
                    value = sample.value,
                    mapping = mapping,
                    turnOn = true
                )
                sdkGateway.publishDeviceDps(devId, dpsJson)
            }
        }
    }

    private fun stopLoopAndService() {
        loopJob?.cancel()
        loopJob = null
        stateHolder.currentConfig = null
        stateHolder.updateState(null)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun postNotification(
        state: ActiveGradientLoopState,
        viaStartForeground: Boolean
    ) {
        val notification = buildMediaNotification(state)
        if (viaStartForeground) {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } else if (canPostNotifications()) {
            val manager = getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun buildMediaNotification(state: ActiveGradientLoopState): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, GradientLoopService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            1,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, GradientLoopService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseLabel = if (state.isPaused) "Resume" else "Pause"
        val pauseIcon = if (state.isPaused) {
            android.R.drawable.ic_media_play
        } else {
            android.R.drawable.ic_media_pause
        }

        val hex = ColorUtils.formatHex(state.currentColorArgb)
        val statusText = if (state.isPaused) {
            "Paused · ${state.target.displayName}"
        } else {
            "${state.target.displayName} · $hex (${state.intervalMs}ms)"
        }

        val mediaStyle = MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_light)
            .setContentTitle(state.gradient.name)
            .setContentText(statusText)
            .setContentIntent(contentPendingIntent)
            .setOngoing(!state.isPaused)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(state.currentColorArgb.toInt())
            .setColorized(true)
            .addAction(pauseIcon, pauseLabel, pausePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPendingIntent)
            .setStyle(mediaStyle)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager?.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Rotating Gradient Loop",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Controls active smart light gradient loops"
                    setShowBadge(false)
                }
                manager?.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val ACTION_START = "com.lunarentertainment.lunartuya.action.START_GRADIENT"
        const val ACTION_SET_PAUSED = "com.lunarentertainment.lunartuya.action.SET_PAUSED"
        const val ACTION_TOGGLE_PAUSE = "com.lunarentertainment.lunartuya.action.TOGGLE_PAUSE"
        const val ACTION_STOP = "com.lunarentertainment.lunartuya.action.STOP_GRADIENT"
        const val EXTRA_IS_PAUSED = "extra_is_paused"
        private const val CHANNEL_ID = "lunar_tuya_gradient_loop"
        private const val NOTIFICATION_ID = 4107
    }
}
