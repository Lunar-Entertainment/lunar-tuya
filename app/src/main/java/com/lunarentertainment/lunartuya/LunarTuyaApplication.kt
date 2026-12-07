package com.lunarentertainment.lunartuya

import android.app.Application
import android.content.Context
import com.thingclips.smart.home.sdk.ThingHomeSdk
import dagger.hilt.android.HiltAndroidApp

object TuyaSdkRuntime {
    @Volatile
    var isInitialized: Boolean = false
        private set

    fun hasSecurityImageAsset(context: Context): Boolean = runCatching {
        context.assets.open("t_s.bmp").use { true }
    }.getOrDefault(false)

    fun initIfConfigured(application: Application) {
        if (!BuildConfig.HAS_TUYA_CREDENTIALS || !hasSecurityImageAsset(application)) {
            isInitialized = false
            return
        }
        isInitialized = runCatching {
            ThingHomeSdk.init(application)
            ThingHomeSdk.setDebugMode(BuildConfig.DEBUG)
            true
        }.getOrDefault(false)
    }
}

@HiltAndroidApp
class LunarTuyaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TuyaSdkRuntime.initIfConfigured(this)
    }

    override fun onTerminate() {
        if (TuyaSdkRuntime.isInitialized) {
            runCatching { ThingHomeSdk.onDestroy() }
        }
        super.onTerminate()
    }
}
