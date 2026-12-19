package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.device.PhoneController
import com.example.ui.components.HudCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletThinking
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun GamesHubSection(
    phoneController: PhoneController,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("TicTacToe", "Memory", "Reaction", "Math 60s", "Guess", "RPS", "Metronome")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Games & Brain Hub", "Real playable mini-games & BPM metronome") }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> FilterChip(selected = subTab == i, onClick = { subTab = i }, label = { Text(t) }) }
            }
        }
        item {
            when (subTab) {
                0 -> TicTacToeCard()
                1 -> MemoryMatchCard()
                2 -> ReactionTestCard()
                3 -> MathSprintCard()
                4 -> GuessNumberCard()
                5 -> RpsCard()
                else -> MetronomeCard(phoneController)
            }
        }
    }
}

@Composable
private fun TicTacToeCard() {
    var board by remember { mutableStateOf(List(9) { "" }) }
    fun winner(b: List<String>): String? {
        val lines = listOf(listOf(0,1,2),listOf(3,4,5),listOf(6,7,8),listOf(0,3,6),listOf(1,4,7),listOf(2,5,8),listOf(0,4,8),listOf(2,4,6))
        for (l in lines) if (b[l[0]].isNotEmpty() && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]]
        return if (b.all { it.isNotEmpty() }) "DRAW" else null
    }
    val status = winner(board)
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(when (status) { "X" -> "You Win!"; "O" -> "Jarvis Wins!"; "DRAW" -> "It's a Draw!"; else -> "Your turn (X)" }, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        Surface(
                            modifier = Modifier.weight(1f).aspectRatio(1f).clickable {
                                if (status == null && board[idx].isEmpty()) {
                                    val afterPlayer = board.toMutableList().apply { set(idx, "X") }
                                    if (winner(afterPlayer) == null) {
                                        val empty = afterPlayer.indices.filter { afterPlayer[it].isEmpty() }
                                        if (empty.isNotEmpty()) {
                                            val aiMove = empty.firstOrNull { m -> afterPlayer.toMutableList().apply { set(m, "O") }.let { winner(it) == "O" } }
                                                ?: empty.firstOrNull { m -> afterPlayer.toMutableList().apply { set(m, "X") }.let { winner(it) == "X" } }
                                                ?: if (4 in empty) 4 else empty.random()
                                            afterPlayer[aiMove] = "O"
                                        }
                                    }
                                    board = afterPlayer
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(board[idx], style = MaterialTheme.typography.displaySmall, color = if (board[idx] == "X") EmeraldReady else CoralAlert)
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = { board = List(9) { "" } }, modifier = Modifier.fillMaxWidth()) { Text("Restart") }
        }
    }
}

@Composable
private fun MemoryMatchCard() {
    val symbols = remember { listOf("A", "B", "C", "D", "E", "F") }
    var deck by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matched by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var flipped by remember { mutableStateOf<List<Int>>(emptyList()) }
    var moves by remember { mutableIntStateOf(0) }

    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            delay(500L)
            if (deck[flipped[0]] == deck[flipped[1]]) matched = matched + flipped
            flipped = emptyList()
        }
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (matched.size == deck.size) "Cleared in $moves moves!" else "Memory Match • Moves: $moves", style = MaterialTheme.typography.titleSmall)
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val i = r * 4 + c
                        val shown = i in matched || i in flipped
                        Surface(
                            modifier = Modifier.weight(1f).aspectRatio(1f).clickable {
                                if (!shown && flipped.size < 2) {
                                    flipped = flipped + i
                                    if (flipped.size == 2) moves++
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (i in matched) EmeraldReady.copy(alpha = 0.25f) else if (shown) ArcCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.4f))
                        ) { Box(contentAlignment = Alignment.Center) { Text(if (shown) deck[i] else "?", style = MaterialTheme.typography.titleLarge) } }
                    }
                }
            }
            OutlinedButton(onClick = { deck = (symbols + symbols).shuffled(); matched = emptySet(); flipped = emptyList(); moves = 0 }, modifier = Modifier.fillMaxWidth()) { Text("Shuffle") }
        }
    }
}

@Composable
private fun ReactionTestCard() {
    var phase by remember { mutableStateOf("IDLE") } // IDLE, WAIT, GO
    var goTime by remember { mutableLongStateOf(0L) }
    var message by remember { mutableStateOf("Tap Start, wait for GREEN, then tap!") }
    LaunchedEffect(phase) {
        if (phase == "WAIT") {
            delay(Random.nextLong(1400L, 4200L))
            if (phase == "WAIT") { goTime = System.currentTimeMillis(); phase = "GO" }
        }
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(170.dp).background(
                    when (phase) { "WAIT" -> CoralAlert; "GO" -> EmeraldReady; else -> MaterialTheme.colorScheme.surfaceContainerHigh },
                    RoundedCornerShape(18.dp)
                ).clickable {
                    when (phase) {
                        "IDLE" -> { phase = "WAIT"; message = "Wait for GREEN..." }
                        "WAIT" -> { phase = "IDLE"; message = "Too early! Try again." }
                        "GO" -> { val ms = System.currentTimeMillis() - goTime; phase = "IDLE"; message = "Reaction: $ms ms!" }
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                Text(when (phase) { "WAIT" -> "HOLD..."; "GO" -> "TAP NOW!"; else -> "TAP TO START" }, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
            Text(message, style = MaterialTheme.typography.titleMedium, color = ArcCyan)
        }
    }
}

@Composable
private fun MathSprintCard() {
    var a by remember { mutableIntStateOf(Random.nextInt(5, 25)) }
    var b by remember { mutableIntStateOf(Random.nextInt(3, 18)) }
    var score by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(0) }
    var played by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    LaunchedEffect(left) { if (left > 0) { delay(1000L); left-- } }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatusPill("Time: ${left}s", if (left > 10) ArcCyan else CoralAlert)
                StatusPill("Score: $score", EmeraldReady)
            }
            if (left == 0) {
                if (played) {
                    Text("Time up! Final score: $score", style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
                }
                Button(onClick = { score = 0; left = 60; played = true; input = ""; a = Random.nextInt(5, 25); b = Random.nextInt(3, 18) }, colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian), modifier = Modifier.fillMaxWidth()) { Text(if (played) "Play Again (60s)" else "Start 60s Math Sprint") }
            } else {
                Text("$a + $b = ?", style = MaterialTheme.typography.displaySmall, color = AmberListening)
                OutlinedTextField(
                    input,
                    { input = it.filter(Char::isDigit) },
                    label = { Text("Answer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { if (input.toIntOrNull() == a + b) score++; input = ""; a = Random.nextInt(5, 29); b = Random.nextInt(3, 25) }, modifier = Modifier.fillMaxWidth()) { Text("Submit") }
            }
        }
    }
}

@Composable
private fun GuessNumberCard() {
    var target by remember { mutableIntStateOf(Random.nextInt(1, 101)) }
    var guess by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("Guess a number between 1 and 100") }
    var tries by remember { mutableIntStateOf(0) }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(hint, style = MaterialTheme.typography.titleSmall, color = ArcCyan)
            OutlinedTextField(
                guess,
                { guess = it.filter(Char::isDigit) },
                label = { Text("Your guess") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val g = guess.toIntOrNull() ?: return@Button
                    tries++
                    hint = when { g < target -> "Higher than $g! (Tries: $tries)"; g > target -> "Lower than $g! (Tries: $tries)"; else -> "Correct ($target) in $tries tries!" }
                    guess = ""
                }, modifier = Modifier.weight(1f)) { Text("Check") }
                OutlinedButton(onClick = { target = Random.nextInt(1, 101); tries = 0; hint = "New number picked (1-100)!" }, modifier = Modifier.weight(1f)) { Text("New") }
            }
        }
    }
}

@Composable
private fun RpsCard() {
    var result by remember { mutableStateOf("Pick Rock, Paper or Scissors") }
    val choices = listOf("Rock", "Paper", "Scissors")
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(result, style = MaterialTheme.typography.titleMedium, color = EmeraldReady)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.forEach { p ->
                    Button(
                        onClick = {
                            val ai = choices.random()
                            val outcome = when {
                                p == ai -> "Draw"
                                (p == "Rock" && ai == "Scissors") || (p == "Paper" && ai == "Rock") || (p == "Scissors" && ai == "Paper") -> "You Win!"
                                else -> "Jarvis Wins!"
                            }
                            result = "You: $p vs Jarvis: $ai → $outcome"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VioletThinking),
                        modifier = Modifier.weight(1f)
                    ) { Text(p, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun MetronomeCard(phoneController: PhoneController) {
    var bpm by remember { mutableFloatStateOf(100f) }
    var running by remember { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(0) }
    LaunchedEffect(running, bpm) {
        while (running) {
            beat = (beat % 4) + 1
            phoneController.vibratePulse(if (beat == 1) 70L else 35L)
            delay((60_000f / bpm).toLong().coerceAtLeast(150L))
        }
    }
    HudCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Haptic Metronome", style = MaterialTheme.typography.titleSmall)
            Text("${bpm.toInt()} BPM", style = MaterialTheme.typography.displayMedium, color = ArcCyan)
            StatusPill(if (running) "Beat $beat / 4" else "Stopped", if (running) EmeraldReady else AmberListening)
            Slider(bpm, { bpm = it }, valueRange = 40f..220f)
            Button(onClick = { running = !running }, colors = ButtonDefaults.buttonColors(containerColor = if (running) CoralAlert else ArcCyan, contentColor = VoidObsidian), modifier = Modifier.fillMaxWidth()) {
                Text(if (running) "Stop" else "Start Metronome")
            }
        }
    }
}
