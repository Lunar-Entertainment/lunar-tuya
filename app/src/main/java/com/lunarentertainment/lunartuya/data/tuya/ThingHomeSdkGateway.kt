package com.lunarentertainment.lunartuya.data.tuya

import com.alibaba.fastjson.JSON
import com.lunarentertainment.lunartuya.TuyaSdkRuntime
import com.lunarentertainment.lunartuya.domain.model.ColorUtils
import com.lunarentertainment.lunartuya.domain.model.DeviceType
import com.lunarentertainment.lunartuya.domain.model.LightColorMode
import com.lunarentertainment.lunartuya.domain.model.LightDevice
import com.lunarentertainment.lunartuya.domain.model.LightGroup
import com.lunarentertainment.lunartuya.domain.model.TuyaHomeSummary
import com.thingclips.smart.android.user.api.ILoginCallback
import com.thingclips.smart.android.user.api.ILogoutCallback
import com.thingclips.smart.android.user.bean.User
import com.thingclips.smart.home.sdk.ThingHomeSdk
import com.thingclips.smart.home.sdk.bean.HomeBean
import com.thingclips.smart.home.sdk.callback.IThingGetHomeListCallback
import com.thingclips.smart.home.sdk.callback.IThingHomeResultCallback
import com.thingclips.smart.sdk.api.IDevListener
import com.thingclips.smart.sdk.api.IResultCallback
import com.thingclips.smart.sdk.api.IThingDevice
import com.thingclips.smart.sdk.bean.DeviceBean
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class ThingHomeSdkGateway @Inject constructor() : TuyaSdkGateway {

    private val _deviceEvents = MutableSharedFlow<TuyaDeviceEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val deviceEvents: Flow<TuyaDeviceEvent> = _deviceEvents.asSharedFlow()

    private val activeDevices = ConcurrentHashMap<String, IThingDevice>()

    override val isSdkConfigured: Boolean
        get() = TuyaSdkRuntime.isInitialized

    override val isLoggedIn: Boolean
        get() = isSdkConfigured && runCatching {
            ThingHomeSdk.getUserInstance().isLogin
        }.getOrDefault(false)

    override val currentUserLabel: String?
        get() = if (!isLoggedIn) {
            null
        } else {
            runCatching {
                val user = ThingHomeSdk.getUserInstance().user
                user?.email?.takeIf { it.isNotBlank() }
                    ?: user?.nickName?.takeIf { it.isNotBlank() }
                    ?: user?.username?.takeIf { it.isNotBlank() }
                    ?: user?.mobile?.takeIf { it.isNotBlank() }
                    ?: "Tuya Account"
            }.getOrNull()
        }

    override suspend fun loginWithEmail(
        countryCode: String,
        email: String,
        password: String
    ): Result<String> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            ThingHomeSdk.getUserInstance().loginWithEmail(
                countryCode.trim(),
                email.trim(),
                password,
                object : ILoginCallback {
                    override fun onSuccess(user: User?) {
                        if (cont.isActive) {
                            val label = user?.email?.takeIf { it.isNotBlank() }
                                ?: user?.nickName?.takeIf { it.isNotBlank() }
                                ?: email.trim()
                            cont.resume(Result.success(label))
                        }
                    }

                    override fun onError(code: String?, error: String?) {
                        if (cont.isActive) {
                            cont.resume(
                                Result.failure(
                                    IllegalStateException(error ?: "Login failed (${code ?: "unknown"})")
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    override suspend fun loginWithPhone(
        countryCode: String,
        phone: String,
        password: String
    ): Result<String> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            ThingHomeSdk.getUserInstance().loginWithPhonePassword(
                countryCode.trim(),
                phone.trim(),
                password,
                object : ILoginCallback {
                    override fun onSuccess(user: User?) {
                        if (cont.isActive) {
                            val label = user?.mobile?.takeIf { it.isNotBlank() }
                                ?: user?.nickName?.takeIf { it.isNotBlank() }
                                ?: phone.trim()
                            cont.resume(Result.success(label))
                        }
                    }

                    override fun onError(code: String?, error: String?) {
                        if (cont.isActive) {
                            cont.resume(
                                Result.failure(
                                    IllegalStateException(error ?: "Login failed (${code ?: "unknown"})")
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    override suspend fun logout(): Result<Unit> {
        release()
        if (!isSdkConfigured) {
            return Result.success(Unit)
        }
        return suspendCancellableCoroutine { cont ->
            ThingHomeSdk.getUserInstance().logout(object : ILogoutCallback {
                override fun onSuccess() {
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }

                override fun onError(code: String?, error: String?) {
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(error ?: "Logout failed (${code ?: "unknown"})")
                            )
                        )
                    }
                }
            })
        }
    }

    override suspend fun queryHomeList(): Result<List<TuyaHomeSummary>> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            ThingHomeSdk.getHomeManagerInstance().queryHomeList(object : IThingGetHomeListCallback {
                override fun onSuccess(homeBeans: MutableList<HomeBean>?) {
                    if (cont.isActive) {
                        val summaries = homeBeans.orEmpty().map { bean ->
                            TuyaHomeSummary(
                                homeId = bean.homeId,
                                name = bean.name?.takeIf { it.isNotBlank() } ?: "Home ${bean.homeId}"
                            )
                        }
                        cont.resume(Result.success(summaries))
                    }
                }

                override fun onError(errorCode: String?, errorMsg: String?) {
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(errorMsg ?: "Failed to query homes ($errorCode)")
                            )
                        )
                    }
                }
            })
        }
    }

    override suspend fun loadHomeDetail(homeId: Long): Result<TuyaHomeSnapshot> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            ThingHomeSdk.newHomeInstance(homeId).getHomeDetail(object : IThingHomeResultCallback {
                override fun onSuccess(bean: HomeBean?) {
                    if (!cont.isActive) return
                    if (bean == null) {
                        cont.resume(Result.failure(IllegalStateException("Empty home detail for $homeId")))
                        return
                    }
                    val snapshot = mapHomeBean(bean)
                    registerDeviceListeners(snapshot.devices.map { it.id })
                    cont.resume(Result.success(snapshot))
                }

                override fun onError(errorCode: String?, errorMsg: String?) {
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(errorMsg ?: "Failed to load home $homeId ($errorCode)")
                            )
                        )
                    }
                }
            })
        }
    }

    override suspend fun publishDeviceDps(deviceId: String, dpsJson: String): Result<Unit> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            val cached = activeDevices[deviceId]
            val device = cached ?: ThingHomeSdk.newDeviceInstance(deviceId)
            val destroyEphemeral: () -> Unit = {
                if (cached == null) {
                    runCatching { device.onDestroy() }
                }
            }
            cont.invokeOnCancellation { destroyEphemeral() }
            device.publishDps(dpsJson, object : IResultCallback {
                override fun onSuccess() {
                    destroyEphemeral()
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }

                override fun onError(code: String?, error: String?) {
                    destroyEphemeral()
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(error ?: "DP publish failed ($code)")
                            )
                        )
                    }
                }
            })
        }
    }

    override suspend fun publishGroupDps(groupId: Long, dpsJson: String): Result<Unit> {
        if (!isSdkConfigured) {
            return Result.failure(unconfiguredError())
        }
        return suspendCancellableCoroutine { cont ->
            val group = ThingHomeSdk.newGroupInstance(groupId)
            group.publishDps(dpsJson, object : IResultCallback {
                override fun onSuccess() {
                    runCatching { group.onDestroy() }
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }

                override fun onError(code: String?, error: String?) {
                    runCatching { group.onDestroy() }
                    if (cont.isActive) {
                        cont.resume(
                            Result.failure(
                                IllegalStateException(error ?: "Group DP publish failed ($code)")
                            )
                        )
                    }
                }
            })
        }
    }

    override fun release() {
        activeDevices.values.forEach { device ->
            runCatching {
                device.unRegisterDevListener()
                device.onDestroy()
            }
        }
        activeDevices.clear()
    }

    private fun registerDeviceListeners(deviceIds: List<String>) {
        release()
        deviceIds.forEach { devId ->
            val device = ThingHomeSdk.newDeviceInstance(devId)
            device.registerDevListener(object : IDevListener {
                override fun onDpUpdate(devId: String?, dpStr: String?) {
                    if (devId.isNullOrBlank() || dpStr.isNullOrBlank()) return
                    val parsed = runCatching {
                        val jsonObj = JSON.parseObject(dpStr)
                        jsonObj?.entries?.associate { it.key to it.value } ?: emptyMap()
                    }.getOrDefault(emptyMap())
                    if (parsed.isNotEmpty()) {
                        _deviceEvents.tryEmit(TuyaDeviceEvent.DpUpdated(devId, parsed))
                    }
                }

                override fun onRemoved(devId: String?) {
                    if (!devId.isNullOrBlank()) {
                        _deviceEvents.tryEmit(TuyaDeviceEvent.DeviceRemoved(devId))
                    }
                }

                override fun onStatusChanged(devId: String?, online: Boolean) {
                    if (!devId.isNullOrBlank()) {
                        _deviceEvents.tryEmit(TuyaDeviceEvent.StatusChanged(devId, online))
                    }
                }

                override fun onNetworkStatusChanged(devId: String?, status: Boolean) = Unit

                override fun onDevInfoUpdate(devId: String?) = Unit
            })
            activeDevices[devId] = device
        }
    }

    private fun mapHomeBean(bean: HomeBean): TuyaHomeSnapshot {
        val rooms = bean.rooms.orEmpty()
        val roomLookup = mutableMapOf<String, Pair<String, String>>()
        val roomGroups = mutableListOf<LightGroup>()

        rooms.forEach { room ->
            val roomId = "room_${room.roomId}"
            val roomName = room.name?.takeIf { it.isNotBlank() } ?: "Room ${room.roomId}"
            val roomDevIds = room.getDeviceList().orEmpty().mapNotNull { it.devId }
            roomDevIds.forEach { devId ->
                roomLookup[devId] = roomId to roomName
            }
            if (roomDevIds.isNotEmpty()) {
                roomGroups.add(
                    LightGroup(
                        id = roomId,
                        name = roomName,
                        deviceIds = roomDevIds
                    )
                )
            }
        }

        val mappings = mutableMapOf<String, DeviceDpMapping>()
        val rawDevices = bean.deviceList.orEmpty()
        val mappedDevices = rawDevices
            .filter { !it.devId.isNullOrBlank() }
            .filter { isLightingDevice(it) || rawDevices.size <= 12 }
            .map { dev ->
                val devId = dev.devId!!
                val schemaMap = dev.getSchemaMap().orEmpty()
                val codeToId = buildMap {
                    schemaMap.forEach { (id, schema) ->
                        val code = schema.code
                        if (!code.isNullOrBlank()) {
                            put(code, id)
                        }
                    }
                }
                val mapping = TuyaDpCodec.resolveMapping(codeToId)
                mappings[devId] = mapping

                val (roomId, roomName) = roomLookup[devId] ?: ("room_unassigned" to "General")
                val baseDevice = LightDevice(
                    id = devId,
                    name = dev.getName()?.takeIf { it.isNotBlank() } ?: "Smart Light",
                    roomId = roomId,
                    roomName = roomName,
                    type = inferDeviceType(dev),
                    isOn = false,
                    brightness = 0.85f,
                    kelvin = 4000,
                    colorArgb = ColorUtils.kelvinToArgb(4000),
                    mode = LightColorMode.WHITE_KELVIN,
                    isOnline = dev.isOnline ?: true
                )
                TuyaDpCodec.applyDpsToDevice(baseDevice, dev.getDps().orEmpty(), mapping)
            }

        val nativeTuyaGroups = bean.groupList.orEmpty().mapNotNull { groupBean ->
            val ids = groupBean.devIds.orEmpty().ifEmpty {
                groupBean.deviceBeans.orEmpty().mapNotNull { it.devId }
            }
            if (ids.isEmpty()) {
                null
            } else {
                LightGroup(
                    id = "tuya_group_${groupBean.id}",
                    name = groupBean.name?.takeIf { it.isNotBlank() } ?: "Group ${groupBean.id}",
                    deviceIds = ids,
                    tuyaGroupId = groupBean.id
                )
            }
        }

        val allGroup = LightGroup(
            id = "group_all",
            name = "All Lights",
            deviceIds = mappedDevices.map { it.id }
        )

        val groups = buildList {
            if (mappedDevices.isNotEmpty()) add(allGroup)
            addAll(roomGroups)
            addAll(nativeTuyaGroups)
        }

        return TuyaHomeSnapshot(
            homeId = bean.homeId,
            homeName = bean.name?.takeIf { it.isNotBlank() } ?: "Home ${bean.homeId}",
            devices = mappedDevices,
            groups = groups,
            deviceMappings = mappings
        )
    }

    private fun isLightingDevice(device: DeviceBean): Boolean {
        val category = (device.category ?: device.categoryCode).orEmpty().lowercase()
        return category in setOf("dj", "dd", "dc", "xdd", "fwd", "fwl", "fsd", "gyd", "tyndj", "sxd")
    }

    private fun inferDeviceType(device: DeviceBean): DeviceType {
        val category = (device.category ?: device.categoryCode).orEmpty().lowercase()
        val nameLower = device.getName().orEmpty().lowercase()
        return when {
            category == "dd" || nameLower.contains("strip") -> DeviceType.LIGHT_STRIP
            category == "xdd" || nameLower.contains("ceiling") -> DeviceType.CEILING_LIGHT
            category == "fwd" || category == "fwl" || nameLower.contains("floor") -> DeviceType.FLOOR_LAMP
            else -> DeviceType.BULB
        }
    }

    private fun unconfiguredError(): IllegalStateException = IllegalStateException(
        "Tuya SDK not configured. Add THING_SMART_APPKEY/THING_SMART_SECRET to local.properties and run ./scripts/setup_tuya.sh."
    )
}
