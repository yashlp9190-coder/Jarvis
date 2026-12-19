package com.example.ui.screens

import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TextSecondary
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ln
import kotlin.math.sqrt

@Composable
internal fun MathScienceTab(onShare: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Base Converter
        var decIn by remember { mutableStateOf("255") }
        val decNum = decIn.trim().toLongOrNull()
        val baseOut = if (decNum != null) {
            "BIN: ${decNum.toString(2)} • OCT: ${decNum.toString(8)} • HEX: ${decNum.toString(16).uppercase(Locale.US)}"
        } else "Enter a valid integer"
        ProCalcCard("Base Converter (Dec → Bin/Oct/Hex)", baseOut, onShare) {
            NumField("Decimal Integer", decIn, { decIn = it }, Modifier.fillMaxWidth())
        }

        // 2. Roman Numerals
        var romIn by remember { mutableStateOf("2026") }
        val rNum = romIn.trim().toIntOrNull()
        val romanOut = if (rNum != null && rNum in 1..3999) toRoman(rNum) else "Enter 1–3999"
        ProCalcCard("Roman Numeral Converter", romanOut, onShare) {
            NumField("Number (1–3999)", romIn, { romIn = it }, Modifier.fillMaxWidth())
        }

        // 3. Quadratic Solver
        var qa by remember { mutableStateOf("1") }
        var qb by remember { mutableStateOf("-5") }
        var qc by remember { mutableStateOf("6") }
        val a = qa.toDoubleOrNull() ?: 0.0
        val b = qb.toDoubleOrNull() ?: 0.0
        val c = qc.toDoubleOrNull() ?: 0.0
        val quadOut = if (a == 0.0) {
            "a must be non-zero"
        } else {
            val d = b * b - 4 * a * c
            if (d >= 0) {
                val x1 = (-b + sqrt(d)) / (2 * a)
                val x2 = (-b - sqrt(d)) / (2 * a)
                "Real Roots: x₁ = ${String.format(Locale.US, "%.4f", x1)}, x₂ = ${String.format(Locale.US, "%.4f", x2)}"
            } else {
                val re = -b / (2 * a)
                val im = kotlin.math.abs(sqrt(-d) / (2 * a))
                "Complex: ${String.format(Locale.US, "%.3f", re)} ± ${String.format(Locale.US, "%.3f", im)}i"
            }
        }
        ProCalcCard("Quadratic Solver (ax² + bx + c = 0)", quadOut, onShare) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("a", qa, { qa = it }, Modifier.weight(1f))
                NumField("b", qb, { qb = it }, Modifier.weight(1f))
                NumField("c", qc, { qc = it }, Modifier.weight(1f))
            }
        }

        // 4. LCM / GCD / Prime Factors
        var n1 by remember { mutableStateOf("24") }
        var n2 by remember { mutableStateOf("36") }
        val x = (n1.toLongOrNull() ?: 0L).let { kotlin.math.abs(it) }
        val y = (n2.toLongOrNull() ?: 0L).let { kotlin.math.abs(it) }
        val g = gcd(x, y)
        val l = if (g == 0L) 0L else (x / g) * y
        val pf = if (x in 2..1_000_000) primeFactors(x).joinToString(" × ") else "—"
        ProCalcCard("LCM, GCD & Prime Factors", "GCD: $g • LCM: $l\nFactors($x): $pf", onShare) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("First Int", n1, { n1 = it }, Modifier.weight(1f))
                NumField("Second Int", n2, { n2 = it }, Modifier.weight(1f))
            }
        }

        // 5. Stats Calculator
        var numsRaw by remember { mutableStateOf("10, 20, 20, 30, 50") }
        val vals = numsRaw.split(",", " ", "\n").mapNotNull { it.trim().toDoubleOrNull() }.sorted()
        val statsOut = if (vals.isEmpty()) "Enter numbers separated by commas" else {
            val mean = vals.average()
            val mid = vals.size / 2
            val median = if (vals.size % 2 == 0) (vals[mid - 1] + vals[mid]) / 2.0 else vals[mid]
            val mode = vals.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: vals.first()
            val sd = sqrt(vals.sumOf { (it - mean) * (it - mean) } / vals.size)
            "Mean: ${String.format(Locale.US, "%.2f", mean)} • Median: ${String.format(Locale.US, "%.2f", median)} • Mode: $mode • SD: ${String.format(Locale.US, "%.2f", sd)}"
        }
        ProCalcCard("Statistics (Mean / Median / Mode / SD)", statsOut, onShare) {
            OutlinedTextField(
                value = numsRaw,
                onValueChange = { numsRaw = it },
                label = { Text("Comma-separated values") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 6. Ohm's Law
        var volts by remember { mutableStateOf("12") }
        var ohms by remember { mutableStateOf("4") }
        val v = volts.toDoubleOrNull() ?: 0.0
        val r = (ohms.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)
        val curr = v / r
        val watts = v * curr
        ProCalcCard(
            "Ohm's Law (V = I × R)",
            "Current: ${String.format(Locale.US, "%.3f", curr)} A  •  Power: ${String.format(Locale.US, "%.2f", watts)} W",
            onShare
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Voltage (V)", volts, { volts = it }, Modifier.weight(1f))
                NumField("Resistance (Ω)", ohms, { ohms = it }, Modifier.weight(1f))
            }
        }

        // 7. Planet Weight
        var wtKg by remember { mutableStateOf("70") }
        val w = wtKg.toDoubleOrNull() ?: 0.0
        ProCalcCard(
            "Weight Across Solar System",
            "Moon: ${String.format(Locale.US, "%.1f", w * 0.165)} kg • Mars: ${String.format(Locale.US, "%.1f", w * 0.38)} kg\n" +
                "Jupiter: ${String.format(Locale.US, "%.1f", w * 2.53)} kg • Venus: ${String.format(Locale.US, "%.1f", w * 0.90)} kg",
            onShare
        ) {
            NumField("Earth Weight (kg)", wtKg, { wtKg = it }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun DevCryptoTab(onShare: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. JSON Formatter & Validator
        var jsonIn by remember { mutableStateOf("{\"app\":\"Jarvis\",\"tools\":1000}") }
        var jsonOut by remember { mutableStateOf("") }
        ProCalcCard("JSON Formatter & Validator", jsonOut, onShare) {
            OutlinedTextField(
                value = jsonIn,
                onValueChange = { jsonIn = it },
                label = { Text("Paste JSON") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                val t = jsonIn.trim()
                jsonOut = runCatching {
                    if (t.startsWith("[")) JSONArray(t).toString(2) else JSONObject(t).toString(2)
                }.getOrElse { "Invalid JSON: ${it.message}" }
            }) { Text("Validate & Format") }
        }

        // 2. Base64 & URL Encoder/Decoder
        var encIn by remember { mutableStateOf("Hello Jarvis") }
        var encOut by remember { mutableStateOf("") }
        ProCalcCard("Base64 & URL Encoder / Decoder", encOut, onShare) {
            OutlinedTextField(
                value = encIn,
                onValueChange = { encIn = it },
                label = { Text("Input text") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    encOut = Base64.encodeToString(encIn.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                }, modifier = Modifier.weight(1f)) { Text("B64 Enc") }
                OutlinedButton(onClick = {
                    encOut = runCatching { String(Base64.decode(encIn, Base64.DEFAULT), Charsets.UTF_8) }
                        .getOrElse { "Bad Base64" }
                }, modifier = Modifier.weight(1f)) { Text("B64 Dec") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    encOut = URLEncoder.encode(encIn, "UTF-8")
                }, modifier = Modifier.weight(1f)) { Text("URL Enc") }
                OutlinedButton(onClick = {
                    encOut = runCatching { URLDecoder.decode(encIn, "UTF-8") }.getOrElse { "Bad URL" }
                }, modifier = Modifier.weight(1f)) { Text("URL Dec") }
            }
        }

        // 3. SHA-256 Hash
        var hashIn by remember { mutableStateOf("jarvis") }
        val sha = remember(hashIn) {
            MessageDigest.getInstance("SHA-256")
                .digest(hashIn.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
        ProCalcCard("SHA-256 Hash Generator", sha, onShare) {
            OutlinedTextField(
                value = hashIn,
                onValueChange = { hashIn = it },
                label = { Text("Text to hash") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. UUID v4 Bulk
        var uuids by remember { mutableStateOf(List(5) { UUID.randomUUID().toString() }.joinToString("\n")) }
        ProCalcCard("UUID v4 Bulk Generator (5)", uuids, onShare) {
            Button(onClick = {
                uuids = List(5) { UUID.randomUUID().toString() }.joinToString("\n")
            }) { Text("Generate 5 New UUIDs") }
        }

        // 5. Unix Timestamp Converter
        var unixIn by remember { mutableStateOf((System.currentTimeMillis() / 1000L).toString()) }
        val tsSec = unixIn.trim().toLongOrNull()
        val fmtOut = if (tsSec != null) {
            val ms = if (tsSec > 9_999_999_999L) tsSec else tsSec * 1000L
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(ms))
        } else "Invalid timestamp"
        ProCalcCard("Unix Timestamp → Date/Time", fmtOut, onShare) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Epoch sec/ms", unixIn, { unixIn = it }, Modifier.weight(1f))
                OutlinedButton(onClick = {
                    unixIn = (System.currentTimeMillis() / 1000L).toString()
                }) { Text("Now") }
            }
        }

        // 6. HTTP Status Lookup
        var httpIn by remember { mutableStateOf("404") }
        val codeDesc = HTTP_CODES[httpIn.trim().toIntOrNull()] ?: "Unknown / Enter 100–599"
        ProCalcCard("HTTP Status Code Lookup", codeDesc, onShare) {
            NumField("Status Code", httpIn, { httpIn = it }, Modifier.fillMaxWidth())
        }

        // 7. Password Entropy Meter
        var pwd by remember { mutableStateOf("Jarvis#2026!") }
        val pool = (if (pwd.any { it.isLowerCase() }) 26 else 0) +
            (if (pwd.any { it.isUpperCase() }) 26 else 0) +
            (if (pwd.any { it.isDigit() }) 10 else 0) +
            (if (pwd.any { !it.isLetterOrDigit() }) 32 else 0)
        val bits = if (pwd.isEmpty() || pool == 0) 0.0 else pwd.length * (ln(pool.toDouble()) / ln(2.0))
        val rating = when {
            bits < 36 -> "Weak"
            bits < 60 -> "Moderate"
            bits < 80 -> "Strong"
            else -> "Very Strong"
        }
        ProCalcCard("Password Entropy Meter", "${String.format(Locale.US, "%.1f", bits)} bits • $rating", onShare) {
            OutlinedTextField(
                value = pwd,
                onValueChange = { pwd = it },
                label = { Text("Test string (stays offline)") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Computed 100% locally — never sent anywhere.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }

        // 8. NATO Phonetic Alphabet
        var natoIn by remember { mutableStateOf("JARVIS") }
        val natoOut = natoIn.uppercase(Locale.US).mapNotNull { NATO[it] }.joinToString(" - ")
        ProCalcCard("NATO Phonetic Alphabet", natoOut, onShare) {
            OutlinedTextField(
                value = natoIn,
                onValueChange = { natoIn = it },
                label = { Text("Word or code") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)

private fun primeFactors(num: Long): List<Long> {
    var n = num
    val out = mutableListOf<Long>()
    var d = 2L
    while (d * d <= n) {
        while (n % d == 0L) {
            out += d
            n /= d
        }
        d++
    }
    if (n > 1) out += n
    return out
}

private fun toRoman(num: Int): String {
    val map = listOf(
        1000 to "M", 900 to "CM", 500 to "D", 400 to "CD",
        100 to "C", 90 to "XC", 50 to "L", 40 to "XL",
        10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I"
    )
    var n = num
    val sb = StringBuilder()
    for ((v, s) in map) {
        while (n >= v) { sb.append(s); n -= v }
    }
    return sb.toString()
}

private val HTTP_CODES = mapOf(
    100 to "100 Continue", 200 to "200 OK", 201 to "201 Created", 204 to "204 No Content",
    301 to "301 Moved Permanently", 302 to "302 Found", 304 to "304 Not Modified",
    400 to "400 Bad Request", 401 to "401 Unauthorized", 403 to "403 Forbidden",
    404 to "404 Not Found", 405 to "405 Method Not Allowed", 408 to "408 Request Timeout",
    409 to "409 Conflict", 422 to "422 Unprocessable Entity", 429 to "429 Too Many Requests",
    500 to "500 Internal Server Error", 502 to "502 Bad Gateway",
    503 to "503 Service Unavailable", 504 to "504 Gateway Timeout"
)

private val NATO = mapOf(
    'A' to "Alpha", 'B' to "Bravo", 'C' to "Charlie", 'D' to "Delta", 'E' to "Echo",
    'F' to "Foxtrot", 'G' to "Golf", 'H' to "Hotel", 'I' to "India", 'J' to "Juliett",
    'K' to "Kilo", 'L' to "Lima", 'M' to "Mike", 'N' to "November", 'O' to "Oscar",
    'P' to "Papa", 'Q' to "Quebec", 'R' to "Romeo", 'S' to "Sierra", 'T' to "Tango",
    'U' to "Uniform", 'V' to "Victor", 'W' to "Whiskey", 'X' to "X-ray", 'Y' to "Yankee",
    'Z' to "Zulu", '0' to "Zero", '1' to "One", '2' to "Two", '3' to "Three",
    '4' to "Four", '5' to "Five", '6' to "Six", '7' to "Seven", '8' to "Eight", '9' to "Nine"
)
