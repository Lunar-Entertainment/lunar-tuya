package com.lunarentertainment.lunartuya.di

import android.content.Context
import androidx.room.Room
import com.lunarentertainment.lunartuya.data.local.AppMetadataDao
import com.lunarentertainment.lunartuya.data.local.LunarTuyaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): LunarTuyaDatabase = Room.databaseBuilder(
        context,
        LunarTuyaDatabase::class.java,
        "lunar_tuya.db"
    ).build()

    @Provides
    fun provideAppMetadataDao(database: LunarTuyaDatabase): AppMetadataDao =
        database.appMetadataDao()
}
