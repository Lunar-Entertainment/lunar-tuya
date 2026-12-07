package com.lunarentertainment.lunartuya.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetadataDao {
    @Query("SELECT * FROM app_metadata ORDER BY key ASC")
    fun observeAll(): Flow<List<AppMetadataEntity>>

    @Upsert
    suspend fun upsert(entry: AppMetadataEntity)
}
