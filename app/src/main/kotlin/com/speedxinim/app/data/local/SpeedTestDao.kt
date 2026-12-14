package com.speedxinim.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedTestDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SpeedTestHistoryEntity)

    @Query("SELECT * FROM speed_test_history ORDER BY timestampMillis DESC LIMIT 20")
    fun observeRecent(): Flow<List<SpeedTestHistoryEntity>>

    @Query("DELETE FROM speed_test_history")
    suspend fun clearAll()
}
