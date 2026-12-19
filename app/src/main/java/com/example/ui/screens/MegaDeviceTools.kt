package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.device.PhoneController
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.random.Random

@Composable
fun DeviceLabSection(
    phoneController: PhoneController,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sensors+", "Network", "Battery+", "Ruler", "Timers", "Counter", "Morse", "Random")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Device Lab", "Steps, barometer, clinometer, Wi-Fi dBm, ruler, timers & Morse") }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(t) }) }
            }
        }
        item {
            when (subTab) {
                0 -> ExtraSensorsCard()
                1 -> NetworkDiagCard()
                2 -> BatteryDiagCard()
                3 -> ScreenRulerCard()
                4 -> MultiTimerHiitCard(onSpeak, phoneController)
                5 -> TallyCounterCard(phoneController)
                6 -> MorseCodeCard(phoneController)
                else -> RandomToolsCard()
            }
        }
    }
}

@Composable
private fun ExtraSensorsCard() {
    val context = LocalContext.current
    var steps by remember { mutableFloatStateOf(-1f) }
    var pressure by remember { mutableFloatStateOf(-1f) }
    var slopeDeg by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_STEP_COUNTER -> steps = event.values[0]
                    Sensor.TYPE_PRESSURE -> pressure = event.values[0]
                    Sensor.TYPE_ACCELEROMETER -> {
                        val deg = Math.toDegrees(atan2(event.values[1].toDouble(), event.values[2].toDouble())).toFloat()
                        slopeDeg = abs(90f - abs(deg))
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        sm?.getDefaultSensor(Sensor.TYPE_PRESSURE)?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sm?.unregisterListener(listener) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Step Counter Sensor", style = MaterialTheme.typography.titleSmall)
                Text(if (steps >= 0f) "%.0f steps since boot".format(java.util.Locale.US, steps) else "Hardware step counter not reported", style = MaterialTheme.typography.titleMedium, color = ArcCyan)
            }
        }
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Barometer Pressure", style = MaterialTheme.typography.titleSmall)
                Text(if (pressure >= 0f) "%.1f hPa".format(java.util.Locale.US, pressure) else "Barometer sensor not present on device", style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
            }
        }
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Clinometer Slope Angle", style = MaterialTheme.typography.titleSmall)
                Text("%.1f° tilt".format(java.util.Locale.US, slopeDeg), style = MaterialTheme.typography.displaySmall, color = AmberListening)
            }
        }
    }
}

@Composable
private fun NetworkDiagCard() {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val caps = remember(refreshTick) { cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) } }
    val transport = when {
        caps == null -> "Offline"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
        else -> "Other"
    }
    @Suppress("DEPRECATION")
    val rssi = remember(refreshTick) { try { wm?.connectionInfo?.rssi ?: -999 } catch (_: Exception) { -999 } }
    val localIp = remember(refreshTick) {
        try {
            NetworkInterface.getNetworkInterfaces().toList()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }?.hostAddress ?: "Unavailable"
        } catch (_: Exception) { "Unavailable" }
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Network & Wi-Fi Diagnostics", style = MaterialTheme.typography.titleSmall)
            StatusPill("Connection: $transport", if (transport == "Offline") CoralAlert else EmeraldReady)
            if (transport == "Wi-Fi" && rssi > -200) {
                Text("Signal Strength (RSSI): $rssi dBm", style = MaterialTheme.typography.bodyMedium, color = ArcCyan)
            }
            Text("Local IPv4: $localIp", style = MaterialTheme.typography.bodyMedium)
            val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
            if (downKbps > 0) Text("Link Est. Downstream: ${downKbps / 1000} Mbps", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { refreshTick++ }, modifier = Modifier.fillMaxWidth()) {
                Text("Refresh Network")
            }
        }
    }
}

@Composable
private fun BatteryDiagCard() {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val intent = remember(refreshTick) { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
    val tempC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty()
    val currentUa = remember(refreshTick) { try { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0 } catch (_: Exception) { 0 } }
    val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
    val health = when (healthCode) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        else -> "Normal"
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Battery Telemetry+", style = MaterialTheme.typography.titleSmall)
            StatusPill("Health: $health", if (health == "Good" || health == "Normal") EmeraldReady else CoralAlert)
            Text("Voltage: %.2f V • Temp: %.1f °C".format(java.util.Locale.US, voltageMv / 1000f, tempC), style = MaterialTheme.typography.bodyMedium)
            Text("Current Now: ${currentUa / 1000} mA • Tech: ${tech.ifBlank { "Li-ion" }}", style = MaterialTheme.typography.bodyMedium, color = ArcCyan)
            OutlinedButton(onClick = { refreshTick++ }, modifier = Modifier.fillMaxWidth()) {
                Text("Refresh Battery")
            }
        }
    }
}

@Composable
private fun ScreenRulerCard() {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val pxPerMm = dm.ydpi / 25.4f
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DPI-Calibrated Phone Ruler (cm)", style = MaterialTheme.typography.titleSmall)
            Text("Place object along left edge (0 to 8 cm).", style = MaterialTheme.typography.bodySmall)
            Canvas(Modifier.fillMaxWidth().height(340.dp)) {
                var mm = 0
                while (mm * pxPerMm < size.height && mm <= 100) {
                    val y = mm * pxPerMm
                    val len = when { mm % 10 == 0 -> 90f; mm % 5 == 0 -> 55f; else -> 30f }
                    drawLine(
                        color = if (mm % 10 == 0) ArcCyan else Color.Gray,
                        start = Offset(0f, y),
                        end = Offset(len, y),
                        strokeWidth = if (mm % 10 == 0) 3.5f else 2f
                    )
                    mm++
                }
            }
        }
    }
}

@Composable
private fun MultiTimerHiitCard(onSpeak: (String) -> Unit, phoneController: PhoneController) {
    var workSec by remember { mutableIntStateOf(30) }
    var restSec by remember { mutableIntStateOf(15) }
    var rounds by remember { mutableIntStateOf(4) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("Ready") }
    var left by remember { mutableIntStateOf(0) }
    var curRound by remember { mutableIntStateOf(0) }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        for (r in 1..rounds) {
            if (!running) break
            curRound = r; phase = "WORK"; onSpeak("Round $r Work")
            for (s in workSec downTo 1) { if (!running) break; left = s; delay(1000L) }
            if (!running) break
            phase = "REST"; phoneController.vibratePulse(200L); onSpeak("Rest")
            for (s in restSec downTo 1) { if (!running) break; left = s; delay(1000L) }
        }
        if (running) { onSpeak("Workout finished!"); phoneController.vibratePulse(400L) }
        running = false; phase = "Done"
    }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("HIIT / Tabata Voice Interval Timer", style = MaterialTheme.typography.titleSmall)
            Text("Round $curRound/$rounds • $phase", style = MaterialTheme.typography.titleMedium, color = if (phase == "WORK") CoralAlert else EmeraldReady)
            Text("${left}s", style = MaterialTheme.typography.displayMedium, color = ArcCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = workSec == 20, onClick = { workSec = 20; restSec = 10; rounds = 8 }, label = { Text("Tabata 20/10") })
                FilterChip(selected = workSec == 30, onClick = { workSec = 30; restSec = 15; rounds = 4 }, label = { Text("30/15 ×4") })
                FilterChip(selected = workSec == 45, onClick = { workSec = 45; restSec = 15; rounds = 5 }, label = { Text("45/15 ×5") })
            }
            Button(
                onClick = { running = !running },
                colors = ButtonDefaults.buttonColors(containerColor = if (running) CoralAlert else ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (running) "Stop Interval" else "Start HIIT") }
        }
    }
}

@Composable
private fun TallyCounterCard(phoneController: PhoneController) {
    var count by remember { mutableIntStateOf(0) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tally / Tasbih / Rep Counter", style = MaterialTheme.typography.titleSmall)
            Text("$count", style = MaterialTheme.typography.displayLarge, color = ArcCyan)
            Button(
                onClick = { count++; phoneController.vibratePulse(35L) },
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth().height(64.dp)
            ) { Text("+1 TAP", style = MaterialTheme.typography.titleLarge) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { count = (count - 1).coerceAtLeast(0) }, modifier = Modifier.weight(1f)) { Text("-1") }
                OutlinedButton(onClick = { count = 0 }, modifier = Modifier.weight(1f)) { Text("Reset") }
            }
        }
    }
}

@Composable
private fun MorseCodeCard(phoneController: PhoneController) {
    val scope = rememberCoroutineScope()
    val map = remember {
        mapOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
            'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
            'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
            'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
            'Y' to "-.--", 'Z' to "--..", '1' to ".----", '2' to "..---", '3' to "...--",
            '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..",
            '9' to "----.", '0' to "-----", ' ' to "/"
        )
    }
    var text by remember { mutableStateOf("SOS") }
    var flashing by remember { mutableStateOf(false) }
    var flashJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val morse = text.uppercase(java.util.Locale.US).mapNotNull { map[it] }.joinToString(" ")

    DisposableEffect(Unit) {
        onDispose {
            flashJob?.cancel()
            phoneController.setTorch(false)
        }
    }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Morse Code Flash Converter", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(text, { text = it.take(24) }, label = { Text("Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            StatusPill(morse.ifBlank { "—" }, AmberListening)
            Button(
                onClick = {
                    if (flashing) {
                        flashJob?.cancel()
                        phoneController.setTorch(false)
                        flashing = false
                    } else if (morse.isNotBlank()) {
                        flashing = true
                        flashJob = scope.launch {
                            try {
                                for (c in morse) {
                                    when (c) {
                                        '.' -> { phoneController.setTorch(true); delay(180); phoneController.setTorch(false); delay(160) }
                                        '-' -> { phoneController.setTorch(true); delay(450); phoneController.setTorch(false); delay(160) }
                                        ' ' -> delay(260)
                                        '/' -> delay(500)
                                    }
                                }
                            } finally {
                                phoneController.setTorch(false)
                                flashing = false
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (flashing) CoralAlert else AmberListening,
                    contentColor = VoidObsidian
                ),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (flashing) "Stop Flashing" else "Flash Morse on Torch") }
        }
    }
}

@Composable
private fun RandomToolsCard() {
    var diceSides by remember { mutableIntStateOf(6) }
    var result by remember { mutableStateOf("Tap Roll or Flip") }
    var optionsInput by remember { mutableStateOf("Pizza, Biryani, Dosa, Burger") }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Dice, Coin & Decision Spinner", style = MaterialTheme.typography.titleSmall)
            Text(result, style = MaterialTheme.typography.headlineSmall, color = EmeraldReady)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4, 6, 8, 10, 12, 20).forEach { s -> FilterChip(selected = diceSides == s, onClick = { diceSides = s }, label = { Text("D$s") }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { result = "D$diceSides Rolled: ${Random.nextInt(1, diceSides + 1)}" }, colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian), modifier = Modifier.weight(1f)) { Text("Roll Dice") }
                OutlinedButton(onClick = { result = if (Random.nextBoolean()) "HEADS" else "TAILS" }, modifier = Modifier.weight(1f)) { Text("Flip Coin") }
            }
            OutlinedTextField(optionsInput, { optionsInput = it }, label = { Text("Comma-separated options") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val opts = optionsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    result = if (opts.isNotEmpty()) "Picked: ${opts.random()}" else "Add options"
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Pick Random Option") }
        }
    }
}
