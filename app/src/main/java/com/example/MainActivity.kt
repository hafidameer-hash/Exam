package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiBridge
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PanelSettingsScreen
import com.example.ui.theme.ScanMelayangTheme
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.AiQueryMode
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(AiBridge.TAB_HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    AI(AiBridge.TAB_AI, "AI Cepat", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    SETTINGS(AiBridge.TAB_SETTINGS, "Panel", Icons.Rounded.Tune, Icons.Outlined.Tune),
    GUIDE(AiBridge.TAB_GUIDE, "Panduan", Icons.Rounded.Shield, Icons.Outlined.Shield),
}

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private val aiViewModel: AiAssistantViewModel by viewModels()

    private val currentTabState = mutableStateOf(AppTab.HOME)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // WAJIB dijalankan paling awal sebelum UI, ViewModel, atau panggilan Firebase apa pun.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        handleBridgeIntent(intent)

        setContent {
            ScanMelayangTheme {
                ScanMelayangApp(
                    selectedTab = currentTabState.value,
                    onSelectTab = { currentTabState.value = it },
                    mainViewModel = mainViewModel,
                    aiViewModel = aiViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleBridgeIntent(intent)
    }

    private fun handleBridgeIntent(intent: Intent?) {
        if (intent == null) return
        val tabKey = intent.getStringExtra(AiBridge.EXTRA_OPEN_TAB)
        when (tabKey) {
            AiBridge.TAB_AI -> currentTabState.value = AppTab.AI
            AiBridge.TAB_SETTINGS -> currentTabState.value = AppTab.SETTINGS
            AiBridge.TAB_GUIDE -> currentTabState.value = AppTab.GUIDE
            AiBridge.TAB_HOME -> currentTabState.value = AppTab.HOME
        }

        val initialPrompt = intent.getStringExtra(AiBridge.EXTRA_INITIAL_PROMPT)
        val modeKey = intent.getStringExtra(AiBridge.EXTRA_AI_MODE)
        if (!initialPrompt.isNullOrBlank()) {
            val mode = if (modeKey == AiBridge.MODE_THINK) {
                AiQueryMode.HIGH_THINKING
            } else {
                AiQueryMode.SEARCH_GROUNDING
            }
            aiViewModel.submitExternalQuery(initialPrompt, mode)
            currentTabState.value = AppTab.AI
            intent.removeExtra(AiBridge.EXTRA_INITIAL_PROMPT)
        }
    }
}

@Composable
private fun ScanMelayangApp(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    mainViewModel: MainViewModel,
    aiViewModel: AiAssistantViewModel,
) {
    val isServiceActive by mainViewModel.isServiceActive.collectAsStateWithLifecycle()
    val panelSettings by mainViewModel.panelSettings.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.refreshAccessibilityStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = selectedTab != AppTab.HOME) {
        onSelectTab(AppTab.HOME)
    }

    val showToast: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("nav_${tab.route}"),
                        )
                    }
                }
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { innerPadding ->
                    TabContent(
                        selectedTab = selectedTab,
                        isServiceActive = isServiceActive,
                        panelSettings = panelSettings,
                        mainViewModel = mainViewModel,
                        aiViewModel = aiViewModel,
                        onSelectTab = onSelectTab,
                        onShowToast = showToast,
                        contentPadding = innerPadding,
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                TabContent(
                    selectedTab = selectedTab,
                    isServiceActive = isServiceActive,
                    panelSettings = panelSettings,
                    mainViewModel = mainViewModel,
                    aiViewModel = aiViewModel,
                    onSelectTab = onSelectTab,
                    onShowToast = showToast,
                    contentPadding = innerPadding,
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: AppTab,
    isServiceActive: Boolean,
    panelSettings: com.example.data.PanelSettings,
    mainViewModel: MainViewModel,
    aiViewModel: AiAssistantViewModel,
    onSelectTab: (AppTab) -> Unit,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    when (selectedTab) {
        AppTab.HOME -> HomeScreen(
            isServiceActive = isServiceActive,
            onOpenGuide = { onSelectTab(AppTab.GUIDE) },
            onOpenSettings = { onSelectTab(AppTab.SETTINGS) },
            onOpenAiMode = { mode ->
                aiViewModel.selectMode(mode)
                onSelectTab(AppTab.AI)
            },
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.AI -> AiAssistantScreen(
            viewModel = aiViewModel,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.SETTINGS -> PanelSettingsScreen(
            settings = panelSettings,
            isServiceActive = isServiceActive,
            viewModel = mainViewModel,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.GUIDE -> GuideScreen(
            isServiceActive = isServiceActive,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )
    }
}
