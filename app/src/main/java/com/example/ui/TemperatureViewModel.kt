package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.TemperatureReading
import com.example.data.TemperatureRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F")
}

class TemperatureViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val repository: TemperatureRepository
    val allReadings: StateFlow<List<TemperatureReading>>

    // Hardware sensor variables
    private val sensorManager: SensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val tempSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)

    // UI state flows
    private val _isSensorAvailable = MutableStateFlow(false)
    val isSensorAvailable: StateFlow<Boolean> = _isSensorAvailable.asStateFlow()

    private val _isSimulationMode = MutableStateFlow(true)
    val isSimulationMode: StateFlow<Boolean> = _isSimulationMode.asStateFlow()

    private val _currentTemperature = MutableStateFlow<Float?>(null)
    val currentTemperature: StateFlow<Float?> = _currentTemperature.asStateFlow()

    private val _isLoggingActive = MutableStateFlow(true)
    val isLoggingActive: StateFlow<Boolean> = _isLoggingActive.asStateFlow()

    private val _loggingIntervalSeconds = MutableStateFlow(5)
    val loggingIntervalSeconds: StateFlow<Int> = _loggingIntervalSeconds.asStateFlow()

    private val _temperatureUnit = MutableStateFlow(TemperatureUnit.CELSIUS)
    val temperatureUnit: StateFlow<TemperatureUnit> = _temperatureUnit.asStateFlow()

    // Simulation configuration
    private val _simulationBaseTemp = MutableStateFlow(24.0f) // default to average comfortable room temp
    val simulationBaseTemp: StateFlow<Float> = _simulationBaseTemp.asStateFlow()

    private val _simulationFluctuation = MutableStateFlow(1.5f)
    val simulationFluctuation: StateFlow<Float> = _simulationFluctuation.asStateFlow()

    // Background jobs
    private var loggingJob: Job? = null
    private var simulationJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TemperatureRepository(database.temperatureDao())
        allReadings = repository.allReadings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Check sensor availability
        val hasSensor = tempSensor != null
        _isSensorAvailable.value = hasSensor

        if (hasSensor) {
            // If hardware sensor is present, default to it
            _isSimulationMode.value = false
            registerSensor()
        } else {
            // Otherwise, default to simulation
            _isSimulationMode.value = true
            startSimulationEngine()
        }

        // Start real-time automatic logging loop
        startLoggingLoop()
    }

    // --- Sensor Registration ---
    fun registerSensor() {
        if (_isSensorAvailable.value && !_isSimulationMode.value) {
            tempSensor?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
    }

    fun unregisterSensor() {
        if (!_isSimulationMode.value) {
            sensorManager.unregisterListener(this)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!_isSimulationMode.value && event != null && event.sensor.type == Sensor.TYPE_AMBIENT_TEMPERATURE) {
            _currentTemperature.value = event.values[0]
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not used
    }

    // --- Simulation Engine ---
    private fun startSimulationEngine() {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            var tick = 0.0
            while (true) {
                if (_isSimulationMode.value) {
                    // Generate a dynamic and smooth temperature wave:
                    // Base Temp + Sine wave fluctuation + small random walks
                    val sineVal = sin(tick) * _simulationFluctuation.value
                    val noise = (Random.nextFloat() * 0.4f - 0.2f)
                    _currentTemperature.value = (_simulationBaseTemp.value + sineVal + noise).toFloat()
                    tick += 0.1
                }
                delay(1000) // Update simulation display every 1 second
            }
        }
    }

    private fun stopSimulationEngine() {
        simulationJob?.cancel()
        simulationJob = null
    }

    // --- Logging loop ---
    private fun startLoggingLoop() {
        loggingJob?.cancel()
        loggingJob = viewModelScope.launch {
            while (true) {
                if (_isLoggingActive.value) {
                    _currentTemperature.value?.let { currentTemp ->
                        logTemperature(currentTemp)
                    }
                }
                delay(_loggingIntervalSeconds.value * 1000L)
            }
        }
    }

    // --- Public controls ---
    fun toggleSimulationMode(enable: Boolean) {
        if (enable == _isSimulationMode.value) return

        if (enable) {
            unregisterSensor()
            _isSimulationMode.value = true
            startSimulationEngine()
        } else {
            if (_isSensorAvailable.value) {
                stopSimulationEngine()
                _isSimulationMode.value = false
                registerSensor()
            }
        }
    }

    fun toggleLoggingActive() {
        _isLoggingActive.value = !_isLoggingActive.value
    }

    fun updateLoggingInterval(seconds: Int) {
        _loggingIntervalSeconds.value = seconds.coerceIn(2, 60)
        // Restart the logging loop immediately with the new interval
        startLoggingLoop()
    }

    fun toggleTemperatureUnit() {
        _temperatureUnit.value = if (_temperatureUnit.value == TemperatureUnit.CELSIUS) {
            TemperatureUnit.FAHRENHEIT
        } else {
            TemperatureUnit.CELSIUS
        }
    }

    fun updateSimulationBaseTemp(temp: Float) {
        _simulationBaseTemp.value = temp.coerceIn(10f, 50f)
    }

    fun updateSimulationFluctuation(fluctuation: Float) {
        _simulationFluctuation.value = fluctuation.coerceIn(0.1f, 10f)
    }

    fun logCurrentNow() {
        viewModelScope.launch {
            _currentTemperature.value?.let { currentTemp ->
                logTemperature(currentTemp)
            }
        }
    }

    private suspend fun logTemperature(temp: Float) {
        val reading = TemperatureReading(
            timestamp = System.currentTimeMillis(),
            temperature = temp,
            isSimulated = _isSimulationMode.value
        )
        repository.insert(reading)
    }

    fun deleteReading(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearAllReadings() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    // --- Clean up ---
    override fun onCleared() {
        super.onCleared()
        unregisterSensor()
        stopSimulationEngine()
        loggingJob?.cancel()
    }

    // --- Export Generators ---
    fun generateCSVExport(): String {
        val readings = allReadings.value
        val sb = StringBuilder()
        sb.append("ID,Timestamp,Date_Time,Temperature_Celsius,Temperature_Fahrenheit,Is_Simulated\n")
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        readings.forEach {
            val dateStr = sdf.format(Date(it.timestamp))
            val tempF = it.temperature * 9f / 5f + 32f
            sb.append("${it.id},${it.timestamp},\"$dateStr\",${"%.2f".format(Locale.US, it.temperature)},${"%.2f".format(Locale.US, tempF)},${it.isSimulated}\n")
        }
        return sb.toString()
    }

    fun generateJSONExport(): String {
        val readings = allReadings.value
        val sb = StringBuilder()
        sb.append("[\n")
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        readings.forEachIndexed { index, it ->
            val dateStr = sdf.format(Date(it.timestamp))
            val tempF = it.temperature * 9f / 5f + 32f
            sb.append("  {\n")
            sb.append("    \"id\": ${it.id},\n")
            sb.append("    \"timestamp\": ${it.timestamp},\n")
            sb.append("    \"dateTime\": \"$dateStr\",\n")
            sb.append("    \"temperature_celsius\": ${"%.2f".format(Locale.US, it.temperature)},\n")
            sb.append("    \"temperature_fahrenheit\": ${"%.2f".format(Locale.US, tempF)},\n")
            sb.append("    \"is_simulated\": ${it.isSimulated}\n")
            sb.append("  }")
            if (index < readings.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("]")
        return sb.toString()
    }
}
