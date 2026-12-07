package com.lunarentertainment.lunartuya.domain.model

enum class LightColorMode {
    WHITE_KELVIN,
    COLOR,
    GRADIENT_LOOP
}

enum class DeviceType {
    BULB,
    LIGHT_STRIP,
    FLOOR_LAMP,
    CEILING_LIGHT
}

data class GradientLoop(
    val id: String,
    val name: String,
    val colors: List<Long>,
    val speed: Float,
    val smoothness: Float
) {
    init {
        require(colors.size in 2..6) {
            "GradientLoop requires between 2 and 6 colors, got ${colors.size}"
        }
    }
}

data class LightDevice(
    val id: String,
    val name: String,
    val roomId: String,
    val roomName: String,
    val type: DeviceType,
    val isOn: Boolean,
    val brightness: Float,
    val kelvin: Int,
    val colorArgb: Long,
    val mode: LightColorMode,
    val activeGradient: GradientLoop? = null,
    val isOnline: Boolean = true
) {
    val effectiveGlowColors: List<Long>
        get() = if (!isOn) {
            emptyList()
        } else {
            when (mode) {
                LightColorMode.WHITE_KELVIN -> listOf(ColorUtils.kelvinToArgb(kelvin))
                LightColorMode.COLOR -> listOf(colorArgb)
                LightColorMode.GRADIENT_LOOP -> activeGradient?.colors ?: listOf(colorArgb)
            }
        }
}

data class LightGroup(
    val id: String,
    val name: String,
    val deviceIds: List<String>,
    val tuyaGroupId: Long? = null
)

sealed interface LightTarget {
    val id: String
    val displayName: String

    data class SingleDevice(
        val deviceId: String,
        override val displayName: String
    ) : LightTarget {
        override val id: String get() = deviceId
    }

    data class RoomGroup(
        val groupId: String,
        override val displayName: String,
        val deviceCount: Int,
        val tuyaGroupId: Long? = null
    ) : LightTarget {
        override val id: String get() = groupId
    }
}

data class TuyaHomeSummary(
    val homeId: Long,
    val name: String
)

data class TuyaAccountState(
    val isSdkConfigured: Boolean = false,
    val isLoggedIn: Boolean = false,
    val userLabel: String? = null,
    val currentHomeId: Long? = null,
    val currentHomeName: String? = null,
    val availableHomes: List<TuyaHomeSummary> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class ActiveGradientLoopState(
    val gradient: GradientLoop,
    val target: LightTarget,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val currentColorArgb: Long,
    val intervalMs: Long,
    val brightness: Float = 0.85f
)

sealed interface ShortcutAction {
    data class SolidColor(
        val argb: Long,
        val brightness: Float = 0.85f
    ) : ShortcutAction

    data class WhiteScene(
        val kelvin: Int,
        val brightness: Float
    ) : ShortcutAction

    data class GradientScene(
        val gradient: GradientLoop,
        val brightness: Float = 0.9f
    ) : ShortcutAction
}

data class PreShortcut(
    val id: String,
    val name: String,
    val subtitle: String,
    val action: ShortcutAction,
    val previewColors: List<Long>
)

sealed interface AutomationTrigger {
    data class ScheduledTime(
        val hour: Int,
        val minute: Int,
        val daysLabel: String = "Every day"
    ) : AutomationTrigger

    data class Sunrise(val offsetMinutes: Int = 0) : AutomationTrigger

    data class Sunset(val offsetMinutes: Int = 0) : AutomationTrigger

    data class GoogleHomePhrase(val phrase: String) : AutomationTrigger

    fun summaryLabel(): String = when (this) {
        is ScheduledTime -> {
            val hh = hour.coerceIn(0, 23).toString().padStart(2, '0')
            val mm = minute.coerceIn(0, 59).toString().padStart(2, '0')
            "$hh:$mm · $daysLabel"
        }
        is Sunrise -> formatSunLabel("Sunrise", offsetMinutes)
        is Sunset -> formatSunLabel("Sunset", offsetMinutes)
        is GoogleHomePhrase -> "Google Home: \"$phrase\""
    }

    private fun formatSunLabel(event: String, offsetMinutes: Int): String = when {
        offsetMinutes == 0 -> event
        offsetMinutes > 0 -> "$event +${offsetMinutes}m"
        else -> "$event ${offsetMinutes}m"
    }
}

sealed interface AutomationAction {
    val label: String
    val previewColors: List<Long>

    data class RunPreShortcut(
        val shortcutId: String,
        val shortcutName: String,
        override val previewColors: List<Long>
    ) : AutomationAction {
        override val label: String get() = shortcutName
    }

    data class RunGradientLoop(
        val gradient: GradientLoop
    ) : AutomationAction {
        override val label: String get() = gradient.name
        override val previewColors: List<Long> get() = gradient.colors
    }
}

data class AutomationRule(
    val id: String,
    val name: String,
    val trigger: AutomationTrigger,
    val action: AutomationAction,
    val target: LightTarget,
    val isEnabled: Boolean = true,
    val lastTriggeredLabel: String? = null
)
