package com.speedxinim.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThermalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: ThermalSampleEntity)

    @Query("SELECT * FROM thermal_samples ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<ThermalSampleEntity>>

    @Query("SELECT * FROM thermal_samples WHERE temperatureCelsius >= :threshold ORDER BY temperatureCelsius DESC, timestampMillis DESC LIMIT 10")
    fun observePeaks(threshold: Float = 39.0f): Flow<List<ThermalSampleEntity>>
}
