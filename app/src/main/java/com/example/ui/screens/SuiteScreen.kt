package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoteCategory
import com.example.ui.JarvisViewModel
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer

private data class SuiteTabSpec(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val SUITE_TABS = listOf(
    SuiteTabSpec("Routines", Icons.Rounded.Bolt, "suite_tab_routines"),
    SuiteTabSpec("Expenses", Icons.Rounded.AccountBalanceWallet, "suite_tab_expenses"),
    SuiteTabSpec("Habits", Icons.Rounded.LocalFireDepartment, "suite_tab_habits"),
    SuiteTabSpec("Focus", Icons.Rounded.Timer, "suite_tab_focus"),
    SuiteTabSpec("Sensors", Icons.Rounded.Explore, "suite_tab_sensors"),
    SuiteTabSpec("Weather", Icons.Rounded.Cloud, "suite_tab_weather"),
    SuiteTabSpec("Quiz", Icons.Rounded.Quiz, "suite_tab_quiz"),
    SuiteTabSpec("Docs", Icons.Rounded.Description, "suite_tab_docs"),
    SuiteTabSpec("Scan", Icons.Rounded.QrCodeScanner, "suite_tab_scan"),
    SuiteTabSpec("Safety", Icons.Rounded.Security, "suite_tab_safety"),
    SuiteTabSpec("System", Icons.Rounded.SettingsApplications, "suite_tab_system"),
    SuiteTabSpec("Calcs", Icons.Rounded.Calculate, "suite_tab_calcs"),
    SuiteTabSpec("Live", Icons.Rounded.Newspaper, "suite_tab_live"),
    SuiteTabSpec("Health", Icons.Rounded.Favorite, "suite_tab_health"),
    SuiteTabSpec("Work", Icons.Rounded.Work, "suite_tab_work"),
    SuiteTabSpec("Audio", Icons.Rounded.GraphicEq, "suite_tab_audio"),
    SuiteTabSpec("All 1000", Icons.Rounded.Apps, "suite_tab_all_tools"),
    SuiteTabSpec("DevLab", Icons.Rounded.Memory, "suite_tab_devlab"),
    SuiteTabSpec("ProCalc", Icons.Rounded.Calculate, "suite_tab_procalc"),
    SuiteTabSpec("Games", Icons.Rounded.SportsEsports, "suite_tab_games"),
    SuiteTabSpec("Logs", Icons.Rounded.Checklist, "suite_tab_logs"),
    SuiteTabSpec("Studio", Icons.Rounded.AutoFixHigh, "suite_tab_studio")
)

@Composable
fun SuiteScreen(
    viewModel: JarvisViewModel,
    onOpenChatMic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedTab by viewModel.selectedSuiteTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SUITE_TABS.forEachIndexed { idx, spec ->
                val active = selectedTab == idx
                FilterChip(
                    selected = active,
                    onClick = { viewModel.selectSuiteTab(idx) },
                    label = { Text(spec.label, maxLines = 1) },
                    leadingIcon = {
                        Icon(spec.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcCyanContainer,
                        selectedLabelColor = ArcCyan,
                        selectedLeadingIconColor = ArcCyan
                    ),
                    modifier = Modifier.testTag(spec.testTag)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> RoutinesScreen(viewModel = viewModel)
                1 -> ExpensesSection(
                    suite = viewModel.suite,
                    monthlyBudget = settings.monthlyBudget,
                    onSetBudget = { viewModel.setMonthlyBudget(it) }
                )
                2 -> HabitsSection(suite = viewModel.suite)
                3 -> FocusTimerSection(suite = viewModel.suite)
                4 -> SensorsSection(suite = viewModel.suite)
                5 -> WeatherSection(suite = viewModel.suite)
                6 -> QuizSection(suite = viewModel.suite)
                7 -> DocsSection(suite = viewModel.suite)
                8 -> ScannerSection(suite = viewModel.suite)
                9 -> SafetyHubSection(
                    store = viewModel.toolboxStore,
                    phoneController = viewModel.jarvisPhone,
                    audioSynth = viewModel.audioSynth,
                    getLocationText = { viewModel.locationShareText() }
                )
                10 -> SystemHubSection(
                    store = viewModel.toolboxStore,
                    onOpenChatMic = onOpenChatMic,
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } },
                    onSaveBackupNote = { title, content -> viewModel.addNote(title, content, NoteCategory.PERSONAL) }
                )
                11 -> CalculatorsHubSection(
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } }
                )
                12 -> LiveFeedsHubSection(
                    liveFeeds = viewModel.liveFeeds,
                    aiService = viewModel.jarvisAi,
                    getSettings = { viewModel.settings.value },
                    onSpeak = { msg ->
                        val s = viewModel.settings.value
                        viewModel.voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
                    }
                )
                13 -> WellnessHubSection(
                    store = viewModel.toolboxStore,
                    aiService = viewModel.jarvisAi,
                    getSettings = { viewModel.settings.value },
                    onVibrate = { viewModel.pingVibrate() }
                )
                14 -> WorkLifeHubSection(
                    store = viewModel.toolboxStore,
                    aiService = viewModel.jarvisAi,
                    getSettings = { viewModel.settings.value },
                    onSaveNote = { title, content -> viewModel.addNote(title, content, NoteCategory.WORK) },
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } }
                )
                15 -> AudioFunHubSection(
                    store = viewModel.toolboxStore,
                    audioSynth = viewModel.audioSynth,
                    aiService = viewModel.jarvisAi,
                    getSettings = { viewModel.settings.value },
                    onSpeak = { msg ->
                        val s = viewModel.settings.value
                        viewModel.voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
                    },
                    onStopSpeak = { viewModel.voiceEngine.stopSpeaking() },
                    onVibrate = { viewModel.pingVibrate() },
                    onSaveNote = { title, content -> viewModel.addNote(title, content, NoteCategory.IDEA) }
                )
                16 -> MegaCatalogHubSection(
                    aiService = viewModel.jarvisAi,
                    getSettings = { viewModel.settings.value },
                    onOpenSuiteTab = { idx -> viewModel.selectSuiteTab(idx) },
                    onSpeak = { msg ->
                        val s = viewModel.settings.value
                        viewModel.voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
                    },
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } },
                    onSaveNote = { title, content -> viewModel.addNote(title, content, NoteCategory.IDEA) }
                )
                17 -> DeviceLabSection(
                    phoneController = viewModel.jarvisPhone,
                    onSpeak = { msg ->
                        val s = viewModel.settings.value
                        viewModel.voiceEngine.speak(msg, s.languageTag, s.speechRate, s.speechPitch)
                    }
                )
                18 -> ProCalculatorsSection(
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } }
                )
                19 -> GamesHubSection(
                    phoneController = viewModel.jarvisPhone
                )
                20 -> UniversalTrackersSection(
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } },
                    onSaveNote = { title, content -> viewModel.addNote(title, content, NoteCategory.PERSONAL) },
                    getLocationText = { viewModel.locationShareText() }
                )
                else -> MegaStudioSection(
                    phoneController = viewModel.jarvisPhone,
                    onShare = { text -> viewModel.openSystemAction("Share") { it.shareText(text) } }
                )
            }
        }
    }
}
