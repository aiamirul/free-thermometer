package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TemperatureReading
import com.example.ui.TemperatureUnit
import com.example.ui.TemperatureViewModel
import com.example.ui.components.InteractiveTempChart
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: TemperatureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    ThermalDashboardScreen(
                        viewModel = viewModel,
                        paddingValues = innerPadding
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-register listener if hardware sensor is active
        viewModel.registerSensor()
    }

    override fun onPause() {
        super.onPause()
        viewModel.unregisterSensor()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isDark) {
        Color(0xFF1E293B).copy(alpha = 0.40f)
    } else {
        Color.White.copy(alpha = 0.45f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermalDashboardScreen(
    viewModel: TemperatureViewModel,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Observe ViewModel states
    val readings by viewModel.allReadings.collectAsStateWithLifecycle()
    val isSensorAvailable by viewModel.isSensorAvailable.collectAsStateWithLifecycle()
    val isSimulationMode by viewModel.isSimulationMode.collectAsStateWithLifecycle()
    val currentTemp by viewModel.currentTemperature.collectAsStateWithLifecycle()
    val isLoggingActive by viewModel.isLoggingActive.collectAsStateWithLifecycle()
    val loggingIntervalSeconds by viewModel.loggingIntervalSeconds.collectAsStateWithLifecycle()
    val temperatureUnit by viewModel.temperatureUnit.collectAsStateWithLifecycle()

    val simulationBaseTemp by viewModel.simulationBaseTemp.collectAsStateWithLifecycle()
    val simulationFluctuation by viewModel.simulationFluctuation.collectAsStateWithLifecycle()

    // Dialog state
    var showClearDialog by remember { mutableStateOf(false) }

    // Share utility
    fun shareExport(filename: String, textContent: String) {
        try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, textContent)
                putExtra(Intent.EXTRA_TITLE, filename)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share Heat Logs")
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val isDark = isSystemInDarkTheme()
    val bgBaseColor = if (isDark) Color(0xFF0C0E17) else Color(0xFFEBF1FF)
    val bubbleBlue = if (isDark) Color(0xFF1D4ED8).copy(alpha = 0.15f) else Color(0xFF93C5FD).copy(alpha = 0.40f)
    val bubblePurple = if (isDark) Color(0xFF6B21A8).copy(alpha = 0.15f) else Color(0xFFD8B4FE).copy(alpha = 0.40f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(bgBaseColor)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bubbleBlue, Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = size.width * 0.75f
                    ),
                    center = Offset(0f, 0f),
                    radius = size.width * 0.75f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bubblePurple, Color.Transparent),
                        center = Offset(size.width, size.height),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width, size.height),
                    radius = size.width * 0.85f
                )
            }
            .padding(paddingValues)
    ) {
        // 1. Custom Top Bar
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeviceThermostat,
                        contentDescription = "Thermal Log Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Thermal Log",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            actions = {
                // Unit Switch Chip
                InputChip(
                    selected = true,
                    onClick = { viewModel.toggleTemperatureUnit() },
                    label = {
                        Text(
                            text = if (temperatureUnit == TemperatureUnit.CELSIUS) "°C → °F" else "°F → °C",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = InputChipDefaults.inputChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.padding(end = 12.dp).testTag("unit_toggle_chip")
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )

        // Main Scrollable Area (Adaptive width)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sensor Status Banner
            val bannerBgColor = if (isSimulationMode) {
                if (isDark) Color(0xFF1E293B).copy(alpha = 0.40f) else Color(0xFFDBEAFE).copy(alpha = 0.50f)
            } else {
                if (isDark) Color(0xFF065F46).copy(alpha = 0.30f) else Color(0xFFD1FAE5).copy(alpha = 0.60f)
            }
            val bannerBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.70f)
            val bannerTitleColor = if (isSimulationMode) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                if (isDark) Color(0xFF81C784) else Color(0xFF1B5E20)
            }
            val bannerDescColor = if (isSimulationMode) {
                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
            } else {
                if (isDark) Color(0xFFA5D6A7) else Color(0xFF2E7D32)
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = bannerBgColor
                ),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, bannerBorderColor),
                modifier = Modifier.fillMaxWidth().testTag("sensor_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Sensor Status info",
                        tint = if (isSimulationMode) MaterialTheme.colorScheme.secondary else (if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSimulationMode) {
                                if (isSensorAvailable) "Simulation Mode Active" else "Demo Mode (Hardware Sensor Missing)"
                            } else {
                                "Real Hardware Thermometer Active"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = bannerTitleColor
                        )
                        Text(
                            text = if (isSimulationMode) {
                                if (isSensorAvailable) "Simulating smoothly. Toggle below to use hardware sensor." else "Your device lacks an ambient heat sensor. Showing dynamic values."
                            } else {
                                "Reading live microclimatic data directly from physical sensors."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerDescColor
                        )
                    }
                    if (isSensorAvailable) {
                        Switch(
                            checked = !isSimulationMode,
                            onCheckedChange = { useHardware -> viewModel.toggleSimulationMode(!useHardware) },
                            modifier = Modifier.testTag("hardware_sensor_switch")
                        )
                    }
                }
            }

            // 2. Hero Widget - Gauge
            GlassCard(
                modifier = Modifier.fillMaxWidth().testTag("primary_reading_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        // Pulsing status dot
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (isSimulationMode) MaterialTheme.colorScheme.secondary else Color(0xFF4CAF50),
                                    shape = RoundedCornerShape(50)
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSimulationMode) "SIMULATED TELEMETRY" else "LIVE AMBIENT SENSOR",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    currentTemp?.let { temp ->
                        TemperatureGauge(
                            temperature = temp,
                            unit = temperatureUnit,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(vertical = 12.dp)
                        )
                    } ?: run {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Loading thermal telemetry...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Display secondary telemetry values in dynamic styling matching the spec
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "HUMIDITY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "42%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(24.dp)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "PRESSURE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "1012 hPa",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 3. Logger Controls
            GlassCard(
                modifier = Modifier.fillMaxWidth().testTag("logger_controls_card")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isLoggingActive) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = "Logging Status",
                                tint = if (isLoggingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Auto Log: ${if (isLoggingActive) "Active" else "Paused"}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = isLoggingActive,
                            onCheckedChange = { viewModel.toggleLoggingActive() },
                            modifier = Modifier.testTag("logging_toggle_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Interval Selector Slider
                    Text(
                        text = "Log Interval: $loggingIntervalSeconds seconds",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = loggingIntervalSeconds.toFloat(),
                        onValueChange = { viewModel.updateLoggingInterval(it.toInt()) },
                        valueRange = 2f..60f,
                        steps = 58,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("logging_interval_slider")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.logCurrentNow() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("log_now_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add log")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Now")
                        }
                    }
                }
            }

            // 4. Simulation Config (Visible only in simulation mode)
            AnimatedVisibility(
                visible = isSimulationMode,
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("simulation_controls_card")
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Simulation Settings",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Simulation Parameters",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Base Temperature Slider
                        val baseDisplay = if (temperatureUnit == TemperatureUnit.CELSIUS) {
                            "%.1f°C".format(simulationBaseTemp)
                        } else {
                            "%.1f°F".format(simulationBaseTemp * 9f / 5f + 32f)
                        }
                        Text(
                            text = "Base Temperature: $baseDisplay",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = simulationBaseTemp,
                            onValueChange = { viewModel.updateSimulationBaseTemp(it) },
                            valueRange = 10f..45f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("sim_base_temp_slider")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Fluctuation Range Slider
                        val flucDisplay = if (temperatureUnit == TemperatureUnit.CELSIUS) {
                            "%.1f°C".format(simulationFluctuation)
                        } else {
                            "%.1f°F".format(simulationFluctuation * 1.8f)
                        }
                        Text(
                            text = "Fluctuation Area: ± $flucDisplay",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = simulationFluctuation,
                            onValueChange = { viewModel.updateSimulationFluctuation(it) },
                            valueRange = 0.2f..6.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("sim_fluctuation_slider")
                        )
                    }
                }
            }

            // 5. Interactive Chart Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Thermal Activity",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Real-time fluctuation analytics",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }

                        if (readings.isNotEmpty()) {
                            val first = readings.first().temperature
                            val last = readings.last().temperature
                            val diff = last - first
                            val diffSign = if (diff >= 0f) "+" else ""
                            val diffText = if (temperatureUnit == TemperatureUnit.CELSIUS) {
                                "%s%.1f°C".format(diffSign, diff)
                            } else {
                                "%s%.1f°F".format(diffSign, diff * 1.8f)
                            }

                            Box(
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$diffText progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    InteractiveTempChart(
                        readings = readings,
                        unit = temperatureUnit,
                        modifier = Modifier.fillMaxSize().weight(1f)
                    )
                }
            }

            // 6. Action and Sharing Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val csv = viewModel.generateCSVExport()
                        shareExport("thermal_logs_export.csv", csv)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button"),
                    enabled = readings.isNotEmpty()
                ) {
                    Icon(Icons.Default.Download, contentDescription = "CSV icon")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val json = viewModel.generateJSONExport()
                        shareExport("thermal_logs_export.json", json)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button"),
                    enabled = readings.isNotEmpty()
                ) {
                    Icon(Icons.Default.Share, contentDescription = "JSON icon")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", maxLines = 1)
                }

                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("clear_logs_button"),
                    enabled = readings.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Wipe readings",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // 7. Historical Readings Log List Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Log History Icon",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Telemetry Logs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${readings.size} records",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // List of historical readouts (in reverse order, showing newest first)
            val reversedReadings = remember(readings) { readings.reversed() }

            if (reversedReadings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recorded readings yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            } else {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp)
                ) {
                    Column {
                        reversedReadings.forEachIndexed { index, reading ->
                            LogItemRow(
                                reading = reading,
                                unit = temperatureUnit,
                                onDelete = { viewModel.deleteReading(reading.id) }
                            )
                            if (index < reversedReadings.size - 1) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Wipe Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Wipe Database?") },
            text = { Text("This will permanently clear all logged thermal records. This action is irreversible.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllReadings()
                        showClearDialog = false
                        Toast.makeText(context, "Thermal logs wiped successfully", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("wipe_confirm_dialog")
        )
    }
}

@Composable
fun LogItemRow(
    reading: TemperatureReading,
    unit: TemperatureUnit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayTemp = if (unit == TemperatureUnit.CELSIUS) {
        "%.2f°C".format(reading.temperature)
    } else {
        "%.2f°F".format(reading.temperature * 9f / 5f + 32f)
    }

    val timeStr = remember(reading.timestamp) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        sdf.format(Date(reading.timestamp))
    }
    val dateStr = remember(reading.timestamp) {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        sdf.format(Date(reading.timestamp))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("log_item_${reading.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayTemp,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                // Simulated vs Hardware Chip
                Box(
                    modifier = Modifier
                        .background(
                            if (reading.isSimulated) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            } else {
                                Color(0xFFE8F5E9)
                            },
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (reading.isSimulated) "Simulated" else "Hardware",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reading.isSimulated) MaterialTheme.colorScheme.onSecondaryContainer else Color(0xFF1B5E20),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$dateStr at $timeStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_log_btn_${reading.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete record",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun TemperatureGauge(
    temperature: Float,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier
) {
    val displayTemp = if (unit == TemperatureUnit.CELSIUS) temperature else temperature * 9f / 5f + 32f
    val symbol = unit.symbol

    // Dynamic temperature colors
    val gaugeColor = when {
        temperature < 18f -> MaterialTheme.colorScheme.secondary // Cool Cyan Ice
        temperature in 18f..26f -> Color(0xFF4CAF50) // Comfort Green
        temperature in 26f..32f -> Color(0xFFFF9800) // Warming Amber/Orange
        else -> MaterialTheme.colorScheme.primary // Hot Coral Red
    }

    val stateText = when {
        temperature < 18f -> "Cool"
        temperature in 18f..26f -> "Comfortable"
        temperature in 26f..32f -> "Warm"
        else -> "Hot"
    }

    Box(
        modifier = modifier.testTag("temp_gauge"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(190.dp)) {
            val strokeWidth = 14.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val rectSize = Size(diameter, diameter)
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

            // 1. Draw background gauge ring
            drawArc(
                color = Color.LightGray.copy(alpha = 0.15f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Scale Celsius range from 10C (0%) to 45C (100%)
            val minRange = 10f
            val maxRange = 45f
            val percentage = ((temperature - minRange) / (maxRange - minRange)).coerceIn(0f, 1f)
            val sweepAngle = percentage * 270f

            // 2. Draw live heat progress gauge
            drawArc(
                color = gaugeColor,
                startAngle = 135f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Inside display info
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%.2f%s".format(displayTemp, symbol),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("gauge_temp_text")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = gaugeColor.copy(alpha = 0.15f),
                    contentColor = gaugeColor
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("gauge_state_card")
            ) {
                Text(
                    text = stateText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// Keep a simple dummy Greeting function at the bottom so GreetingScreenshotTest remains compatible!
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.DeviceThermostat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Welcome to Thermal Log!",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Logging microclimatic ambient data for $name",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
