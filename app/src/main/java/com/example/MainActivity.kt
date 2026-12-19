package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.findActivity
import com.example.core.configureAppCheck
import com.example.device.JarvisWakeService
import com.example.ui.JarvisViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.ui.components.HudBackground
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ControlDeckScreen
import com.example.ui.screens.JarvisHomeScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuiteScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.JarvisTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class JarvisTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    VOICE("Jarvis", Icons.Rounded.Mic, Icons.Outlined.Mic, "nav_jarvis"),
    CONTROL("Control", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_control"),
    SUITE("Suite", Icons.Rounded.Widgets, Icons.Outlined.Widgets, "nav_suite"),
    MEMORY("Memory", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "nav_memory"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    private val widgetActionFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: configure App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        widgetActionFlow.value = intent?.getStringExtra(JarvisWakeService.EXTRA_WIDGET_ACTION)

        enableEdgeToEdge()
        setContent {
            JarvisTheme {
                JarvisAppRoot(
                    widgetActionFlow = widgetActionFlow,
                    onConsumeWidgetAction = { widgetActionFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(JarvisWakeService.EXTRA_WIDGET_ACTION)?.let { action ->
            widgetActionFlow.value = action
        }
    }
}

@Composable
private fun JarvisAppRoot(
    widgetActionFlow: MutableStateFlow<String?>,
    onConsumeWidgetAction: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            JarvisMainShell(
                uid = user.uid,
                widgetActionFlow = widgetActionFlow,
                onConsumeWidgetAction = onConsumeWidgetAction,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun JarvisMainShell(
    uid: String,
    widgetActionFlow: MutableStateFlow<String?>,
    onConsumeWidgetAction: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: JarvisViewModel = viewModel(
        key = uid,
        factory = JarvisViewModel.factory(context)
    )
    var currentTab by remember { mutableStateOf(JarvisTab.VOICE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pendingOpenSuite by viewModel.pendingOpenSuite.collectAsStateWithLifecycle()
    val pendingOpenChat by viewModel.pendingOpenChat.collectAsStateWithLifecycle()
    val widgetAction by widgetActionFlow.collectAsStateWithLifecycle()

    LaunchedEffect(pendingOpenChat) {
        if (pendingOpenChat) {
            currentTab = JarvisTab.VOICE
            viewModel.startListening()
            viewModel.consumePendingOpenChat()
        }
    }

    LaunchedEffect(widgetAction) {
        when (widgetAction) {
            "mic" -> {
                currentTab = JarvisTab.VOICE
                viewModel.startListening()
                onConsumeWidgetAction()
            }
            "expenses" -> {
                viewModel.selectSuiteTab(1)
                currentTab = JarvisTab.SUITE
                onConsumeWidgetAction()
            }
            "safety" -> {
                viewModel.selectSuiteTab(9)
                currentTab = JarvisTab.SUITE
                onConsumeWidgetAction()
            }
            "calcs" -> {
                viewModel.selectSuiteTab(11)
                currentTab = JarvisTab.SUITE
                onConsumeWidgetAction()
            }
            "scan" -> {
                viewModel.selectSuiteTab(8)
                currentTab = JarvisTab.SUITE
                onConsumeWidgetAction()
            }
        }
    }

    LaunchedEffect(pendingOpenSuite) {
        if (pendingOpenSuite) {
            currentTab = JarvisTab.SUITE
            viewModel.consumePendingOpenSuite()
        }
    }

    LaunchedEffect(statusBanner) {
        val message = statusBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    DisposableEffect(settings.keepScreenAwake) {
        val window = context.findActivity()?.window
        if (settings.keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    if (currentTab != JarvisTab.VOICE) {
        BackHandler { currentTab = JarvisTab.VOICE }
    }

    HudBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = DeepSlate,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            JarvisTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = ArcCyanContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = DeepSlate,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            JarvisTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ArcCyan,
                                        selectedTextColor = ArcCyan,
                                        indicatorColor = ArcCyanContainer
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            JarvisTab.VOICE -> JarvisHomeScreen(viewModel = viewModel)
                            JarvisTab.CONTROL -> ControlDeckScreen(viewModel = viewModel)
                            JarvisTab.SUITE -> SuiteScreen(
                                viewModel = viewModel,
                                onOpenChatMic = {
                                    currentTab = JarvisTab.VOICE
                                    viewModel.startListening()
                                }
                            )
                            JarvisTab.MEMORY -> MemoryScreen(
                                viewModel = viewModel,
                                onJumpToChatBriefing = { currentTab = JarvisTab.VOICE }
                            )
                            JarvisTab.SETTINGS -> SettingsScreen(
                                viewModel = viewModel,
                                onSignedOut = onSignedOut
                            )
                        }
                    }
                }
            }
        }
    }
}
