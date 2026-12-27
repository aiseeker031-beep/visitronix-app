package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BidnexBottomNavBar
import com.example.ui.components.BidnexTab
import com.example.ui.components.BidnexTopBar
import com.example.ui.screens.AutoEngineScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MaxPlanDialog
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.QaReportsDialog
import com.example.ui.screens.VpnScreen
import com.example.ui.theme.BidnexTheme
import com.example.ui.theme.CardElevatedSurface
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.BidnexViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            BidnexTheme {
                BidnexApp()
            }
        }
    }
}

@Composable
fun BidnexApp(
    viewModel: BidnexViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val vpnServers by viewModel.vpnServers.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(BidnexTab.HOME) }
    var showAutoEngine by remember { mutableStateOf(false) }
    var showReportsDialog by remember { mutableStateOf(false) }
    var showMaxPlanDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (!showAutoEngine && currentTab != BidnexTab.HOME) {
        BackHandler { currentTab = BidnexTab.HOME }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showAutoEngine) {
                BidnexTopBar(
                    subtitle = stringResource(R.string.auto_engine_subtitle),
                    showBack = true,
                    onBackClick = { showAutoEngine = false },
                    onQuickActionClick = { viewModel.startAutoEngineAll() }
                )
            } else if (currentTab != BidnexTab.BROWSER) {
                BidnexTopBar(
                    subtitle = stringResource(currentTab.subtitleRes),
                    showMaxPlanBadge = currentTab == BidnexTab.AUTOMATION,
                    onMaxPlanClick = { showMaxPlanDialog = true },
                    onQuickActionClick = { showAutoEngine = true }
                )
            }
        },
        bottomBar = {
            if (!showAutoEngine) {
                BidnexBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        showAutoEngine = false
                        currentTab = tab
                    }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CardElevatedSurface,
                    contentColor = TextPrimary,
                    actionColor = NeonGreen
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                if (showAutoEngine) {
                    AutoEngineScreen(
                        uiState = uiState,
                        profiles = profiles,
                        onBack = { showAutoEngine = false },
                        onToggleEnabled = viewModel::toggleProfileAutoEnabled,
                        onToggleSelected = viewModel::toggleProfileBatchSelected,
                        onSetConcurrency = viewModel::setAutoEngineConcurrency,
                        onStartAll = viewModel::startAutoEngineAll,
                        onPause = viewModel::pauseAutoEngine,
                        onStop = viewModel::stopAllAutomation,
                        onCreateProfilesQuick = { viewModel.createMultipleProfiles(6) }
                    )
                } else {
                    Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
                        when (tab) {
                            BidnexTab.HOME -> HomeScreen(
                                uiState = uiState,
                                profiles = profiles,
                                reports = reports,
                                onRefreshTelemetry = viewModel::refreshTelemetry,
                                onStartAll = {
                                    showAutoEngine = true
                                    viewModel.startAutoEngineAll(autoSeedIfEmpty = true)
                                },
                                onPauseLoad = viewModel::pauseAutoEngine,
                                onStopAll = viewModel::stopAllAutomation,
                                onOpenVpn = { currentTab = BidnexTab.VPN },
                                onOpenAutoEngine = { showAutoEngine = true },
                                onOpenAutomation = { currentTab = BidnexTab.AUTOMATION },
                                onOpenProfiles = { currentTab = BidnexTab.PROFILES },
                                onOpenMaxPlanDialog = { showMaxPlanDialog = true },
                                onOpenReportsDialog = { showReportsDialog = true }
                            )

                            BidnexTab.PROFILES -> ProfilesScreen(
                                profiles = profiles,
                                globalTargetUrl = uiState.globalTargetUrl,
                                inlineProxyResult = uiState.inlineProxyTestResult,
                                isTestingInlineProxy = uiState.isTestingInlineProxy,
                                onCreateSingle = { name, proxy, protocol, country, device, targetUrl ->
                                    viewModel.createSingleProfile(name, proxy, protocol, country, device, targetUrl)
                                },
                                onUpdateProfile = { existing, name, proxy, protocol, country, device, targetUrl ->
                                    viewModel.updateProfileDetails(existing, name, proxy, protocol, country, device, targetUrl)
                                },
                                onCreateMultiple = viewModel::createMultipleProfiles,
                                onBulkPasteProxies = { raw, proto -> viewModel.importBulkProxies(raw, proto) },
                                onTestInlineProxy = viewModel::testInlineProxy,
                                onClearInlineProxyTest = viewModel::clearInlineProxyTest,
                                onExportJson = { viewModel.exportProfilesJson() },
                                onImportJson = viewModel::importProfilesJson,
                                onOpenReports = { showReportsDialog = true },
                                onOpenTargetInAll = { url ->
                                    viewModel.openTargetLinkInAllProfiles(url)
                                    currentTab = BidnexTab.BROWSER
                                },
                                onToggleAutoEnabled = viewModel::toggleProfileAutoEnabled,
                                onTestProfileProxy = viewModel::testProfileProxy,
                                onInspectFingerprint = { profile ->
                                    viewModel.selectPrivacyProfile(profile.id)
                                    currentTab = BidnexTab.PRIVACY
                                },
                                onLaunchInBrowser = { profile ->
                                    viewModel.openProfileInBrowser(profile)
                                    currentTab = BidnexTab.BROWSER
                                },
                                onDeleteProfile = viewModel::deleteProfile
                            )

                            BidnexTab.BROWSER -> BrowserScreen(
                                uiState = uiState,
                                profiles = profiles,
                                vpnServers = vpnServers,
                                cookieVault = viewModel.cookieVault,
                                onBindWebViewProxy = viewModel::bindWebViewProxyForProfile,
                                onSelectTab = viewModel::selectBrowserTab,
                                onCloseTab = viewModel::closeBrowserTab,
                                onOpenProfileTab = { viewModel.openProfileInBrowser(it) },
                                onCreateQuickProfile = { viewModel.createMultipleProfiles(1) },
                                onNavigateUrl = viewModel::navigateBrowserUrl,
                                onSendCommand = viewModel::sendBrowserCommand,
                                onPageFinished = viewModel::onBrowserPageFinished,
                                onTrackerBlocked = viewModel::incrementBlockedTrackers,
                                onPageQaCaptured = viewModel::onPageQaResult
                            )

                            BidnexTab.AUTOMATION -> AutomationScreen(
                                uiState = uiState,
                                onUpdateTargetUrl = viewModel::updateGlobalTargetUrl,
                                onSelectMode = viewModel::selectAutomationMode,
                                onSetConcurrent = viewModel::setConcurrentChecks,
                                onSetTimeout = viewModel::setPageTimeout,
                                onSetRetry = viewModel::setFailRetry,
                                onSetScheduleInterval = viewModel::setScheduleInterval,
                                onSetRounds = viewModel::setQaRounds,
                                onSetRoundInterval = viewModel::setQaRoundInterval,
                                onStartQaCycle = viewModel::startQaCycle,
                                onStopQaCycle = viewModel::stopQaCycle,
                                onOpenAutoEngine = { showAutoEngine = true }
                            )

                            BidnexTab.VPN -> VpnScreen(
                                uiState = uiState,
                                vpnServers = vpnServers,
                                onAddVpnServer = viewModel::addVpnServer,
                                onToggleConnectServer = viewModel::toggleConnectVpnServer,
                                onApplyServerToAllProfiles = viewModel::applyVpnServerToAllProfiles,
                                onDeleteServer = viewModel::deleteVpnServer,
                                onOpenOfficialUrl = { officialUrl ->
                                    viewModel.navigateBrowserUrl(officialUrl)
                                    currentTab = BidnexTab.BROWSER
                                },
                                onRefreshPublicProxies = viewModel::fetchPublicProxyList,
                                onTestPublicProxy = viewModel::testPublicProxyItem,
                                onApplyPublicProxy = viewModel::assignPublicProxyToProfile
                            )

                            BidnexTab.PRIVACY -> PrivacyScreen(
                                uiState = uiState,
                                profiles = profiles,
                                onSelectProfile = viewModel::selectPrivacyProfile,
                                onSetWebRtc = viewModel::setWebRtcProtection,
                                onSetTracker = viewModel::setTrackerProtection,
                                onSetCanvasNoise = viewModel::setCanvasNoiseMode,
                                onSetAdsCount = viewModel::setAdsCountMode,
                                onRunFingerprintTest = viewModel::runLiveFingerprintTest,
                                onRandomizeFingerprint = viewModel::randomizeProfileFingerprint,
                                onClearCookies = viewModel::clearProfileCookies
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReportsDialog) {
        QaReportsDialog(
            reports = reports,
            onClearReports = viewModel::clearAllReports,
            onDismiss = { showReportsDialog = false }
        )
    }

    if (showMaxPlanDialog) {
        MaxPlanDialog(onDismiss = { showMaxPlanDialog = false })
    }
}
