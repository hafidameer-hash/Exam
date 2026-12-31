package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AccessibilityFallbackState
import com.example.data.AppBridge
import com.example.data.AppearanceSettings
import com.example.data.PanelSettings
import com.example.ui.components.FallbackScanDialog
import com.example.ui.components.InAppQuickPanelDialog
import com.example.ui.screens.AiHubScreen
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PanelSettingsScreen
import com.example.ui.theme.ScanMelayangTheme
import com.example.ui.viewmodel.AiHubViewModel
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(AppBridge.TAB_HOME, "Beranda", Icons.Rounded.Home, Icons.Outlined.Home),
    AI(AppBridge.TAB_AI, "Daftar AI", Icons.Rounded.SmartToy, Icons.Outlined.SmartToy),
    GAMES(AppBridge.TAB_GAMES, "Game", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    SETTINGS(AppBridge.TAB_SETTINGS, "Panel", Icons.Rounded.Tune, Icons.Outlined.Tune),
    GUIDE(AppBridge.TAB_GUIDE, "Panduan", Icons.Rounded.Shield, Icons.Outlined.Shield),
}

private data class FallbackScanRequest(
    val imageUri: Uri? = null,
    val reason: String? = null,
)

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()
    private val aiHubViewModel: AiHubViewModel by viewModels()

    private val currentTabState = mutableStateOf(AppTab.HOME)
    private val fallbackScanRequest = mutableStateOf<FallbackScanRequest?>(null)
    private val showQuickPanelFallback = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleBridgeIntent(intent)

        setContent {
            val appearanceSettings by mainViewModel.appearanceSettings.collectAsStateWithLifecycle()
            ScanMelayangTheme(appearance = appearanceSettings) {
                ScanMelayangApp(
                    selectedTab = currentTabState.value,
                    onSelectTab = { currentTabState.value = it },
                    mainViewModel = mainViewModel,
                    aiHubViewModel = aiHubViewModel,
                    appearanceSettings = appearanceSettings,
                    fallbackScanRequest = fallbackScanRequest.value,
                    onRequestFallbackScan = { reason ->
                        fallbackScanRequest.value = FallbackScanRequest(reason = reason)
                    },
                    onDismissFallbackScan = { fallbackScanRequest.value = null },
                    showQuickPanel = showQuickPanelFallback.value,
                    onOpenQuickPanel = { showQuickPanelFallback.value = true },
                    onDismissQuickPanel = { showQuickPanelFallback.value = false },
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

        // Jalur fallback dari menu Bagikan sistem (tanpa perlu Aksesibilitas)
        if (intent.action == Intent.ACTION_SEND) {
            val mimeType = intent.type.orEmpty()
            if (mimeType.startsWith("image/")) {
                val sharedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (sharedUri != null) {
                    fallbackScanRequest.value = FallbackScanRequest(
                        imageUri = sharedUri,
                        reason = "Gambar diterima dari menu Bagikan — dipindai secara lokal tanpa Aksesibilitas.",
                    )
                    intent.action = null
                    return
                }
            } else if (mimeType.startsWith("text/")) {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (!sharedText.isNullOrBlank()) {
                    aiHubViewModel.updatePrompt(sharedText)
                    currentTabState.value = AppTab.AI
                    intent.action = null
                    return
                }
            }
        }

        when (intent.getStringExtra(AppBridge.EXTRA_OPEN_TAB)) {
            AppBridge.TAB_AI -> currentTabState.value = AppTab.AI
            AppBridge.TAB_GAMES -> currentTabState.value = AppTab.GAMES
            AppBridge.TAB_SETTINGS -> currentTabState.value = AppTab.SETTINGS
            AppBridge.TAB_GUIDE -> currentTabState.value = AppTab.GUIDE
            AppBridge.TAB_HOME -> currentTabState.value = AppTab.HOME
        }

        if (intent.getBooleanExtra(AppBridge.EXTRA_OPEN_FALLBACK_SCAN, false)) {
            val reason = intent.getStringExtra(AppBridge.EXTRA_FALLBACK_REASON)
            fallbackScanRequest.value = FallbackScanRequest(reason = reason)
            intent.removeExtra(AppBridge.EXTRA_OPEN_FALLBACK_SCAN)
            intent.removeExtra(AppBridge.EXTRA_FALLBACK_REASON)
        }

        if (intent.getBooleanExtra(AppBridge.EXTRA_OPEN_FALLBACK_PANEL, false)) {
            showQuickPanelFallback.value = true
            intent.removeExtra(AppBridge.EXTRA_OPEN_FALLBACK_PANEL)
        }

        val initialPrompt = intent.getStringExtra(AppBridge.EXTRA_INITIAL_PROMPT)
        if (!initialPrompt.isNullOrBlank()) {
            aiHubViewModel.updatePrompt(initialPrompt)
            currentTabState.value = AppTab.AI
            intent.removeExtra(AppBridge.EXTRA_INITIAL_PROMPT)
        }
    }
}

@Composable
private fun ScanMelayangApp(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    mainViewModel: MainViewModel,
    aiHubViewModel: AiHubViewModel,
    appearanceSettings: AppearanceSettings,
    fallbackScanRequest: FallbackScanRequest?,
    onRequestFallbackScan: (String?) -> Unit,
    onDismissFallbackScan: () -> Unit,
    showQuickPanel: Boolean,
    onOpenQuickPanel: () -> Unit,
    onDismissQuickPanel: () -> Unit,
) {
    val isServiceActive by mainViewModel.isServiceActive.collectAsStateWithLifecycle()
    val fallbackState by mainViewModel.fallbackState.collectAsStateWithLifecycle()
    val panelSettings by mainViewModel.panelSettings.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()
    val aiProviders by aiHubViewModel.providers.collectAsStateWithLifecycle()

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

    fallbackScanRequest?.let { req ->
        FallbackScanDialog(
            initialImageUri = req.imageUri,
            initialReason = req.reason,
            aiProviders = aiProviders,
            onSendToAiHub = { query ->
                aiHubViewModel.updatePrompt(query)
                onSelectTab(AppTab.AI)
                onDismissFallbackScan()
            },
            onShowToast = showToast,
            onDismiss = onDismissFallbackScan,
        )
    }

    if (showQuickPanel) {
        InAppQuickPanelDialog(
            fallbackState = fallbackState,
            onOpenFallbackScan = {
                onRequestFallbackScan("Mode Cadangan: pilih screenshot atau gambar untuk dipindai secara lokal.")
            },
            onOpenAiHub = { onSelectTab(AppTab.AI) },
            onOpenGames = { onSelectTab(AppTab.GAMES) },
            onOpenGuide = { onSelectTab(AppTab.GUIDE) },
            onSetPreferFallback = mainViewModel::setPreferFallbackMode,
            onShowToast = showToast,
            onDismiss = onDismissQuickPanel,
        )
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
                        fallbackState = fallbackState,
                        panelSettings = panelSettings,
                        appearanceSettings = appearanceSettings,
                        mainViewModel = mainViewModel,
                        aiHubViewModel = aiHubViewModel,
                        onSelectTab = onSelectTab,
                        onOpenFallbackScan = onRequestFallbackScan,
                        onOpenQuickPanel = onOpenQuickPanel,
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
                    fallbackState = fallbackState,
                    panelSettings = panelSettings,
                    appearanceSettings = appearanceSettings,
                    mainViewModel = mainViewModel,
                    aiHubViewModel = aiHubViewModel,
                    onSelectTab = onSelectTab,
                    onOpenFallbackScan = onRequestFallbackScan,
                    onOpenQuickPanel = onOpenQuickPanel,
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
    fallbackState: AccessibilityFallbackState,
    panelSettings: PanelSettings,
    appearanceSettings: AppearanceSettings,
    mainViewModel: MainViewModel,
    aiHubViewModel: AiHubViewModel,
    onSelectTab: (AppTab) -> Unit,
    onOpenFallbackScan: (String?) -> Unit,
    onOpenQuickPanel: () -> Unit,
    onShowToast: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    when (selectedTab) {
        AppTab.HOME -> HomeScreen(
            isServiceActive = isServiceActive,
            fallbackState = fallbackState,
            onOpenGuide = { onSelectTab(AppTab.GUIDE) },
            onOpenSettings = { onSelectTab(AppTab.SETTINGS) },
            onOpenAiHub = { searchKeyword ->
                aiHubViewModel.updateSearchQuery(searchKeyword.orEmpty())
                onSelectTab(AppTab.AI)
            },
            onOpenFallbackScan = { onOpenFallbackScan(null) },
            onOpenQuickPanel = onOpenQuickPanel,
            onSetPreferFallback = mainViewModel::setPreferFallbackMode,
            onDismissFailure = mainViewModel::clearLastActionFailure,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.AI -> AiHubScreen(
            viewModel = aiHubViewModel,
            isServiceActive = isServiceActive,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.GAMES -> GamesHubScreen(
            isServiceActive = isServiceActive,
            fallbackMode = fallbackState.mode,
            viewModel = mainViewModel,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.SETTINGS -> PanelSettingsScreen(
            settings = panelSettings,
            appearance = appearanceSettings,
            isServiceActive = isServiceActive,
            viewModel = mainViewModel,
            onOpenQuickPanel = onOpenQuickPanel,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )

        AppTab.GUIDE -> GuideScreen(
            isServiceActive = isServiceActive,
            fallbackState = fallbackState,
            onOpenFallbackScan = { onOpenFallbackScan(null) },
            onOpenQuickPanel = onOpenQuickPanel,
            onSetPreferFallback = mainViewModel::setPreferFallbackMode,
            onShowToast = onShowToast,
            contentPadding = contentPadding,
        )
    }
}
