package com.kala.lunar

import android.app.Activity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.auth.api.identity.Identity
import com.kala.lunar.ui.KalaUiEvent
import com.kala.lunar.ui.KalaViewModel
import com.kala.lunar.ui.calendar.CosmicCalendarScreen
import com.kala.lunar.ui.components.AiChatDrawerSheet
import com.kala.lunar.ui.components.CalmBreathingOrbModal
import com.kala.lunar.ui.components.CosmicBackdrop
import com.kala.lunar.ui.components.DayInspectorSheet
import com.kala.lunar.ui.components.ReliefRemedyTrackerSheet
import com.kala.lunar.ui.components.RichLoggerSheet
import com.kala.lunar.ui.components.SoakRateTimerSheet
import com.kala.lunar.ui.home.HomeScreen
import com.kala.lunar.ui.insights.InsightsScreen
import com.kala.lunar.ui.lunar.LunarHeritageScreen
import com.kala.lunar.ui.settings.AiSetupWizardSheet
import com.kala.lunar.ui.settings.AppUpdateDialog
import com.kala.lunar.ui.settings.CheckInMessagesSheet
import com.kala.lunar.ui.settings.DoctorBriefDialog
import com.kala.lunar.ui.settings.E2eeSyncSheet
import com.kala.lunar.ui.settings.LockGateScreen
import com.kala.lunar.ui.settings.PiiPayloadPreviewDialog
import com.kala.lunar.ui.settings.ProfileEditorSheet
import com.kala.lunar.ui.settings.SettingsScreen
import com.kala.lunar.ui.settings.WelcomeGuideAndContextSheet
import com.kala.lunar.ui.share.ShareSummaryStudioSheet
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaTheme
import dagger.hilt.android.AndroidEntryPoint

enum class KalaTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    CALENDAR("calendar", "Calendar", Icons.Rounded.CalendarMonth),
    INSIGHTS("insights", "Insights", Icons.Rounded.AutoGraph),
    LUNAR("lunar", "Lunar", Icons.Rounded.DarkMode),
    SETTINGS("settings", "Vault", Icons.Rounded.Tune)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Eliminate window-background overdraw behind Compose CosmicBackdrop
        window.setBackgroundDrawable(null)

        val debugSeed = if (BuildConfig.DEBUG) intent?.getBooleanExtra("seed_demo", false) == true else false
        val debugTab = if (BuildConfig.DEBUG) intent?.getStringExtra("start_tab") else null
        val debugOpenShare = if (BuildConfig.DEBUG) intent?.getBooleanExtra("open_share", false) == true else false

        setContent {
            val viewModel: KalaViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = uiState.dashboard?.settings?.themeMode
                ?: com.kala.lunar.data.preferences.AppThemeMode.COSMIC_VELVET
            KalaTheme(themeMode = themeMode) {
                KalaAppRoot(
                    debugSeed = debugSeed,
                    debugStartTab = debugTab,
                    debugOpenShare = debugOpenShare,
                    viewModel = viewModel,
                    onFlagSecureChanged = { secure ->
                        if (secure) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    },
                    onPromptBiometric = { onSuccess ->
                        showBiometricPrompt(onSuccess)
                    }
                )
            }
        }
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Kalā")
            .setSubtitle("Verify to open your private lunar journal")
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun KalaAppRoot(
    debugSeed: Boolean,
    debugStartTab: String?,
    debugOpenShare: Boolean,
    onFlagSecureChanged: (Boolean) -> Unit,
    onPromptBiometric: (() -> Unit) -> Unit,
    viewModel: KalaViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val initialTab = remember(debugStartTab) {
        KalaTab.entries.firstOrNull { it.route.equals(debugStartTab, ignoreCase = true) } ?: KalaTab.HOME
    }
    var currentTab by rememberSaveable { mutableStateOf(initialTab) }
    var pendingDriveAction by remember { mutableStateOf("BACKUP") }

    val safExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) viewModel.exportToSaf(uri)
    }

    val safImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importFromSaf(uri)
    }

    val externalHistoryImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importExternalHistory(uri, uri.lastPathSegment.orEmpty())
    }

    val e2eeExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) viewModel.exportE2eeSyncFile(uri)
    }

    val e2eeImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importE2eeSyncFile(uri)
    }

    val driveResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            runCatching {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                authResult.accessToken?.let { token ->
                    viewModel.completeDriveActionAfterResolution(token, pendingDriveAction)
                }
            }
        }
    }

    LaunchedEffect(debugSeed, debugOpenShare) {
        if (debugSeed) {
            viewModel.seedDemoDataIfDebug()
        }
        if (debugOpenShare) {
            viewModel.toggleShareStudio(true)
        }
    }

    LaunchedEffect(uiState.dashboard?.settings?.flagSecureEnabled) {
        onFlagSecureChanged(uiState.dashboard?.settings?.flagSecureEnabled == true)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { ev ->
            when (ev) {
                is KalaUiEvent.ShowMessage -> snackbarHostState.showSnackbar(ev.message)
                is KalaUiEvent.SwitchTab -> currentTab = ev.tab
                is KalaUiEvent.LaunchShareIntent -> {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = ev.mimeType
                        putExtra(Intent.EXTRA_STREAM, ev.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(share, ev.chooserTitle))
                }
                is KalaUiEvent.LaunchDriveResolution -> {
                    pendingDriveAction = ev.pendingAction
                    driveResolutionLauncher.launch(
                        IntentSenderRequest.Builder(ev.pendingIntent.intentSender).build()
                    )
                }
            }
        }
    }

    val dash = uiState.dashboard
    if (dash == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KalaColors.ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = KalaColors.RoseGold)
        }
        return
    }

    if (!uiState.isUnlocked) {
        LockGateScreen(
            hasBiometric = dash.settings.biometricLockEnabled,
            hasPin = dash.settings.pinHash.isNotBlank(),
            onTriggerBiometric = { onPromptBiometric { viewModel.markBiometricUnlocked() } },
            onVerifyPin = { viewModel.unlockWithPin(it) }
        )
        return
    }

    val stateHolder = rememberSaveableStateHolder()
    val activeApiKey = when (dash.settings.aiProvider) {
        com.kala.lunar.domain.model.AiProvider.GEMINI -> dash.settings.geminiApiKey
        com.kala.lunar.domain.model.AiProvider.OPENAI -> dash.settings.openAiApiKey
        com.kala.lunar.domain.model.AiProvider.OPENROUTER -> dash.settings.openRouterApiKey
    }
    val cloudAiConfigured = dash.settings.cloudAiEnabled && activeApiKey.isNotBlank()
    val quickSuggestions = remember(dash.profile, dash.prediction) {
        val nextDate = java.time.LocalDate.ofEpochDay(dash.prediction.predictedNextStartEpochDay)
            .format(java.time.format.DateTimeFormatter.ofPattern("MMM d"))
        listOf(
            "How is she likely feeling today & what helps most?",
            "Why do cycles lengthen under stress or exams?",
            "Cramps yesterday, bleeding actually started tonight",
            "What will ~$nextDate (next phase) feel like?",
            "Slept 7.5 hours and drank 6 cups of water today"
        )
    }

    val homeListState = rememberLazyListState()
    val todayLog = dash.logsByDay[dash.todayEpochDay]
    val effectiveBackdropPhase = remember(uiState.previewEpochDay, dash.prediction, dash.cycles, dash.logsByDay, dash.profile) {
        val pd = uiState.previewEpochDay ?: dash.todayEpochDay
        if (pd == dash.todayEpochDay) {
            dash.prediction.activePhase
        } else {
            val activeStart = dash.prediction.activeCycleStartEpochDay ?: (dash.todayEpochDay - dash.prediction.currentCycleDay + 1)
            val len = dash.prediction.expectedCycleLength.coerceIn(21, 45)
            val d = ((((pd - activeStart) % len) + len) % len).toInt() + 1
            val bleed = dash.prediction.expectedBleedLength
            val ov = (len - 14).coerceIn(bleed + 3, len - 7)
            when {
                d <= bleed -> com.kala.lunar.domain.model.CyclePhase.MENSTRUAL
                d < ov - 4 -> com.kala.lunar.domain.model.CyclePhase.FOLLICULAR
                d <= ov + 1 -> com.kala.lunar.domain.model.CyclePhase.OVULATORY
                else -> com.kala.lunar.domain.model.CyclePhase.LUTEAL
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackdrop(
            activePhase = effectiveBackdropPhase,
            crampIntensity = todayLog?.crampIntensity ?: 0,
            stressLevel = todayLog?.stressLevel ?: 2,
            tabIndex = currentTab.ordinal,
            scrollProgress = {
                if (currentTab == KalaTab.HOME) {
                    val idx = homeListState.firstVisibleItemIndex
                    ((idx * 320f + homeListState.firstVisibleItemScrollOffset) / 1400f).coerceIn(0f, 1.2f)
                } else 0.15f
            }
        )

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        containerColor = KalaColors.IndigoCard,
                        contentColor = KalaColors.StarlightIvory,
                        actionColor = KalaColors.RoseGold,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .border(0.8.dp, KalaColors.RoseGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    )
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, KalaColors.ObsidianBg.copy(alpha = 0.94f), KalaColors.ObsidianBg)
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(KalaColors.NavTop, KalaColors.NavBottom)
                                )
                            )
                            .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(28.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        val tabCount = KalaTab.entries.size
                        val slotW = maxWidth / tabCount
                        val pillOffsetX by animateDpAsState(
                            targetValue = slotW * currentTab.ordinal + (slotW - 18.dp) / 2f,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = 0.78f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                            ),
                            label = "nav_glide_indicator"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KalaTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { currentTab = tab }
                                        )
                                        .padding(top = 4.dp, bottom = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (selected) KalaColors.RoseGold else KalaColors.LavenderDim,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.sp,
                                        color = if (selected) KalaColors.StarlightIvory else KalaColors.LavenderDim
                                    )
                                }
                            }
                        }
                        // Smooth gliding rose-gold capsule indicator beneath active tab
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = pillOffsetX, y = (-2).dp)
                                .width(18.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(KalaColors.RoseGold)
                        )
                    }
                }
            }
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 18 * dir }) togetherWith
                            (fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { -it / 22 * dir })
                    },
                    label = "tab_transition"
                ) { tab ->
                    stateHolder.SaveableStateProvider(tab.route) {
                        when (tab) {
                            KalaTab.HOME -> HomeScreen(
                                dashboard = dash,
                                aiQuery = uiState.aiQuery,
                                isAiThinking = uiState.isAiThinking,
                                isRefreshingWisdom = uiState.isRefreshingWisdom,
                                cloudAiConfigured = cloudAiConfigured,
                                chatTurnCount = uiState.aiChatHistory.size,
                                quickGlanceAiOverrides = uiState.quickGlanceAiOverrides,
                                autoLodgedUndoLabel = uiState.autoLodgedUndoLabel,
                                previewEpochDay = uiState.previewEpochDay,
                                listState = homeListState,
                                onSelectPreviewDate = viewModel::selectPreviewEpochDay,
                            onUndoAutoLodge = viewModel::undoAutoLodgedAction,
                            onDismissAutoLodge = viewModel::dismissAutoLodgedBanner,
                            onAiQueryChange = viewModel::updateAiQuery,
                            onAiSubmit = viewModel::submitAiQuery,
                            onOpenChatDrawer = { viewModel.toggleAiChatDrawer(true) },
                            onOpenAiSetup = { viewModel.toggleAiWizard(true) },
                            onRefreshWisdom = viewModel::refreshDailyWisdom,
                            onRefreshQuickGlance = viewModel::refreshQuickGlanceWithAi,
                            onOpenCheckInMessages = { viewModel.toggleCheckInMessages(true) },
                            onOpenQuickLog = { day -> viewModel.openLogger(day) },
                            onOpenBreathing = { viewModel.toggleBreathingOrb(true) },
                            onOpenShareStudio = { viewModel.toggleShareStudio(true) },
                            onOpenSoakTimer = { viewModel.toggleSoakTimerSheet(true) },
                            onOpenReliefTracker = { viewModel.toggleReliefSheet(true) },
                            onOpenProfileSheet = { viewModel.toggleProfileSheet(true) },
                            onOpenGuide = { viewModel.toggleGuideOnboarding(true) },
                            onOpenDoctorBrief = viewModel::openDoctorBrief
                        )
                        KalaTab.CALENDAR -> CosmicCalendarScreen(
                            dashboard = dash,
                            selectedEpochDay = uiState.inspectorEpochDay,
                            onSelectDate = viewModel::openInspector
                        )
                        KalaTab.INSIGHTS -> InsightsScreen(
                            dashboard = dash,
                            onToggleCycleSkipped = viewModel::toggleCycleSkipped,
                            onDeleteCycle = viewModel::deleteCycle,
                            onOpenDoctorBrief = viewModel::openDoctorBrief
                        )
                        KalaTab.LUNAR -> LunarHeritageScreen(
                            dashboard = dash,
                            onToggleChandraKala = viewModel::setShowChandraKala
                        )
                        KalaTab.SETTINGS -> SettingsScreen(
                            dashboard = dash,
                            onOpenProfileSheet = { viewModel.toggleProfileSheet(true) },
                            onOpenGuide = { viewModel.toggleGuideOnboarding(true) },
                            onOpenAiWizard = { viewModel.toggleAiWizard(true) },
                            onSwitchAppIconStyle = viewModel::switchAppIconStyle,
                            onSwitchThemeMode = viewModel::setThemeMode,
                            onToggleAutoLodge = viewModel::setAutoLodgeAiLogs,
                            onUpdateNotifications = viewModel::updateNotifications,
                            onToggleBiometric = viewModel::setBiometricLock,
                            onSetPin = viewModel::setPin,
                            onToggleFlagSecure = viewModel::setFlagSecure,
                            onBackupDriveNow = { viewModel.triggerDriveAction("BACKUP") },
                            onRestoreDriveNow = { viewModel.triggerDriveAction("RESTORE") },
                            onToggleDriveWifiOnly = viewModel::setDriveWifiOnly,
                            onExportSaf = { safExportLauncher.launch("Kala_Cycle_Journal.md") },
                            onImportSaf = { safImportLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) },
                            onImportExternalHistory = { externalHistoryImportLauncher.launch(arrayOf("text/*", "application/json", "*/*")) },
                            safetySnapshots = uiState.safetySnapshots,
                            onCaptureSnapshot = viewModel::captureManualSnapshot,
                            onRestoreSnapshot = viewModel::restoreSafetySnapshot,
                            onUploadSnapshotDrive = { viewModel.triggerDriveAction("SNAPSHOT_UPLOAD") },
                            onToggleStrictOffline = viewModel::setStrictOfflineMode,
                            onUpdatePiiSanitizer = viewModel::updatePiiSanitizer,
                            onInspectPayload = viewModel::openPayloadPreview,
                            onOpenE2eeSync = { viewModel.toggleE2eeSyncSheet(true) },
                            isCheckingUpdate = uiState.isCheckingUpdate,
                            onCheckUpdates = viewModel::checkForUpdatesManually
                        )
                        }
                    }
                }
            }
        }

        // Modal Sheets & Dialogs
        if (uiState.showAiChatDrawer) {
            AiChatDrawerSheet(
                history = uiState.aiChatHistory,
                query = uiState.aiQuery,
                isThinking = uiState.isAiThinking,
                cloudAiConfigured = cloudAiConfigured,
                activeModelLabel = "${dash.settings.aiProvider.displayName} • ${dash.settings.aiModelId}",
                quickSuggestions = quickSuggestions,
                onQueryChange = viewModel::updateAiQuery,
                onSubmit = viewModel::submitAiQuery,
                onConfirmActions = viewModel::confirmAiActions,
                onDismissTurnActions = viewModel::dismissTurnActions,
                onDeleteTurn = viewModel::deleteChatTurn,
                onClearChat = viewModel::clearAiChat,
                onOpenAiSetup = {
                    viewModel.toggleAiChatDrawer(false)
                    viewModel.toggleAiWizard(true)
                },
                onDismiss = { viewModel.toggleAiChatDrawer(false) }
            )
        }

        uiState.inspectorEpochDay?.let { day ->
            DayInspectorSheet(
                epochDay = day,
                profile = dash.profile,
                prediction = dash.prediction,
                cycles = dash.cycles,
                existingLog = dash.logsByDay[day],
                onMarkDayOne = viewModel::markDayOne,
                onMarkBleedEnd = viewModel::markBleedEnd,
                onMarkPreBleedOnly = viewModel::markPreBleedOnly,
                onQuickSaveLog = viewModel::saveDailyLog,
                onOpenFullLogger = viewModel::openLogger,
                onJumpHomeHere = viewModel::jumpHomeToDate,
                onDismiss = viewModel::closeInspector
            )
        }

        uiState.loggerEpochDay?.let { day ->
            RichLoggerSheet(
                epochDay = day,
                existingLog = dash.logsByDay[day],
                onSave = viewModel::saveDailyLog,
                onDismiss = viewModel::closeLogger
            )
        }

        if (uiState.showBreathingOrb) {
            CalmBreathingOrbModal(onDismiss = { viewModel.toggleBreathingOrb(false) })
        }

        if (uiState.showShareStudio) {
            ShareSummaryStudioSheet(
                dashboard = dash,
                options = uiState.summaryOptions,
                isPolishing = uiState.isPolishingShare,
                onPolishWithAi = viewModel::polishShareSummaryWithAi,
                onUpdateOptions = viewModel::updateSummaryOptions,
                onSharePng = viewModel::shareSummaryPng,
                onSavePng = viewModel::saveSummaryPngToGallery,
                onSharePdf = viewModel::shareSummaryPdf,
                onDismiss = { viewModel.toggleShareStudio(false) }
            )
        }

        if (uiState.showProfileSheet) {
            ProfileEditorSheet(
                initial = dash.profile,
                isAnalyzing = uiState.isAnalyzingContext,
                onAnalyzeStory = viewModel::analyzeAndSaveContextStory,
                onSave = viewModel::saveProfile,
                onDismiss = { viewModel.toggleProfileSheet(false) }
            )
        }

        if (uiState.showGuideOnboarding) {
            WelcomeGuideAndContextSheet(
                dashboard = dash,
                isMandatory = !dash.settings.onboardingCompleted,
                isAnalyzing = uiState.isAnalyzingContext,
                isFetchingModels = uiState.isFetchingModels,
                liveModels = uiState.liveModels,
                testResult = uiState.aiTestResult,
                resolvedModelId = uiState.resolvedAiModelId,
                onFetchModels = viewModel::fetchLiveModels,
                onAutoSelectBestModel = viewModel::autoSelectBestModel,
                onTestConnection = viewModel::testAiConnection,
                onSaveAiSettings = viewModel::saveAiSettings,
                onAnalyzeStory = viewModel::analyzeAndSaveContextStory,
                onComplete = viewModel::completeOnboardingWithProfile,
                onDismiss = { viewModel.toggleGuideOnboarding(false) }
            )
        }

        if (uiState.showCheckInMessages) {
            CheckInMessagesSheet(
                wisdom = dash.dailyWisdom,
                onDismiss = { viewModel.toggleCheckInMessages(false) }
            )
        }

        if (uiState.showAiWizard) {
            AiSetupWizardSheet(
                dashboard = dash,
                testResult = uiState.aiTestResult,
                resolvedModelId = uiState.resolvedAiModelId,
                isFetchingModels = uiState.isFetchingModels,
                liveModels = uiState.liveModels,
                onFetchModels = viewModel::fetchLiveModels,
                onAutoSelectBestModel = viewModel::autoSelectBestModel,
                onTestConnection = viewModel::testAiConnection,
                onSave = viewModel::saveAiSettings,
                onDismiss = { viewModel.toggleAiWizard(false) }
            )
        }

        uiState.doctorBriefText?.let { brief ->
            DoctorBriefDialog(briefText = brief, onDismiss = viewModel::closeDoctorBrief)
        }

        if (uiState.showSoakTimerSheet) {
            SoakRateTimerSheet(
                soakSummary = dash.soakRate,
                recentChanges = dash.flowChanges,
                onLogChange = viewModel::logFlowChange,
                onDeleteChange = viewModel::deleteFlowChange,
                onDismiss = { viewModel.toggleSoakTimerSheet(false) }
            )
        }

        if (uiState.showReliefSheet) {
            ReliefRemedyTrackerSheet(
                todayFlow = dash.logsByDay[dash.todayEpochDay]?.flow,
                remedyStats = dash.remedyStats,
                recentRemedies = dash.remedyLogs,
                onLogRemedy = viewModel::logRemedy,
                onDeleteRemedy = viewModel::deleteRemedy,
                onDismiss = { viewModel.toggleReliefSheet(false) }
            )
        }

        if (uiState.showE2eeSyncSheet) {
            E2eeSyncSheet(
                pairingCode = uiState.e2eePairingCode,
                strictOffline = dash.settings.strictOfflineMode,
                onRotateKey = viewModel::rotateE2eePairingCode,
                onImportKey = viewModel::importE2eePairingCode,
                onExportEncryptedFile = { e2eeExportLauncher.launch("Kala_Sync_E2EE.enc") },
                onImportEncryptedFile = { e2eeImportLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                onPushDrive = { viewModel.triggerDriveAction("E2EE_PUSH") },
                onPullDrive = { viewModel.triggerDriveAction("E2EE_PULL") },
                onDismiss = { viewModel.toggleE2eeSyncSheet(false) }
            )
        }

        if (uiState.showPayloadPreview && uiState.payloadPreview != null) {
            PiiPayloadPreviewDialog(
                result = uiState.payloadPreview!!,
                sanitizerEnabled = dash.settings.piiSanitizerEnabled,
                onDismiss = viewModel::dismissPayloadPreview
            )
        }

        uiState.availableUpdate?.let { upd ->
            AppUpdateDialog(
                update = upd,
                progress = uiState.updateProgress,
                onDownloadAndInstall = viewModel::downloadAndInstallUpdate,
                onDismiss = viewModel::dismissUpdateDialog
            )
        }
    }
}
