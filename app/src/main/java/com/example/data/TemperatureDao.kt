package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TemperatureDao {
    @Query("SELECT * FROM temperature_readings ORDER BY timestamp ASC")
    fun getAllReadings(): Flow<List<TemperatureReading>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: TemperatureReading)

    @Query("DELETE FROM temperature_readings WHERE id = :id")
    suspend fun deleteReadingById(id: Int)

    @Query("DELETE FROM temperature_readings")
    suspend fun clearAllReadings()
}
