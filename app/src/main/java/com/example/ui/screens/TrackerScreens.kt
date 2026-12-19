package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DataUiState
import com.example.data.ExpenseCategory
import com.example.data.ExpenseItem
import com.example.data.HabitItem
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun categoryAccent(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.FOOD -> AmberListening
    ExpenseCategory.TRAVEL -> ArcCyan
    ExpenseCategory.SHOPPING -> VioletThinking
    ExpenseCategory.BILLS -> CoralAlert
    ExpenseCategory.HEALTH -> EmeraldReady
    ExpenseCategory.OTHER -> ElectricSapphire
}

@Composable
fun ExpensesSection(
    suite: JarvisSuiteController,
    monthlyBudget: Float = 0f,
    onSetBudget: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by suite.expensesState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }

    val expenses = (state as? DataUiState.Success)?.data.orEmpty()
    val todayKey = remember { suite.todayKey() }
    val currentMonthKey = remember { suite.monthKey() }
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthFmt = remember { SimpleDateFormat("yyyy-MM", Locale.US) }
    val totalSpend = remember(expenses) { expenses.sumOf { it.amount } }
    val todaySpend = remember(expenses, todayKey) {
        expenses.filter { item ->
            item.createdAt?.toDate()?.let { dayFmt.format(it) == todayKey } ?: false
        }.sumOf { it.amount }
    }
    val monthSpend = remember(expenses, currentMonthKey) {
        expenses.filter { item ->
            item.createdAt?.toDate()?.let { monthFmt.format(it) == currentMonthKey } ?: false
        }.sumOf { it.amount }
    }
    val categoryTotals = remember(expenses) {
        ExpenseCategory.entries.mapNotNull { cat ->
            val sum = expenses.filter { ExpenseCategory.fromRaw(it.category) == cat }.sumOf { it.amount }
            if (sum > 0.0) cat to sum else null
        }.sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Kharcha Tracker",
                subtitle = "Voice-logged & cloud-synced expenses",
                trailing = {
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian),
                        modifier = Modifier.testTag("add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add expense", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log")
                    }
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HudCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text("₹%.0f".format(todaySpend), style = MaterialTheme.typography.headlineMedium, color = AmberListening)
                    }
                }
                HudCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Total Logged", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text("₹%.0f".format(totalSpend), style = MaterialTheme.typography.headlineMedium, color = ArcCyan)
                    }
                }
            }
        }

        // Monthly Budget & CSV Export
        item {
            val budgetVal = monthlyBudget.toDouble()
            val ratio = if (budgetVal > 0.0) (monthSpend / budgetVal).toFloat().coerceIn(0f, 1f) else 0f
            val budgetColor = when {
                budgetVal <= 0.0 -> ArcCyan
                monthSpend > budgetVal -> CoralAlert
                monthSpend >= budgetVal * 0.8 -> AmberListening
                else -> EmeraldReady
            }
            HudCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monthly Budget", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (budgetVal > 0.0) {
                                    "₹%.0f / ₹%.0f this month".format(monthSpend, budgetVal)
                                } else {
                                    "Spent ₹%.0f this month • No limit set".format(monthSpend)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = budgetColor
                            )
                        }
                        TextButton(onClick = { showBudgetDialog = true }) {
                            Text(if (budgetVal > 0.0) "Edit" else "Set")
                        }
                    }
                    if (budgetVal > 0.0) {
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(7.dp),
                            color = budgetColor,
                            trackColor = budgetColor.copy(alpha = 0.16f)
                        )
                        if (monthSpend > budgetVal) {
                            Text(
                                text = "Budget exceeded by ₹%.0f".format(monthSpend - budgetVal),
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralAlert
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { suite.exportExpensesCsv() },
                        modifier = Modifier.fillMaxWidth().testTag("export_expenses_csv_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Expenses CSV")
                    }
                }
            }
        }

        if (categoryTotals.isNotEmpty()) {
            item {
                HudCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Category Breakdown", style = MaterialTheme.typography.titleSmall)
                        val maxVal = categoryTotals.maxOf { it.second }.coerceAtLeast(1.0)
                        categoryTotals.forEach { (cat, sum) ->
                            val ratio = (sum / maxVal).toFloat().coerceIn(0f, 1f)
                            val accent = categoryAccent(cat)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text("₹%.0f".format(sum), style = MaterialTheme.typography.labelMedium, color = accent)
                                }
                                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                                    drawRoundRect(
                                        color = accent.copy(alpha = 0.16f),
                                        size = size,
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                    drawRoundRect(
                                        color = accent,
                                        size = Size(size.width * ratio, size.height),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (state) {
            DataUiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ArcCyan)
                }
            }
            is DataUiState.Error -> item {
                Text((state as DataUiState.Error).message, color = CoralAlert, style = MaterialTheme.typography.bodyMedium)
            }
            is DataUiState.Success -> {
                if (expenses.isEmpty()) {
                    item {
                        HudEmptyState(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "No expenses logged yet",
                            subtitle = "Say \"Chai 20 rupaye add karo\" in Jarvis or tap Log above."
                        )
                    }
                } else {
                    items(expenses, key = { it.id }) { item ->
                        ExpenseRow(item = item, onDelete = { suite.deleteExpense(item.id) })
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, amt, cat, note ->
                suite.addExpense(title, amt, cat, note)
                showAddDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        var budgetDraft by remember { mutableStateOf(if (monthlyBudget > 0f) monthlyBudget.toInt().toString() else "") }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Set Monthly Budget") },
            text = {
                OutlinedTextField(
                    value = budgetDraft,
                    onValueChange = { budgetDraft = it.filter(Char::isDigit).take(8) },
                    label = { Text("Limit in ₹ (0 to clear)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetBudget(budgetDraft.toFloatOrNull() ?: 0f)
                        showBudgetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ExpenseRow(item: ExpenseItem, onDelete: () -> Unit) {
    val cat = ExpenseCategory.fromRaw(item.category)
    val accent = categoryAccent(cat)
    val dateLabel = remember(item.createdAt) {
        item.createdAt?.toDate()?.let { SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it) } ?: "Saving..."
    }
    HudCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(label = cat.label, dotColor = accent)
                    Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!item.note.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
            Text("₹%.0f".format(item.amount), style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete expense", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (String, Double, ExpenseCategory, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(ExpenseCategory.FOOD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Item (e.g., Chai, Metro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSave(title.trim(), parsedAmt, selectedCat, note.trim().ifBlank { null }) },
                enabled = title.isNotBlank() && parsedAmt > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidObsidian)
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun HabitsSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val state by suite.habitsState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    val today = remember { suite.todayKey() }
    val habits = (state as? DataUiState.Success)?.data.orEmpty()
    val doneToday = habits.count { it.lastDoneDay == today }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Habit Streaks",
                subtitle = "$doneToday of ${habits.size} completed today",
                trailing = {
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian),
                        modifier = Modifier.testTag("add_habit_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add habit", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            )
        }

        when (state) {
            DataUiState.Loading -> item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldReady)
                }
            }
            is DataUiState.Error -> item {
                Text((state as DataUiState.Error).message, color = CoralAlert)
            }
            is DataUiState.Success -> {
                if (habits.isEmpty()) {
                    item {
                        HudEmptyState(
                            icon = Icons.Rounded.LocalFireDepartment,
                            title = "Build your daily streaks",
                            subtitle = "Say \"Add habit drink water\" or tap New above to start tracking."
                        )
                    }
                } else {
                    items(habits, key = { it.id }) { habit ->
                        HabitRow(
                            habit = habit,
                            doneToday = habit.lastDoneDay == today,
                            onCheckIn = { suite.checkInHabit(habit) },
                            onDelete = { suite.deleteHabit(habit.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, target ->
                suite.addHabit(title, target)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun HabitRow(
    habit: HabitItem,
    doneToday: Boolean,
    onCheckIn: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (doneToday) EmeraldReady.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (doneToday) EmeraldReady.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCheckIn) {
                Icon(
                    imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (doneToday) "Completed today" else "Check in habit",
                    tint = if (doneToday) EmeraldReady else ArcCyan,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (doneToday) "${habit.targetLabel} • Done today" else habit.targetLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (doneToday) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = AmberListening.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, AmberListening.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberListening, modifier = Modifier.size(15.dp))
                    Text("${habit.streak}", style = MaterialTheme.typography.labelMedium, color = AmberListening)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("Daily") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit (e.g., Workout, Reading)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("habit_title_input")
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Goal (e.g., 30 mins daily)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), target.trim().ifBlank { "Daily" }) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = VoidObsidian)
            ) {
                Text("Add")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun FocusTimerSection(
    suite: JarvisSuiteController,
    modifier: Modifier = Modifier
) {
    val totalSec by suite.pomodoroTotalSec.collectAsStateWithLifecycle()
    val leftSec by suite.pomodoroLeftSec.collectAsStateWithLifecycle()
    val running by suite.pomodoroRunning.collectAsStateWithLifecycle()
    val label by suite.pomodoroLabel.collectAsStateWithLifecycle()

    val targetProgress = if (totalSec > 0) leftSec.toFloat() / totalSec.toFloat() else 0f
    val animProgress by animateFloatAsState(targetProgress, tween(350), label = "pomo_ring")
    val mins = leftSec / 60
    val secs = leftSec % 60
    val accent = if (running) ArcCyan else EmeraldReady

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Focus Pomodoro",
                subtitle = "Distraction-free deep work sprints"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(25 to "Focus Sprint", 5 to "Short Break", 15 to "Long Break", 45 to "Deep Study").forEach { (m, l) ->
                    FilterChip(
                        selected = totalSec == m * 60,
                        onClick = { suite.setPomodoroPreset(m, l) },
                        label = { Text("${m}m $l") }
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth(0.75f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val strokeW = 14.dp.toPx()
                    val diameter = size.minDimension - strokeW
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = accent.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusPill(label = if (running) label else "Paused", dotColor = accent)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { if (running) suite.pausePomodoro() else suite.startOrResumePomodoro() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VoidObsidian),
                    modifier = Modifier.height(50.dp).testTag("pomodoro_toggle_button")
                ) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start Focus")
                }
                OutlinedButton(
                    onClick = { suite.resetPomodoro() },
                    modifier = Modifier.height(50.dp).testTag("pomodoro_reset_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }
    }
}
