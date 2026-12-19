package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.PhoneController
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceStroke
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@Composable
fun MegaStudioSection(
    phoneController: PhoneController,
    onShare: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Prompter", "Text", "Color/WCAG", "Diff", "dp/Ratio", "JWT/Cron", "CPR/SOS")

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan
                    ),
                    modifier = Modifier.testTag("studio_tab_$idx")
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader("Creator & Dev Studio", "Teleprompter, Text, WCAG Color, Diff, JWT, Cron & CPR")
            }
            item {
                when (tab) {
                    0 -> TeleprompterCard()
                    1 -> TextUtilsCard(onShare)
                    2 -> ColorWcagCard(onShare)
                    3 -> DiffCheckerCard(onShare)
                    4 -> DpAspectCard(onShare)
                    5 -> JwtCronCard(onShare)
                    else -> CprHelplinesCard(phoneController)
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TeleprompterCard() {
    var script by remember {
        mutableStateOf("Namaste! Welcome to my channel.\n\nToday we are testing Jarvis with 1,000 real Android tools.\n\nTap Start to scroll this script smoothly while recording your video.\n\nDon't forget to adjust speed and font size below!")
    }
    var playing by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(2.5f) }
    var fontSize by remember { mutableFloatStateOf(20f) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(playing, speed) {
        while (playing) {
            val next = (scroll.value + speed.toInt().coerceAtLeast(1)).coerceAtMost(scroll.maxValue)
            scroll.scrollTo(next)
            if (next >= scroll.maxValue) playing = false
            delay(32L)
        }
    }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Teleprompter Auto-Scroll", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VoidObsidian,
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(200.dp)
            ) {
                Box(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp)) {
                    Text(
                        script,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.45f).sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text("Speed: ${String.format(Locale.US, "%.1fx", speed)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Slider(speed, { speed = it }, valueRange = 1f..8f)
            Text("Font Size: ${fontSize.toInt()} sp", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Slider(fontSize, { fontSize = it }, valueRange = 14f..32f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { playing = !playing },
                    colors = ButtonDefaults.buttonColors(containerColor = if (playing) CoralAlert else ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Text(if (playing) "Pause" else "Start Scroll") }
                OutlinedButton(
                    onClick = { playing = false; scope.launch { scroll.scrollTo(0) } },
                    modifier = Modifier.weight(1f)
                ) { Text("Reset Top") }
            }
            OutlinedTextField(
                value = script,
                onValueChange = { script = it },
                label = { Text("Edit Script") },
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TextUtilsCard(onShare: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("Jarvis makes Android super smart\nJarvis makes Android super smart\nAlpha Beta Gamma") }
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    val readMin = max(1, (words + 199) / 200)
    val lines = text.lines().size

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Case Converter & Text Tools", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            StatusPill("$words words • ${text.length} chars • $lines lines • ~${readMin}m read", ArcCyan)
            OutlinedTextField(text, { text = it }, label = { Text("Input / Output") }, maxLines = 6, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { text = text.uppercase(Locale.US) }) { Text("UPPER") }
                OutlinedButton(onClick = { text = text.lowercase(Locale.US) }) { Text("lower") }
                OutlinedButton(onClick = {
                    text = text.lowercase(Locale.US).split(" ").joinToString(" ") { w ->
                        w.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                    }
                }) { Text("Title") }
                OutlinedButton(onClick = {
                    val parts = text.trim().split(Regex("[\\s_-]+")).filter { it.isNotEmpty() }
                    text = parts.mapIndexed { i, p ->
                        val low = p.lowercase(Locale.US)
                        if (i == 0) low else low.replaceFirstChar { it.titlecase(Locale.US) }
                    }.joinToString("")
                }) { Text("camel") }
                OutlinedButton(onClick = {
                    text = text.trim().lowercase(Locale.US).replace(Regex("[\\s-]+"), "_")
                }) { Text("snake_case") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { text = text.lines().distinct().joinToString("\n") }) { Text("Dedupe") }
                OutlinedButton(onClick = { text = text.lines().sorted().joinToString("\n") }) { Text("Sort A-Z") }
                OutlinedButton(onClick = { text = text.lines().reversed().joinToString("\n") }) { Text("Reverse") }
                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(text)) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp)); Text("Copy")
                }
                OutlinedButton(onClick = { onShare(text) }) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp)); Text("Share")
                }
            }
        }
    }
}

@Composable
private fun ColorWcagCard(onShare: (String) -> Unit) {
    var fgHex by remember { mutableStateOf("#00E5FF") }
    var bgHex by remember { mutableStateOf("#060A14") }
    val fg = parseHexColor(fgHex)
    val bg = parseHexColor(bgHex)
    val ratio = if (fg != null && bg != null) contrastRatio(fg, bg) else 0.0
    val grade = when {
        ratio >= 7.0 -> "AAA Pass"
        ratio >= 4.5 -> "AA Pass"
        ratio >= 3.0 -> "AA Large Only"
        else -> "Fail"
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Color HEX/RGB/HSL & WCAG Contrast", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fgHex, { fgHex = it.take(7) }, label = { Text("FG #HEX") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(bgHex, { bgHex = it.take(7) }, label = { Text("BG #HEX") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            if (fg != null && bg != null) {
                Box(
                    Modifier.fillMaxWidth().height(72.dp).background(bg, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sample Contrast Text", color = fg, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                val r = (fg.red * 255).toInt(); val g = (fg.green * 255).toInt(); val b = (fg.blue * 255).toInt()
                val hsl = rgbToHsl(fg.red, fg.green, fg.blue)
                val info = "Ratio: ${String.format(Locale.US, "%.2f:1", ratio)} • $grade\nFG RGB($r, $g, $b) • HSL(${hsl.first}°, ${hsl.second}%, ${hsl.third}%)"
                StatusPill(info, if (ratio >= 4.5) EmeraldReady else CoralAlert)
                OutlinedButton(onClick = { onShare("FG: $fgHex / BG: $bgHex\n$info") }, modifier = Modifier.fillMaxWidth()) { Text("Share Palette") }
            } else {
                Text("Enter valid 6-digit hex like #00E5FF", color = CoralAlert, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DiffCheckerCard(onShare: (String) -> Unit) {
    var left by remember { mutableStateOf("line 1: hello\nline 2: jarvis 700\nline 3: ok") }
    var right by remember { mutableStateOf("line 1: hello\nline 2: jarvis 1000\nline 3: ok\nline 4: studio") }
    val diffText = remember(left, right) {
        val a = left.lines(); val b = right.lines()
        val maxL = max(a.size, b.size)
        buildString {
            for (i in 0 until maxL) {
                val la = a.getOrNull(i); val lb = b.getOrNull(i)
                when {
                    la == lb -> appendLine("  ${la.orEmpty()}")
                    la == null -> appendLine("+ $lb")
                    lb == null -> appendLine("- $la")
                    else -> { appendLine("- $la"); appendLine("+ $lb") }
                }
            }
        }.trimEnd()
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Line-by-Line Diff Comparator", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            OutlinedTextField(left, { left = it }, label = { Text("Original") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(right, { right = it }, label = { Text("Updated") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
            Surface(shape = RoundedCornerShape(10.dp), color = SurfaceCard, border = BorderStroke(1.dp, SurfaceStroke), modifier = Modifier.fillMaxWidth()) {
                Text(diffText, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(10.dp))
            }
            OutlinedButton(onClick = { onShare(diffText) }, modifier = Modifier.fillMaxWidth()) { Text("Share Diff") }
        }
    }
}

@Composable
private fun DpAspectCard(onShare: (String) -> Unit) {
    val density = LocalContext.current.resources.displayMetrics.density
    var dpIn by remember { mutableStateOf("48") }
    var wIn by remember { mutableStateOf("1080") }
    val dpVal = dpIn.toDoubleOrNull() ?: 0.0
    val wVal = wIn.toDoubleOrNull() ?: 0.0
    val report = "$dpVal dp = ${String.format(Locale.US, "%.1f", dpVal * density)} px (device ${density}x)\n" +
        "16:9 → ${wVal.toInt()} × ${(wVal * 9 / 16).toInt()} • 9:16 → ${wVal.toInt()} × ${(wVal * 16 / 9).toInt()} • 4:5 → ${wVal.toInt()} × ${(wVal * 5 / 4).toInt()}"
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Android dp ↔ px & Aspect Ratio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(dpIn, { dpIn = it }, label = { Text("dp value") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                OutlinedTextField(wIn, { wIn = it }, label = { Text("Width px") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            Text(report, style = MaterialTheme.typography.bodyMedium, color = EmeraldReady)
            OutlinedButton(onClick = { onShare(report) }, modifier = Modifier.fillMaxWidth()) { Text("Share Sizes") }
        }
    }
}

@Composable
private fun JwtCronCard(onShare: (String) -> Unit) {
    var jwt by remember { mutableStateOf("") }
    val jwtOut = remember(jwt) {
        val parts = jwt.trim().split(".")
        if (parts.size < 2) "Paste a JWT (header.payload.sig) — decoded 100% offline."
        else runCatching {
            fun dec(s: String): String {
                val raw = Base64.decode(s, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
                return JSONObject(String(raw, Charsets.UTF_8)).toString(2)
            }
            "HEADER:\n${dec(parts[0])}\n\nPAYLOAD:\n${dec(parts[1])}"
        }.getOrElse { "Invalid JWT encoding" }
    }
    var cron by remember { mutableStateOf("0 9 * * 1-5") }
    val cronDesc = remember(cron) { explainCron(cron) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("JWT Offline Decoder", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedTextField(jwt, { jwt = it }, label = { Text("JWT token (never uploaded)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Text(jwtOut, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                if (jwt.contains(".")) OutlinedButton(onClick = { onShare(jwtOut) }) { Text("Share Decoded") }
            }
        }
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cron Expression Explainer", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedTextField(cron, { cron = it }, label = { Text("5-field cron (m h dom mon dow)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(cronDesc, style = MaterialTheme.typography.bodyMedium, color = ArcCyan)
            }
        }
    }
}

@Composable
private fun CprHelplinesCard(phoneController: PhoneController) {
    val ctx = LocalContext.current
    var cprRunning by remember { mutableStateOf(false) }
    var beats by remember { mutableIntStateOf(0) }
    LaunchedEffect(cprRunning) {
        while (cprRunning) {
            beats++
            phoneController.vibratePulse(80L)
            delay(545L) // ~110 BPM (AHA 100-120 BPM)
        }
    }
    val helplines = listOf(
        "National Emergency" to "112",
        "Police" to "100",
        "Ambulance" to "108",
        "Fire" to "101",
        "Women Helpline" to "1091",
        "Cybercrime India" to "1930",
        "Childline" to "1098"
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralAlert)
                    Text("CPR Compression Pacer (110 BPM)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(if (cprRunning) "Push! Beat #$beats" else "Press hard & fast in center of chest", style = MaterialTheme.typography.bodyMedium, color = AmberListening)
                Button(
                    onClick = { if (cprRunning) cprRunning = false else { beats = 0; cprRunning = true } },
                    colors = ButtonDefaults.buttonColors(containerColor = if (cprRunning) CoralAlert else EmeraldReady, contentColor = VoidObsidian),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (cprRunning) "Stop CPR Pacer" else "Start 110 BPM Haptic Pacer") }
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceCard), border = BorderStroke(1.dp, SurfaceStroke)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("India Emergency Quick-Dial", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                helplines.forEach { (label, num) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text(num, style = MaterialTheme.typography.bodySmall, color = ArcCyan)
                        }
                        OutlinedButton(onClick = {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num"))) }
                        }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Dial $num", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp)); Text("Dial")
                        }
                    }
                }
            }
        }
    }
}

private fun parseHexColor(raw: String): Color? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

private fun relLuminance(c: Color): Double {
    fun chan(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * chan(c.red) + 0.7152 * chan(c.green) + 0.0722 * chan(c.blue)
}

private fun contrastRatio(a: Color, b: Color): Double {
    val l1 = relLuminance(a); val l2 = relLuminance(b)
    return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
}

private fun rgbToHsl(r: Float, g: Float, b: Float): Triple<Int, Int, Int> {
    val mx = max(r, max(g, b)); val mn = min(r, min(g, b))
    val l = (mx + mn) / 2f
    if (mx == mn) return Triple(0, 0, (l * 100).toInt())
    val d = mx - mn
    val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
    val h = when (mx) {
        r -> ((g - b) / d + if (g < b) 6f else 0f)
        g -> ((b - r) / d + 2f)
        else -> ((r - g) / d + 4f)
    } * 60f
    return Triple(h.toInt(), (s * 100).toInt(), (l * 100).toInt())
}

private fun explainCron(expr: String): String {
    val p = expr.trim().split(Regex("\\s+"))
    if (p.size != 5) return "Expected 5 fields: minute hour day month weekday"
    val (minF, hrF, domF, monF, dowF) = p
    val time = when {
        minF == "*" && hrF == "*" -> "Every minute"
        minF.startsWith("*/") && hrF == "*" -> "Every ${minF.drop(2)} minutes"
        hrF == "*" -> "At minute $minF of every hour"
        else -> "At ${hrF.padStart(2, '0')}:${minF.padStart(2, '0')}"
    }
    val day = when {
        domF == "*" && dowF == "*" -> "every day"
        dowF == "1-5" -> "Mon–Fri"
        dowF == "0,6" || dowF == "6,0" -> "weekends"
        dowF != "*" -> "on weekday(s) $dowF"
        else -> "on day $domF of month"
    }
    val mon = if (monF == "*") "" else " in month(s) $monF"
    return "$time, $day$mon"
}
