package com.example.data

import kotlinx.coroutines.flow.Flow

class TemperatureRepository(private val temperatureDao: TemperatureDao) {
    val allReadings: Flow<List<TemperatureReading>> = temperatureDao.getAllReadings()

    suspend fun insert(reading: TemperatureReading) {
        temperatureDao.insertReading(reading)
    }

    suspend fun deleteById(id: Int) {
        temperatureDao.deleteReadingById(id)
    }

    suspend fun clearAll() {
        temperatureDao.clearAllReadings()
    }
}
