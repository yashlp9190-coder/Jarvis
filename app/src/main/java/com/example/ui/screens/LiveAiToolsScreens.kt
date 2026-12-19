package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.JarvisSuiteController
import com.example.ui.components.HudCard
import com.example.ui.components.HudEmptyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricSapphire
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletThinking
import com.example.ui.theme.VoidObsidian

private fun cardinalFromDeg(deg: Float): String {
    val norm = ((deg % 360f) + 360f) % 360f
    return when {
        norm < 22.5f || norm >= 337.5f -> "N"
        norm < 67.5f -> "NE"
        norm < 112.5f -> "E"
        norm < 157.5f -> "SE"
        norm < 202.5f -> "S"
        norm < 247.5f -> "SW"
        norm < 292.5f -> "W"
        else -> "NW"
    }
}

@Composable
fun SensorsSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val telemetry by suite.sensorTelemetry.collectAsStateWithLifecycle()
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) suite.startGpsSpeed()
    }

    DisposableEffect(Unit) {
        suite.startSensors()
        if (suite.hasLocationPermission()) {
            suite.startGpsSpeed()
        }
        onDispose { suite.stopSensors() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Sensors HUD",
                subtitle = "Real device hardware telemetry"
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Compass Dial
                HudCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(18.dp))
                            Text("Compass", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        val hasCompass = telemetry.hasAccelerometer && telemetry.hasMagnetometer
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                val r = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(color = ArcCyan.copy(alpha = 0.25f), radius = r, style = Stroke(2.dp.toPx()))
                                for (i in 0 until 12) {
                                    rotate(degrees = i * 30f, pivot = center) {
                                        drawLine(
                                            color = if (i == 0) CoralAlert else ArcCyan.copy(alpha = 0.45f),
                                            start = Offset(center.x, center.y - r),
                                            end = Offset(center.x, center.y - r + if (i % 3 == 0) 10.dp.toPx() else 5.dp.toPx()),
                                            strokeWidth = if (i == 0) 3.dp.toPx() else 1.5.dp.toPx()
                                        )
                                    }
                                }
                                rotate(degrees = -telemetry.azimuthDeg, pivot = center) {
                                    drawLine(
                                        color = CoralAlert,
                                        start = center,
                                        end = Offset(center.x, center.y - r * 0.72f),
                                        strokeWidth = 4.dp.toPx()
                                    )
                                    drawLine(
                                        color = ArcCyan,
                                        start = center,
                                        end = Offset(center.x, center.y + r * 0.45f),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                }
                                drawCircle(color = VoidObsidian, radius = 5.dp.toPx(), center = center)
                                drawCircle(color = ArcCyan, radius = 5.dp.toPx(), center = center, style = Stroke(2.dp.toPx()))
                            }
                        }
                        if (hasCompass) {
                            Text(
                                text = "%.0f° ${cardinalFromDeg(telemetry.azimuthDeg)}".format(telemetry.azimuthDeg),
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcCyan
                            )
                        } else {
                            Text(
                                text = "Magnetometer unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Bubble Level
                HudCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                            Text("Spirit Level", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        val isFlat = kotlin.math.abs(telemetry.tiltXDeg) < 2.5f && kotlin.math.abs(telemetry.tiltYDeg) < 2.5f
                        val bubbleColor = if (isFlat) EmeraldReady else AmberListening
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                val r = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(color = EmeraldReady.copy(alpha = 0.25f), radius = r, style = Stroke(2.dp.toPx()))
                                drawCircle(color = EmeraldReady.copy(alpha = 0.35f), radius = r * 0.25f, style = Stroke(1.5.dp.toPx()))
                                drawLine(EmeraldReady.copy(alpha = 0.22f), Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.dp.toPx())
                                drawLine(EmeraldReady.copy(alpha = 0.22f), Offset(center.x, center.y - r), Offset(center.x, center.y + r), 1.dp.toPx())
                                val normX = (telemetry.tiltXDeg / 45f).coerceIn(-1f, 1f)
                                val normY = (telemetry.tiltYDeg / 45f).coerceIn(-1f, 1f)
                                drawCircle(
                                    color = bubbleColor,
                                    radius = 10.dp.toPx(),
                                    center = Offset(center.x - normX * r * 0.72f, center.y + normY * r * 0.72f)
                                )
                            }
                        }
                        if (telemetry.hasAccelerometer) {
                            Text(
                                text = "X %.1f° • Y %.1f°".format(telemetry.tiltXDeg, telemetry.tiltYDeg),
                                style = MaterialTheme.typography.labelMedium,
                                color = bubbleColor
                            )
                        } else {
                            Text(
                                text = "Accelerometer unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Ambient Light Sensor
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LightMode, contentDescription = null, tint = AmberListening, modifier = Modifier.size(20.dp))
                        Text("Ambient Light Meter", style = MaterialTheme.typography.titleSmall)
                    }
                    if (telemetry.hasLightSensor) {
                        Text("%.0f lux".format(telemetry.lightLux), style = MaterialTheme.typography.headlineMedium, color = AmberListening)
                        LinearProgressIndicator(
                            progress = { (telemetry.lightLux / 1000f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = AmberListening,
                            trackColor = AmberListening.copy(alpha = 0.16f)
                        )
                    } else {
                        Text("Light sensor not present on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Live GPS Speedometer
        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = ArcCyan, modifier = Modifier.size(20.dp))
                            Text("GPS Speedometer", style = MaterialTheme.typography.titleSmall)
                        }
                        StatusPill(
                            label = if (telemetry.gpsActive) "GPS Active" else "Standby",
                            dotColor = if (telemetry.gpsActive) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!telemetry.gpsActive) {
                        Button(
                            onClick = {
                                if (suite.hasLocationPermission()) {
                                    suite.startGpsSpeed()
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                            modifier = Modifier.testTag("enable_gps_speed_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Live GPS")
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("%.1f km/h".format(telemetry.speedKmh), style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
                                Text("Live Speed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = telemetry.altitudeMeters?.let { "%.0f m".format(it) } ?: "Acquiring...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EmeraldReady
                                )
                                Text("Altitude", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (telemetry.latitude != null && telemetry.longitude != null) {
                            Text(
                                text = "Coords: %.4f, %.4f".format(telemetry.latitude, telemetry.longitude),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val weather by suite.weather.collectAsStateWithLifecycle()
    val busy by suite.weatherBusy.collectAsStateWithLifecycle()
    val error by suite.weatherError.collectAsStateWithLifecycle()
    var cityInput by remember { mutableStateOf("") }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) suite.fetchWeatherFromGps(speakResult = true)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Weather",
                subtitle = "Real-time forecast powered by Open-Meteo"
            )
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        placeholder = { Text("Search city (e.g., Delhi, Mumbai, Jaipur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("weather_city_input")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { suite.fetchWeatherByCity(cityInput, speakResult = false) },
                            enabled = !busy && cityInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                            modifier = Modifier.weight(1f).testTag("weather_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Search")
                        }
                        OutlinedButton(
                            onClick = {
                                if (suite.hasLocationPermission()) {
                                    suite.fetchWeatherFromGps(speakResult = false)
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).testTag("weather_gps_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use GPS")
                        }
                    }
                }
            }
        }

        if (busy) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ArcCyan)
                }
            }
        }

        if (!error.isNullOrBlank()) {
            item {
                Text(error.orEmpty(), color = CoralAlert, style = MaterialTheme.typography.bodyMedium)
            }
        }

        val snap = weather
        if (snap != null) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.locationName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(snap.condition, style = MaterialTheme.typography.bodyMedium, color = ArcCyan)
                            }
                            Text("%.0f°C".format(snap.tempC), style = MaterialTheme.typography.displayMedium, color = AmberListening)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WeatherStatPill("Feels", "%.0f°".format(snap.feelsLikeC), Icons.Rounded.Cloud, ArcCyan, Modifier.weight(1f))
                            WeatherStatPill("Humidity", "${snap.humidityPercent}%", Icons.Rounded.WaterDrop, ElectricSapphire, Modifier.weight(1f))
                            WeatherStatPill("Wind", "%.0f km/h".format(snap.windKmh), Icons.Rounded.Air, EmeraldReady, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "H: %.0f°C  •  L: %.0f°C".format(snap.highC, snap.lowC),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { suite.fetchWeatherByCity(snap.locationName, speakResult = true) }
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Speak")
                            }
                        }
                    }
                }
            }
        } else if (!busy) {
            item {
                HudEmptyState(
                    icon = Icons.Rounded.Cloud,
                    title = "Check live weather",
                    subtitle = "Search any city, tap Use GPS, or ask Jarvis \"Delhi ka mausam batao\"."
                )
            }
        }
    }
}

@Composable
private fun WeatherStatPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun QuizSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val state by suite.quizState.collectAsStateWithLifecycle()
    var topicInput by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("medium") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Voice Quiz Coach",
                subtitle = "Interactive AI quizzes with spoken explanations"
            )
        }

        if (state.questions.isEmpty() && !state.loading) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            label = { Text("Quiz topic (e.g., Indian History, Physics)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("quiz_topic_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("easy", "medium", "hard").forEach { diff ->
                                FilterChip(
                                    selected = difficulty == diff,
                                    onClick = { difficulty = diff },
                                    label = { Text(diff.replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                        Button(
                            onClick = { suite.startQuiz(topicInput.ifBlank { "General Knowledge" }, difficulty, speakFirst = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = VioletThinking, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_quiz_button")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start 5-Question Quiz")
                        }
                    }
                }
            }
        }

        if (state.loading) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = VioletThinking, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text("Building quiz on ${state.topic}...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (!state.error.isNullOrBlank()) {
            item { Text(state.error.orEmpty(), color = CoralAlert) }
        }

        if (state.finished) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(22.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(44.dp))
                        Text("Quiz Complete!", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${state.score} / ${state.questions.size}",
                            style = MaterialTheme.typography.displayMedium,
                            color = ArcCyan
                        )
                        Button(
                            onClick = { suite.clearQuiz() },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                        ) {
                            Text("Try Another Topic")
                        }
                    }
                }
            }
        } else {
            val q = state.questions.getOrNull(state.currentIndex)
            if (q != null) {
                item {
                    HudCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill("Q${state.currentIndex + 1} / ${state.questions.size}", VioletThinking)
                                Text("Score: ${state.score}", style = MaterialTheme.typography.labelLarge, color = EmeraldReady)
                            }
                            Text(q.question, style = MaterialTheme.typography.titleMedium)

                            q.options.forEachIndexed { idx, opt ->
                                val answered = state.selectedOption != null
                                val isCorrect = idx == q.correctIndex
                                val isSelected = idx == state.selectedOption
                                val borderColor = when {
                                    answered && isCorrect -> EmeraldReady
                                    answered && isSelected && !isCorrect -> CoralAlert
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                }
                                val bgColor = when {
                                    answered && isCorrect -> EmeraldReady.copy(alpha = 0.16f)
                                    answered && isSelected && !isCorrect -> CoralAlert.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                Surface(
                                    onClick = { if (!answered) suite.selectQuizAnswer(idx) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${('A' + idx)}.",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ArcCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            if (state.selectedOption != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ArcCyan.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { suite.clearQuiz() }, modifier = Modifier.weight(1f)) {
                                        Text("Quit")
                                    }
                                    Button(
                                        onClick = { suite.nextQuizQuestion() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (state.currentIndex + 1 == state.questions.size) "See Score" else "Next")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocsSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val busy by suite.docBusy.collectAsStateWithLifecycle()
    val fileName by suite.docFileName.collectAsStateWithLifecycle()
    val summary by suite.docSummary.collectAsStateWithLifecycle()
    val error by suite.docError.collectAsStateWithLifecycle()
    var promptInput by remember { mutableStateOf("") }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            suite.summarizeDocumentUri(uri, promptInput)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "PDF & Doc Reader",
                subtitle = "Zero-permission file picker • AI summary & read-aloud"
            )
        }

        item {
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("What to extract? (optional)") },
                        placeholder = { Text("e.g., Summarize key dates and action items") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("doc_prompt_input")
                    )
                    Button(
                        onClick = { docPicker.launch(arrayOf("application/pdf", "text/plain", "image/*")) },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_document_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (busy) "Analyzing..." else "Pick PDF, Text or Image")
                    }
                }
            }
        }

        if (busy) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = ArcCyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Reading ${fileName ?: "document"}...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (!error.isNullOrBlank()) {
            item { Text(error.orEmpty(), color = CoralAlert) }
        }

        if (!summary.isNullOrBlank()) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(20.dp))
                            Text(fileName ?: "Summary", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(summary.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { suite.readDocSummaryAloud() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Read Aloud")
                            }
                            Button(
                                onClick = { suite.saveDocSummaryAsNote() },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Note")
                            }
                        }
                    }
                }
            }
        } else if (!busy) {
            item {
                HudEmptyState(
                    icon = Icons.Rounded.Description,
                    title = "Summarize any document",
                    subtitle = "Pick a PDF, text file, or photo (up to 8 MB) for an instant Jarvis summary."
                )
            }
        }
    }
}
