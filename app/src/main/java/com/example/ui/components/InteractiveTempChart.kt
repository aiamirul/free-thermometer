package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TemperatureReading
import com.example.ui.TemperatureUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InteractiveTempChart(
    readings: List<TemperatureReading>,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier
) {
    if (readings.size < 2) {
        Box(
            modifier = modifier
                .background(
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(16.dp)
                )
                .testTag("empty_chart_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShowChart,
                    contentDescription = "No data",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Insufficient Data",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Log at least 2 readings to generate real-time analytics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelTextStyle = TextStyle(
        color = textColor,
        fontSize = 10.sp
    )

    // Touch and drag inspection states
    var activeTouchX by remember { mutableStateOf<Float?>(null) }
    var selectedReading by remember { mutableStateOf<TemperatureReading?>(null) }

    // Constants for padding
    val paddingLeftDp = 48.dp
    val paddingRightDp = 16.dp
    val paddingTopDp = 24.dp
    val paddingBottomDp = 24.dp

    val paddingLeft = with(density) { paddingLeftDp.toPx() }
    val paddingRight = with(density) { paddingRightDp.toPx() }
    val paddingTop = with(density) { paddingTopDp.toPx() }
    val paddingBottom = with(density) { paddingBottomDp.toPx() }

    // Find bounds
    val firstTime = readings.first().timestamp
    val lastTime = readings.last().timestamp
    val timeRange = (lastTime - firstTime).coerceAtLeast(1L)

    val minTempRaw = readings.minOf { it.temperature }
    val maxTempRaw = readings.maxOf { it.temperature }
    val tempRangeRaw = (maxTempRaw - minTempRaw).coerceAtLeast(0.1f)

    // Give Y bounds some comfortable padding so the line doesn't clip
    val tempBuffer = tempRangeRaw * 0.15f
    val yMin = minTempRaw - tempBuffer
    val yMax = maxTempRaw + tempBuffer
    val yRange = (yMax - yMin).coerceAtLeast(0.1f)

    // Format helpers
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }

    Box(
        modifier = modifier
            .background(
                Color.Transparent,
                shape = RoundedCornerShape(20.dp)
            )
            .padding(8.dp)
            .testTag("interactive_chart")
    ) {
        Column {
            // Selected point inspection banner
            selectedReading?.let { reading ->
                val displayTemp = if (unit == TemperatureUnit.CELSIUS) {
                    "%.2f°C".format(reading.temperature)
                } else {
                    "%.2f°F".format(reading.temperature * 9f / 5f + 32f)
                }
                val timeStr = SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(reading.timestamp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (reading.isSimulated) Color.Magenta else MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(50)
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Inspecting: $displayTemp",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            } ?: run {
                // Default brief stats header when not inspecting
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    val avgTemp = readings.map { it.temperature }.average().toFloat()
                    val avgDisplay = if (unit == TemperatureUnit.CELSIUS) {
                        "%.1f°C".format(avgTemp)
                    } else {
                        "%.1f°F".format(avgTemp * 9f / 5f + 32f)
                    }
                    Text(
                        text = "Real-time Trend (${readings.size} points)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Session Avg: $avgDisplay",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // The main Canvas for drawing
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .pointerInput(readings) {
                        detectTapGestures(
                            onPress = { offset ->
                                val x = offset.x
                                activeTouchX = x
                                selectedReading = findClosestReading(x, readings, paddingLeft, size.width - paddingRight, firstTime, lastTime)
                            }
                        )
                    }
                    .pointerInput(readings) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val x = offset.x
                                activeTouchX = x
                                selectedReading = findClosestReading(x, readings, paddingLeft, size.width - paddingRight, firstTime, lastTime)
                            },
                            onDragEnd = {
                                activeTouchX = null
                                selectedReading = null
                            },
                            onDragCancel = {
                                activeTouchX = null
                                selectedReading = null
                            },
                            onDrag = { change, _ ->
                                val x = change.position.x
                                activeTouchX = x
                                selectedReading = findClosestReading(x, readings, paddingLeft, size.width - paddingRight, firstTime, lastTime)
                            }
                        )
                    }
            ) {
                val width = size.width
                val height = size.height

                val chartWidth = width - paddingLeft - paddingRight
                val chartHeight = height - paddingTop - paddingBottom

                if (chartWidth <= 0 || chartHeight <= 0) return@Canvas

                // 1. Draw Gridlines & Y-Axis labels
                val gridLineCount = 4
                for (i in 0..gridLineCount) {
                    val fraction = i.toFloat() / gridLineCount
                    val y = paddingTop + chartHeight * fraction
                    val tempValue = yMax - (fraction * yRange)

                    // Draw dashed horizontal lines
                    drawLine(
                        color = gridColor,
                        start = Offset(paddingLeft, y),
                        end = Offset(width - paddingRight, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Convert to display unit
                    val tempLabel = if (unit == TemperatureUnit.CELSIUS) {
                        "%.1f°".format(tempValue)
                    } else {
                        "%.1f°".format(tempValue * 9f / 5f + 32f)
                    }

                    // Measure text for perfect centering
                    val textLayoutResult = textMeasurer.measure(
                        text = tempLabel,
                        style = labelTextStyle
                    )
                    drawText(
                        textLayoutResult = textLayoutResult,
                        topLeft = Offset(paddingLeft - textLayoutResult.size.width - 8f, y - textLayoutResult.size.height / 2f)
                    )
                }

                // 2. Map coordinates of points
                val points = readings.map { reading ->
                    val x = paddingLeft + ((reading.timestamp - firstTime).toFloat() / timeRange * chartWidth)
                    val y = paddingTop + ((1f - (reading.temperature - yMin) / yRange) * chartHeight)
                    Offset(x, y)
                }

                // 3. Draw gradient fill area under the curve
                if (points.isNotEmpty()) {
                    val fillPath = Path().apply {
                        moveTo(points.first().x, paddingTop + chartHeight)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, paddingTop + chartHeight)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.4f),
                                primaryColor.copy(alpha = 0.0f)
                            ),
                            startY = paddingTop,
                            endY = paddingTop + chartHeight
                        )
                    )
                }

                // 4. Draw connection line
                if (points.isNotEmpty()) {
                    val strokePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = strokePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                // 5. Draw first and last time labels (X-Axis)
                if (readings.isNotEmpty()) {
                    // First point timestamp label
                    val firstTimeLabel = timeFormatter.format(Date(firstTime))
                    val firstLayout = textMeasurer.measure(firstTimeLabel, style = labelTextStyle)
                    drawText(
                        textLayoutResult = firstLayout,
                        topLeft = Offset(paddingLeft, paddingTop + chartHeight + 8f)
                    )

                    // Last point timestamp label
                    val lastTimeLabel = timeFormatter.format(Date(lastTime))
                    val lastLayout = textMeasurer.measure(lastTimeLabel, style = labelTextStyle)
                    drawText(
                        textLayoutResult = lastLayout,
                        topLeft = Offset(width - paddingRight - lastLayout.size.width, paddingTop + chartHeight + 8f)
                    )
                }

                // 6. Draw interactive touch inspector vertical guide and bubble
                selectedReading?.let { reading ->
                    val x = paddingLeft + ((reading.timestamp - firstTime).toFloat() / timeRange * chartWidth)
                    val y = paddingTop + ((1f - (reading.temperature - yMin) / yRange) * chartHeight)

                    // Vertical guideline
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.8f),
                        start = Offset(x, paddingTop),
                        end = Offset(x, paddingTop + chartHeight),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                    )

                    // Glow circle at point
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.3f),
                        radius = 12.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = if (reading.isSimulated) Color.Magenta else primaryColor,
                        radius = 6.dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

private fun findClosestReading(
    touchX: Float,
    readings: List<TemperatureReading>,
    paddingLeft: Float,
    paddingRightBoundary: Float,
    firstTime: Long,
    lastTime: Long
): TemperatureReading? {
    if (readings.isEmpty()) return null
    val width = paddingRightBoundary - paddingLeft
    if (width <= 0) return null

    // Map touchX back to estimated timestamp
    val xClamped = touchX.coerceIn(paddingLeft, paddingRightBoundary)
    val fraction = (xClamped - paddingLeft) / width
    val targetTime = firstTime + (fraction * (lastTime - firstTime)).toLong()

    // Find the reading with the closest timestamp
    return readings.minByOrNull { kotlin.math.abs(it.timestamp - targetTime) }
}
