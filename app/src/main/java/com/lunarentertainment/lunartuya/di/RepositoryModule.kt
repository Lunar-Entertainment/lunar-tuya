package com.lunarentertainment.lunartuya.di

import com.lunarentertainment.lunartuya.data.googlehome.AndroidLunarBridgeClient
import com.lunarentertainment.lunartuya.data.googlehome.GoogleHomeGateway
import com.lunarentertainment.lunartuya.data.googlehome.LunarBridgeClient
import com.lunarentertainment.lunartuya.data.googlehome.PlatformGoogleHomeGateway
import com.lunarentertainment.lunartuya.data.repository.TuyaSmartLightRepository
import com.lunarentertainment.lunartuya.data.tuya.ThingHomeSdkGateway
import com.lunarentertainment.lunartuya.data.tuya.TuyaSdkGateway
import com.lunarentertainment.lunartuya.domain.repository.SmartLightRepository
import com.lunarentertainment.lunartuya.service.AndroidGradientLoopController
import com.lunarentertainment.lunartuya.service.GradientLoopController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTuyaSdkGateway(
        impl: ThingHomeSdkGateway
    ): TuyaSdkGateway

    @Binds
    @Singleton
    abstract fun bindGoogleHomeGateway(
        impl: PlatformGoogleHomeGateway
    ): GoogleHomeGateway

    @Binds
    @Singleton
    abstract fun bindLunarBridgeClient(
        impl: AndroidLunarBridgeClient
    ): LunarBridgeClient

    @Binds
    @Singleton
    abstract fun bindGradientLoopController(
        impl: AndroidGradientLoopController
    ): GradientLoopController

    @Binds
    @Singleton
    abstract fun bindSmartLightRepository(
        impl: TuyaSmartLightRepository
    ): SmartLightRepository
}
