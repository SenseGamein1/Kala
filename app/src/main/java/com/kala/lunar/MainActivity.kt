package com.kala.lunar

import android.app.Activity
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.auth.api.identity.Identity
import com.kala.lunar.ui.KalaUiEvent
import com.kala.lunar.ui.KalaViewModel
import com.kala.lunar.ui.calendar.CosmicCalendarScreen
import com.kala.lunar.ui.components.CalmBreathingOrbModal
import com.kala.lunar.ui.components.CosmicBackdrop
import com.kala.lunar.ui.components.DayInspectorSheet
import com.kala.lunar.ui.components.RichLoggerSheet
import com.kala.lunar.ui.home.HomeScreen
import com.kala.lunar.ui.insights.InsightsScreen
import com.kala.lunar.ui.lunar.LunarHeritageScreen
import com.kala.lunar.ui.settings.AiSetupWizardSheet
import com.kala.lunar.ui.settings.DoctorBriefDialog
import com.kala.lunar.ui.settings.LockGateScreen
import com.kala.lunar.ui.settings.ProfileEditorSheet
import com.kala.lunar.ui.settings.SettingsScreen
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

        val debugSeed = if (BuildConfig.DEBUG) intent?.getBooleanExtra("seed_demo", false) == true else false
        val debugTab = if (BuildConfig.DEBUG) intent?.getStringExtra("start_tab") else null
        val debugShare = if (BuildConfig.DEBUG) intent?.getBooleanExtra("open_share", false) == true else false

        setContent {
            KalaTheme {
                KalaAppRoot(
                    debugSeed = debugSeed,
                    debugStartTab = debugTab,
                    debugOpenShare = debugShare,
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
    viewModel: KalaViewModel = hiltViewModel()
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

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = KalaColors.VelvetSurface.copy(alpha = 0.96f),
                    modifier = Modifier.border(0.5.dp, KalaColors.IndigoBorder)
                ) {
                    KalaTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = KalaColors.RoseGold,
                                selectedTextColor = KalaColors.RoseGold,
                                unselectedIconColor = KalaColors.LavenderMuted,
                                unselectedTextColor = KalaColors.LavenderMuted,
                                indicatorColor = KalaColors.IndigoCard
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    KalaTab.HOME -> HomeScreen(
                        dashboard = dash,
                        aiQuery = uiState.aiQuery,
                        isAiThinking = uiState.isAiThinking,
                        aiResponse = uiState.aiResponse,
                        onAiQueryChange = viewModel::updateAiQuery,
                        onAiSubmit = viewModel::submitAiQuery,
                        onConfirmAiAction = viewModel::confirmAiAction,
                        onDismissAiResponse = viewModel::dismissAiResponse,
                        onOpenQuickLog = { viewModel.openLogger(dash.todayEpochDay) },
                        onOpenBreathing = { viewModel.toggleBreathingOrb(true) },
                        onOpenShareStudio = { viewModel.toggleShareStudio(true) },
                        onOpenProfileSheet = { viewModel.toggleProfileSheet(true) },
                        onOpenDoctorBrief = viewModel::openDoctorBrief
                    )
                    KalaTab.CALENDAR -> CosmicCalendarScreen(
                        dashboard = dash,
                        onSelectDate = viewModel::openInspector
                    )
                    KalaTab.INSIGHTS -> InsightsScreen(
                        dashboard = dash,
                        onOpenDoctorBrief = viewModel::openDoctorBrief
                    )
                    KalaTab.LUNAR -> LunarHeritageScreen(
                        dashboard = dash,
                        onToggleChandraKala = viewModel::setShowChandraKala
                    )
                    KalaTab.SETTINGS -> SettingsScreen(
                        dashboard = dash,
                        onOpenProfileSheet = { viewModel.toggleProfileSheet(true) },
                        onOpenAiWizard = { viewModel.toggleAiWizard(true) },
                        onSwitchDecoyIcon = viewModel::switchDecoyIcon,
                        onUpdateNotifications = viewModel::updateNotifications,
                        onToggleBiometric = viewModel::setBiometricLock,
                        onSetPin = viewModel::setPin,
                        onToggleFlagSecure = viewModel::setFlagSecure,
                        onBackupDriveNow = { viewModel.triggerDriveAction("BACKUP") },
                        onRestoreDriveNow = { viewModel.triggerDriveAction("RESTORE") },
                        onToggleDriveWifiOnly = viewModel::setDriveWifiOnly,
                        onExportSaf = { safExportLauncher.launch("Kala_Cycle_Journal.md") },
                        onImportSaf = { safImportLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) }
                    )
                }
            }
        }

        // Modal Sheets & Dialogs
        uiState.inspectorEpochDay?.let { day ->
            DayInspectorSheet(
                epochDay = day,
                profile = dash.profile,
                prediction = dash.prediction,
                cycles = dash.cycles,
                existingLog = dash.logsByDay[day],
                onMarkDayOne = viewModel::markDayOne,
                onMarkPreBleedOnly = viewModel::markPreBleedOnly,
                onOpenFullLogger = viewModel::openLogger,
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
                onSave = viewModel::saveProfile,
                onDismiss = { viewModel.toggleProfileSheet(false) }
            )
        }

        if (uiState.showAiWizard) {
            AiSetupWizardSheet(
                dashboard = dash,
                testResult = uiState.aiTestResult,
                onTestConnection = viewModel::testAiConnection,
                onSave = viewModel::saveAiSettings,
                onDismiss = { viewModel.toggleAiWizard(false) }
            )
        }

        uiState.doctorBriefText?.let { brief ->
            DoctorBriefDialog(briefText = brief, onDismiss = viewModel::closeDoctorBrief)
        }
    }
}
