package com.example.shalatku

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shalatku.ui.theme.ShalatkuTheme
import com.example.shalatku.ui.theme.UiiBlue
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt
@Composable
fun QiblaScreen(
    direction: Double?,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onRetry: () -> Unit = {}
) {
    val heading = rememberDeviceHeading()
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Qibla Finder", style = MaterialTheme.typography.headlineMedium)
        Text(
            when {
                direction != null -> "${direction.roundToInt()}\u00B0 from true North"
                errorMessage != null -> "Direction unavailable"
                else -> "Loading direction..."
            },
            style = MaterialTheme.typography.bodyLarge
        )
        if (direction == null && errorMessage != null) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CompassFace(qiblaDirection = direction, deviceHeading = heading)
        }
        Text(
            "Hold the phone flat. The arrow points toward the Qibla once the compass " +
                "sensor has a reading.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun CompassFace(qiblaDirection: Double?, deviceHeading: Float, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val ringColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurface

    Box(modifier.size(260.dp), contentAlignment = Alignment.Center) {
        // Rotating the whole face by -heading keeps everything on it earth-fixed.
        Canvas(Modifier.fillMaxSize().rotate(-deviceHeading)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Point at [distance] from the center; 0 degrees is up, clockwise.
            fun pointAt(degrees: Double, distance: Float): Offset {
                val rad = Math.toRadians(degrees - 90.0)
                return Offset(
                    center.x + distance * cos(rad).toFloat(),
                    center.y + distance * sin(rad).toFloat()
                )
            }

            drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(width = 2.dp.toPx()))

            listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).forEach { (label, angle) ->
                val measured = textMeasurer.measure(
                    label,
                    TextStyle(color = labelColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                )
                val position = pointAt(angle, radius - 22.dp.toPx())
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        position.x - measured.size.width / 2f,
                        position.y - measured.size.height / 2f
                    )
                )
            }

            if (qiblaDirection != null) {
                val tip = pointAt(qiblaDirection, radius - 40.dp.toPx())
                val neck = pointAt(qiblaDirection, radius - 62.dp.toPx())
                val wing = pointAt(qiblaDirection + 90.0, 12.dp.toPx()) - center
                drawLine(color = UiiBlue, start = center, end = neck, strokeWidth = 6.dp.toPx())
                val head = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(neck.x + wing.x, neck.y + wing.y)
                    lineTo(neck.x - wing.x, neck.y - wing.y)
                    close()
                }
                drawPath(path = head, color = UiiBlue)
            }
            drawCircle(color = UiiBlue, radius = 8.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun rememberDeviceHeading(): Float {
    val context = LocalContext.current
    var heading by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                heading = (degrees + 360f) % 360f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager.unregisterListener(listener) }
    }
    return heading
}

@Preview(showBackground = true)
@Composable
fun QiblaScreenPreview() {
    ShalatkuTheme {
        QiblaScreen(direction = 295.4)
    }
}
