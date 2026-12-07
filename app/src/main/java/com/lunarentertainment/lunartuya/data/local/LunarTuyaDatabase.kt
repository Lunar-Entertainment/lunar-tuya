package com.lunarentertainment.lunartuya.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [AppMetadataEntity::class],
    version = 1,
    exportSchema = true
)
abstract class LunarTuyaDatabase : RoomDatabase() {
    abstract fun appMetadataDao(): AppMetadataDao
}
