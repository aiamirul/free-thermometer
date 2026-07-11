package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "temperature_readings")
data class TemperatureReading(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val temperature: Float, // Always stored in Celsius
    val isSimulated: Boolean
)
