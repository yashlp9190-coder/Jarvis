package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.JarvisAiService
import com.example.data.JarvisSettings
import com.example.device.AirQualitySnapshot
import com.example.device.DictResult
import com.example.device.LiveFeedsService
import com.example.device.NewsHeadline
import com.example.device.SunUvSnapshot
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.launch

@Composable
fun LiveFeedsHubSection(
    liveFeeds: LiveFeedsService,
    aiService: JarvisAiService,
    getSettings: () -> JarvisSettings,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("News", "Currency", "AQI & Sun", "Dictionary", "Quote")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Live Info Feeds", subtitle = "News, Currency, AQI, UV/Sun, Dictionary & Quote")
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, label -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(label) }) }
            }
        }
        item {
            when (subTab) {
                0 -> NewsCard(liveFeeds, onSpeak) { url ->
                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                }
                1 -> CurrencyCard(liveFeeds)
                2 -> AqiSunCard(liveFeeds)
                3 -> DictionaryCard(liveFeeds, onSpeak)
                else -> DailyQuoteCard(aiService, getSettings, onSpeak)
            }
        }
    }
}

@Composable
private fun NewsCard(liveFeeds: LiveFeedsService, onSpeak: (String) -> Unit, onOpenUrl: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var topic by remember { mutableStateOf("India") }
    var busy by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<NewsHeadline>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HudCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(topic, { topic = it }, label = { Text("News topic (India, Tech, Cricket)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true; error = null
                                liveFeeds.fetchNews(topic).onSuccess { items = it }.onFailure { error = it.localizedMessage }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Newspaper, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Fetch News")
                    }
                    OutlinedButton(
                        onClick = {
                            val top = items.take(5).joinToString(". ") { it.title }
                            if (top.isNotBlank()) onSpeak("Top news headlines: $top")
                        },
                        enabled = items.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Read Aloud")
                    }
                }
                if (busy) CircularProgressIndicator(color = ArcCyan, modifier = Modifier.size(20.dp))
                error?.let { Text(it, color = CoralAlert, style = MaterialTheme.typography.bodySmall) }
            }
        }
        items.forEach { n ->
            HudCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.bodyMedium)
                        Text(n.source, style = MaterialTheme.typography.labelSmall, color = ArcCyan)
                    }
                    OutlinedButton(onClick = { onOpenUrl(n.link) }) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open article", Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyCard(liveFeeds: LiveFeedsService) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("100") }
    var from by remember { mutableStateOf("USD") }
    var to by remember { mutableStateOf("INR") }
    var result by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val currencies = listOf("INR", "USD", "EUR", "GBP", "AED", "JPY", "CAD", "AUD")

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CurrencyExchange, null, tint = EmeraldReady)
                Text("Live Currency Converter", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("From: $from", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                currencies.forEach { c -> FilterChip(selected = from == c, onClick = { from = c }, label = { Text(c) }) }
            }
            Text("To: $to", style = MaterialTheme.typography.labelSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                currencies.forEach { c -> FilterChip(selected = to == c, onClick = { to = c }, label = { Text(c) }) }
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val amt = amount.toDoubleOrNull() ?: 1.0
                        liveFeeds.fetchExchangeRate(from, to, amt)
                            .onSuccess { result = "%.2f $from = %.2f $to".format(amt, it) }
                            .onFailure { result = "Error: ${it.localizedMessage}" }
                        busy = false
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Converting..." else "Convert Live") }
            result?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = EmeraldReady) }
        }
    }
}

@Composable
private fun AqiSunCard(liveFeeds: LiveFeedsService) {
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf("Delhi") }
    var busy by remember { mutableStateOf(false) }
    var aq by remember { mutableStateOf<AirQualitySnapshot?>(null) }
    var sun by remember { mutableStateOf<SunUvSnapshot?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Air, null, tint = ArcCyan)
                Text("Air Quality (AQI), Sunrise & UV", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    scope.launch {
                        busy = true; error = null
                        liveFeeds.fetchAirQualityAndSun(city = city)
                            .onSuccess { (a, s) -> aq = a; sun = s }
                            .onFailure { error = it.localizedMessage }
                        busy = false
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Loading..." else "Check AQI & UV") }
            error?.let { Text(it, color = CoralAlert) }
            aq?.let {
                val col = if (it.usAqi <= 50) EmeraldReady else if (it.usAqi <= 100) AmberListening else CoralAlert
                StatusPill("US AQI: ${it.usAqi} (${it.label})", col)
                Text("PM2.5: %.1f µg/m³ • PM10: %.1f µg/m³ • Ozone: %.0f".format(it.pm25, it.pm10, it.ozone), style = MaterialTheme.typography.bodySmall)
            }
            sun?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbTwilight, null, tint = AmberListening, modifier = Modifier.size(18.dp))
                    Text("Sunrise: ${it.sunrise} • Sunset: ${it.sunset} • Max UV: %.1f".format(it.uvMax), style = MaterialTheme.typography.bodySmall, color = AmberListening)
                }
            }
        }
    }
}

@Composable
private fun DictionaryCard(liveFeeds: LiveFeedsService, onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var word by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var res by remember { mutableStateOf<DictResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MenuBook, null, tint = ArcCyan)
                Text("English Dictionary & Synonyms", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedTextField(word, { word = it }, label = { Text("Enter word") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    scope.launch {
                        busy = true; error = null
                        liveFeeds.lookupWord(word).onSuccess { res = it }.onFailure { error = "Word not found." }
                        busy = false
                    }
                },
                enabled = !busy && word.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Look Up") }
            error?.let { Text(it, color = CoralAlert) }
            res?.let { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${r.word} ${r.phonetic}", style = MaterialTheme.typography.titleMedium, color = ArcCyan)
                    OutlinedButton(onClick = { onSpeak("${r.word}. ${r.definitions.firstOrNull().orEmpty()}") }) {
                        Icon(Icons.Rounded.VolumeUp, null, Modifier.size(16.dp))
                    }
                }
                r.definitions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                if (r.synonyms.isNotEmpty()) {
                    Text("Synonyms: ${r.synonyms.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = EmeraldReady)
                }
            }
        }
    }
}

@Composable
private fun DailyQuoteCard(aiService: JarvisAiService, getSettings: () -> JarvisSettings, onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("Tap below to generate an inspiring Quote & Amazing Fact of the Day.") }
    var busy by remember { mutableStateOf(false) }

    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = AmberListening)
                Text("Quote & Fact of the Day", style = MaterialTheme.typography.titleSmall)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            try {
                                text = aiService.runQuickUtility(
                                    "Give 1 inspiring short quote (with author) and 1 surprising real science/world fact in 3 crisp lines.",
                                    getSettings()
                                )
                            } catch (e: Exception) {
                                text = "Success is the sum of small efforts repeated day in and day out. — Robert Collier"
                            }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                    modifier = Modifier.weight(1f)
                ) { Text(if (busy) "Fetching..." else "New Quote & Fact") }
                OutlinedButton(onClick = { onSpeak(text) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.VolumeUp, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Speak")
                }
            }
        }
    }
}
