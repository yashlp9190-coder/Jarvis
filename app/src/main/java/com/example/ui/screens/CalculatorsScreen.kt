package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// Safe offline recursive-descent expression parser
private fun evalMath(expr: String): Double {
    val clean = expr.replace("×", "*").replace("÷", "/").replace(" ", "").lowercase()
    var pos = -1
    var ch = -1
    fun nextChar() { ch = if (++pos < clean.length) clean[pos].code else -1 }
    fun eat(charToEat: Int): Boolean {
        if (ch == charToEat) { nextChar(); return true }
        return false
    }
    fun parseExpr(): Double {
        var x = 0.0
        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var res: Double
            val startPos = pos
            if (eat('('.code)) {
                res = parseExpr()
                eat(')'.code)
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                res = clean.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val fn = clean.substring(startPos, pos)
                res = parseFactor()
                res = when (fn) {
                    "sqrt" -> sqrt(res)
                    "sin" -> sin(Math.toRadians(res))
                    "cos" -> cos(Math.toRadians(res))
                    "log" -> ln(res) / ln(10.0)
                    "ln" -> ln(res)
                    else -> throw IllegalArgumentException("Unknown $fn")
                }
            } else {
                throw IllegalArgumentException("Invalid syntax")
            }
            if (eat('^'.code)) res = res.pow(parseFactor())
            return res
        }

        fun parseTerm(): Double {
            var t = parseFactor()
            while (true) {
                t = when {
                    eat('*'.code) -> t * parseFactor()
                    eat('/'.code) -> t / parseFactor()
                    eat('%'.code) -> t % parseFactor()
                    else -> return t
                }
            }
        }

        x = parseTerm()
        while (true) {
            x = when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
            }
        }
    }
    nextChar()
    val res = parseExpr()
    if (pos < clean.length) throw IllegalArgumentException("Unexpected char")
    return res
}

@Composable
fun CalculatorsHubSection(
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Calc", "Units", "EMI", "GST", "Split", "Age", "BMI", "Clock", "Watch", "Pass")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Offline Smart Tools", subtitle = "10 zero-internet calculators & utilities")
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { i, label ->
                    FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(label) })
                }
            }
        }
        item {
            when (subTab) {
                0 -> SmartCalcCard()
                1 -> UnitConverterCard()
                2 -> EmiCard()
                3 -> GstDiscountCard()
                4 -> BillSplitterCard(onShare)
                5 -> AgeDateCard()
                6 -> BmiCalorieCard()
                7 -> WorldClockCard()
                8 -> StopwatchCard()
                else -> PasswordGenCard(context)
            }
        }
    }
}

@Composable
private fun SmartCalcCard() {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Scientific & Expression Calc", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = expr,
                onValueChange = { expr = it },
                label = { Text("e.g., (250*1.18)+sqrt(144)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("= $result", style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("+", "-", "*", "/", "(", ")", "^", "sqrt(").forEach { op ->
                    FilterChip(selected = false, onClick = { expr += op }, label = { Text(op) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        result = try {
                            val v = evalMath(expr)
                            if (v == v.toLong().toDouble()) v.toLong().toString() else "%.4f".format(Locale.US, v).trimEnd('0').trimEnd('.')
                        } catch (_: Exception) { "Error" }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Text("Calculate") }
                OutlinedButton(onClick = { expr = ""; result = "0" }, modifier = Modifier.weight(1f)) { Text("Clear") }
            }
        }
    }
}

@Composable
private fun UnitConverterCard() {
    var category by remember { mutableIntStateOf(0) }
    var inputVal by remember { mutableStateOf("1") }
    val num = inputVal.toDoubleOrNull() ?: 0.0
    val cats = listOf("Length", "Weight", "Temp", "Speed", "Area")
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cats.forEachIndexed { i, c -> FilterChip(selected = category == i, onClick = { category = i }, label = { Text(c) }) }
            }
            OutlinedTextField(
                value = inputVal,
                onValueChange = { inputVal = it },
                label = { Text("Input Value") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val lines = when (category) {
                0 -> listOf("$num km = %.3f mi".format(num * 0.621371), "$num m = %.2f ft".format(num * 3.28084), "$num in = %.2f cm".format(num * 2.54))
                1 -> listOf("$num kg = %.2f lbs".format(num * 2.20462), "$num g = %.2f oz".format(num * 0.035274))
                2 -> listOf("$num °C = %.1f °F".format(num * 9 / 5 + 32), "$num °C = %.1f K".format(num + 273.15), "$num °F = %.1f °C".format((num - 32) * 5 / 9))
                3 -> listOf("$num km/h = %.2f m/s".format(num / 3.6), "$num km/h = %.2f mph".format(num * 0.621371))
                else -> listOf("$num sq.m = %.2f sq.ft".format(num * 10.7639), "$num acre = %.2f sq.m".format(num * 4046.86))
            }
            lines.forEach { Text(it, style = MaterialTheme.typography.titleSmall, color = EmeraldReady) }
        }
    }
}

@Composable
private fun EmiCard() {
    var principal by remember { mutableStateOf("500000") }
    var rate by remember { mutableStateOf("9.5") }
    var months by remember { mutableStateOf("60") }
    val p = principal.toDoubleOrNull() ?: 0.0
    val r = (rate.toDoubleOrNull() ?: 0.0) / 12.0 / 100.0
    val n = (months.toIntOrNull() ?: 1).coerceAtLeast(1)
    val emi = if (r > 0) p * r * (1 + r).pow(n) / ((1 + r).pow(n) - 1) else p / n
    val total = emi * n
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Loan EMI Calculator", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(principal, { principal = it }, label = { Text("Principal (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(rate, { rate = it }, label = { Text("Rate %/yr") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(months, { months = it }, label = { Text("Months") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Text("Monthly EMI: ₹%.0f".format(emi), style = MaterialTheme.typography.headlineSmall, color = ArcCyan)
            Text("Total Interest: ₹%.0f • Payable: ₹%.0f".format(total - p, total), style = MaterialTheme.typography.bodySmall, color = AmberListening)
        }
    }
}

@Composable
private fun GstDiscountCard() {
    var amount by remember { mutableStateOf("1000") }
    var gstPct by remember { mutableFloatStateOf(18f) }
    var discPct by remember { mutableFloatStateOf(10f) }
    val base = amount.toDoubleOrNull() ?: 0.0
    val discounted = base * (1.0 - discPct / 100.0)
    val withGst = discounted * (1.0 + gstPct / 100.0)
    val removedGst = base - (base / (1.0 + gstPct / 100.0))
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("GST & Discount Calculator", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(5f, 12f, 18f, 28f).forEach { r -> FilterChip(selected = gstPct == r, onClick = { gstPct = r }, label = { Text("${r.toInt()}%") }) }
            }
            Text("Discount: ${discPct.toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(discPct, { discPct = it }, valueRange = 0f..80f)
            Text("After Disc + GST: ₹%.2f".format(withGst), style = MaterialTheme.typography.titleMedium, color = ArcCyan)
            Text("GST Portion (exclusive): ₹%.2f".format(removedGst), style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
        }
    }
}

@Composable
private fun BillSplitterCard(onShare: (String) -> Unit) {
    var bill by remember { mutableStateOf("1200") }
    var tip by remember { mutableFloatStateOf(10f) }
    var people by remember { mutableIntStateOf(4) }
    val b = bill.toDoubleOrNull() ?: 0.0
    val total = b * (1.0 + tip / 100.0)
    val perPerson = total / people.coerceAtLeast(1)
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bill & Tip Splitter", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(bill, { bill = it }, label = { Text("Total Bill (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Tip: ${tip.toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(tip, { tip = it }, valueRange = 0f..30f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("People: $people", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(onClick = { people = (people - 1).coerceAtLeast(1) }) { Text("-") }
                OutlinedButton(onClick = { people = (people + 1).coerceAtMost(50) }) { Text("+") }
            }
            Text("₹%.2f / person (Total ₹%.2f)".format(perPerson, total), style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
            OutlinedButton(onClick = { onShare("Bill Split: Total ₹%.2f (%d people) -> ₹%.2f each".format(total, people, perPerson)) }) {
                Icon(Icons.Rounded.Share, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Share Split")
            }
        }
    }
}

@Composable
private fun AgeDateCard() {
    var dobYear by remember { mutableStateOf("2000") }
    var dobMonth by remember { mutableStateOf("1") }
    var dobDay by remember { mutableStateOf("1") }
    var eventDaysAhead by remember { mutableStateOf("30") }
    val now = Calendar.getInstance()
    val y = dobYear.toIntOrNull() ?: 2000
    val m = (dobMonth.toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    val d = (dobDay.toIntOrNull() ?: 1).coerceIn(1, 31)
    val dob = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }
    val diffDays = ((now.timeInMillis - dob.timeInMillis) / 86_400_000L).coerceAtLeast(0L)
    val targetCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, eventDaysAhead.toIntOrNull() ?: 0) }
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Age & Date Countdown", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(dobDay, { dobDay = it.filter(Char::isDigit).take(2) }, label = { Text("DD") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(dobMonth, { dobMonth = it.filter(Char::isDigit).take(2) }, label = { Text("MM") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(dobYear, { dobYear = it.filter(Char::isDigit).take(4) }, label = { Text("YYYY") }, singleLine = true, modifier = Modifier.weight(1.4f))
            }
            Text("Age: ${diffDays / 365} yrs (${diffDays} days lived)", style = MaterialTheme.typography.titleSmall, color = ArcCyan)
            OutlinedTextField(eventDaysAhead, { eventDaysAhead = it.filter(Char::isDigit).take(4) }, label = { Text("Days from today") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Target date: ${fmt.format(targetCal.time)}", style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
        }
    }
}

@Composable
private fun BmiCalorieCard() {
    var kg by remember { mutableStateOf("68") }
    var cm by remember { mutableStateOf("172") }
    var age by remember { mutableStateOf("24") }
    val w = kg.toDoubleOrNull() ?: 0.0
    val hM = (cm.toDoubleOrNull() ?: 170.0) / 100.0
    val a = age.toIntOrNull() ?: 24
    val bmi = if (hM > 0) w / (hM * hM) else 0.0
    val label = when {
        bmi < 18.5 -> "Underweight"
        bmi < 25 -> "Normal"
        bmi < 30 -> "Overweight"
        else -> "Obese"
    }
    val bmr = 10 * w + 6.25 * (hM * 100) - 5 * a + 5
    val waterL = w * 0.035
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("BMI, Calories & Water Target", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(kg, { kg = it }, label = { Text("Weight kg") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(cm, { cm = it }, label = { Text("Height cm") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(age, { age = it }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
            Text("BMI: %.1f ($label)".format(bmi), style = MaterialTheme.typography.titleMedium, color = if (bmi in 18.5..24.9) EmeraldReady else AmberListening)
            Text("Est. Daily Calories: %.0f kcal • Water: %.1f L/day".format(bmr * 1.375, waterL), style = MaterialTheme.typography.bodySmall, color = ArcCyan)
        }
    }
}

@Composable
private fun WorldClockCard() {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000L); tick = System.currentTimeMillis() } }
    val zones = listOf(
        "India (IST)" to "Asia/Kolkata",
        "London (GMT/BST)" to "Europe/London",
        "New York (EST/EDT)" to "America/New_York",
        "Dubai (GST)" to "Asia/Dubai",
        "Singapore (SGT)" to "Asia/Singapore",
        "Tokyo (JST)" to "Asia/Tokyo",
        "Sydney (AEST)" to "Australia/Sydney"
    )
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("World Clock (Live)", style = MaterialTheme.typography.titleSmall)
            zones.forEach { (name, tz) ->
                val fmt = remember(tz) { SimpleDateFormat("hh:mm:ss a • dd MMM", Locale.US).apply { timeZone = TimeZone.getTimeZone(tz) } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                    Text(fmt.format(Date(tick)), style = MaterialTheme.typography.labelLarge, color = ArcCyan)
                }
            }
        }
    }
}

@Composable
private fun StopwatchCard() {
    var running by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(running) {
        if (running) {
            var last = System.currentTimeMillis()
            while (running) {
                delay(50L)
                val now = System.currentTimeMillis()
                elapsedMs += (now - last)
                last = now
            }
        }
    }
    fun fmt(ms: Long): String {
        val totalSec = ms / 1000
        return "%02d:%02d.%02d".format(totalSec / 60, totalSec % 60, (ms % 1000) / 10)
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Stopwatch & Laps", style = MaterialTheme.typography.titleSmall)
            Text(fmt(elapsedMs), style = MaterialTheme.typography.displayMedium, color = ArcCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { running = !running },
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) CoralAlert else EmeraldReady, contentColor = VoidObsidian)
                ) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                    Text(if (running) "Pause" else "Start")
                }
                OutlinedButton(onClick = { if (elapsedMs > 0) laps = listOf("Lap ${laps.size + 1}: ${fmt(elapsedMs)}") + laps.take(9) }) { Text("Lap") }
                OutlinedButton(onClick = { running = false; elapsedMs = 0L; laps = emptyList() }) { Text("Reset") }
            }
            laps.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun PasswordGenCard(context: Context) {
    val rng = remember { SecureRandom() }
    var length by remember { mutableFloatStateOf(16f) }
    var symbols by remember { mutableStateOf(true) }
    var passphrase by remember { mutableStateOf(false) }
    fun gen(): String {
        if (passphrase) {
            val words = listOf("orbit", "nova", "titan", "echo", "spark", "pulse", "comet", "ridge", "atlas", "prism", "drift", "cobalt", "velvet", "storm", "amber", "crest")
            return (1..4).joinToString("-") { words[rng.nextInt(words.size)] } + "-" + (10 + rng.nextInt(89))
        }
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789" + if (symbols) "!@#$%&*?_-" else ""
        return (1..length.toInt()).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }
    var output by remember { mutableStateOf(gen()) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Strong Password Generator", style = MaterialTheme.typography.titleSmall)
            StatusPill(output, EmeraldReady)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Passphrase mode", style = MaterialTheme.typography.bodyMedium)
                Switch(passphrase, { passphrase = it; output = gen() })
            }
            if (!passphrase) {
                Text("Length: ${length.toInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(length, { length = it }, valueRange = 8f..32f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Include symbols", style = MaterialTheme.typography.bodyMedium)
                    Switch(symbols, { symbols = it })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { output = gen() }, colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Generate")
                }
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Password", output))
                    Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Copy")
                }
            }
        }
    }
}
