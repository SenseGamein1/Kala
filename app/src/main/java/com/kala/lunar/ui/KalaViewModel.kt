package com.kala.lunar.ui

import android.app.PendingIntent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kala.lunar.KalaTab
import com.kala.lunar.data.backup.DriveAuthState
import com.kala.lunar.data.export.SummaryBundleData
import com.kala.lunar.data.export.SummaryExportOptions
import com.kala.lunar.data.export.SummaryExportRenderer
import com.kala.lunar.data.preferences.AppIconStyle
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.data.repository.KalaRepository
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.ProposedActionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class KalaUiState(
    val dashboard: KalaDashboardSnapshot? = null,
    val aiQuery: String = "",
    val isAiThinking: Boolean = false,
    val aiResponse: AiAssistantResponse? = null,
    val aiChatHistory: List<AiChatTurn> = emptyList(),
    val showAiChatDrawer: Boolean = false,
    val isRefreshingWisdom: Boolean = false,
    val isAnalyzingContext: Boolean = false,
    val previewEpochDay: Long? = null,
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showGuideOnboarding: Boolean = false,
    val showCheckInMessages: Boolean = false,
    val doctorBriefText: String? = null,
    val summaryOptions: SummaryExportOptions = SummaryExportOptions(),
    val aiTestResult: String? = null,
    val isUnlocked: Boolean = false,
    val statusBanner: String? = null
)

sealed class KalaUiEvent {
    data class LaunchShareIntent(val uri: Uri, val mimeType: String, val chooserTitle: String) : KalaUiEvent()
    data class LaunchDriveResolution(val pendingIntent: PendingIntent, val pendingAction: String) : KalaUiEvent()
    data class SwitchTab(val tab: KalaTab) : KalaUiEvent()
    data class ShowMessage(val message: String) : KalaUiEvent()
}

private data class ModalState(
    val aiQuery: String = "",
    val isAiThinking: Boolean = false,
    val aiResponse: AiAssistantResponse? = null,
    val aiChatHistory: List<AiChatTurn> = emptyList(),
    val showAiChatDrawer: Boolean = false,
    val isRefreshingWisdom: Boolean = false,
    val isAnalyzingContext: Boolean = false,
    val previewEpochDay: Long? = null,
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showGuideOnboarding: Boolean? = null,
    val showCheckInMessages: Boolean = false,
    val doctorBriefText: String? = null,
    val summaryOptions: SummaryExportOptions = SummaryExportOptions(),
    val aiTestResult: String? = null,
    val isUnlocked: Boolean = false,
    val statusBanner: String? = null
)

@HiltViewModel
class KalaViewModel @Inject constructor(
    private val repository: KalaRepository,
    private val exportRenderer: SummaryExportRenderer
) : ViewModel() {

    private val modalState = MutableStateFlow(ModalState())
    private val _events = MutableSharedFlow<KalaUiEvent>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<KalaUiState> = combine(
        repository.dashboardFlow,
        modalState
    ) { dash, m ->
        val lockRequired = dash.settings.biometricLockEnabled || dash.settings.pinHash.isNotBlank()
        val guideVisible = m.showGuideOnboarding ?: !dash.settings.onboardingCompleted
        KalaUiState(
            dashboard = dash,
            aiQuery = m.aiQuery,
            isAiThinking = m.isAiThinking,
            aiResponse = m.aiResponse,
            aiChatHistory = m.aiChatHistory,
            showAiChatDrawer = m.showAiChatDrawer,
            isRefreshingWisdom = m.isRefreshingWisdom,
            isAnalyzingContext = m.isAnalyzingContext,
            previewEpochDay = m.previewEpochDay,
            inspectorEpochDay = m.inspectorEpochDay,
            loggerEpochDay = m.loggerEpochDay,
            showBreathingOrb = m.showBreathingOrb,
            showShareStudio = m.showShareStudio,
            showAiWizard = m.showAiWizard,
            showProfileSheet = m.showProfileSheet,
            showGuideOnboarding = guideVisible,
            showCheckInMessages = m.showCheckInMessages,
            doctorBriefText = m.doctorBriefText,
            summaryOptions = m.summaryOptions,
            aiTestResult = m.aiTestResult,
            isUnlocked = !lockRequired || m.isUnlocked,
            statusBanner = m.statusBanner
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KalaUiState())

    init {
        viewModelScope.launch {
            repository.ensureDefaultsAndSchedules()
        }
    }

    fun seedDemoDataIfDebug() {
        viewModelScope.launch {
            repository.seedDemoDataIfDebug()
            repository.setOnboardingCompleted(true)
            modalState.update { it.copy(showGuideOnboarding = false) }
        }
    }

    fun updateAiQuery(q: String) {
        modalState.update { it.copy(aiQuery = q) }
    }

    fun submitAiQuery(queryText: String) {
        val dash = uiState.value.dashboard ?: return
        val clean = queryText.trim()
        if (clean.isEmpty()) return
        val userTurn = AiChatTurn(id = System.nanoTime(), isUser = true, text = clean)
        val priorHistory = modalState.value.aiChatHistory
        modalState.update {
            it.copy(
                aiQuery = "",
                isAiThinking = true,
                aiChatHistory = priorHistory + userTurn
            )
        }
        viewModelScope.launch {
            val resp = repository.askAssistant(clean, priorHistory, dash)
            val botTurn = AiChatTurn(
                id = System.nanoTime(),
                isUser = false,
                text = resp.replyText,
                sourceLabel = resp.sourceLabel,
                proposedActions = resp.proposedActions
            )
            modalState.update {
                it.copy(
                    isAiThinking = false,
                    aiResponse = resp,
                    aiChatHistory = it.aiChatHistory + botTurn
                )
            }
        }
    }

    fun confirmAiActions(actions: List<AiProposedAction>) {
        if (actions.isEmpty()) return
        viewModelScope.launch {
            val openAction = actions.firstOrNull { it.actionType == ProposedActionType.OPEN_SCREEN }
            val dataActions = actions.filter { it.actionType != ProposedActionType.OPEN_SCREEN }
            if (dataActions.isNotEmpty()) {
                repository.applyAiProposedActions(dataActions)
            }
            modalState.update {
                it.copy(
                    aiResponse = null,
                    statusBanner = "Updated & predictions refreshed"
                )
            }
            if (openAction != null) {
                modalState.update { it.copy(showAiChatDrawer = false) }
                when (openAction.targetScreen?.uppercase()) {
                    "CALENDAR" -> _events.emit(KalaUiEvent.SwitchTab(KalaTab.CALENDAR))
                    "INSIGHTS" -> _events.emit(KalaUiEvent.SwitchTab(KalaTab.INSIGHTS))
                    "LUNAR" -> _events.emit(KalaUiEvent.SwitchTab(KalaTab.LUNAR))
                    "BREATHING" -> toggleBreathingOrb(true)
                    "SHARE" -> toggleShareStudio(true)
                    "DOCTOR_BRIEF" -> openDoctorBrief()
                    "LOGGER" -> uiState.value.dashboard?.todayEpochDay?.let { openLogger(it) }
                    "PROFILE" -> toggleProfileSheet(true)
                    "AI_SETUP" -> toggleAiWizard(true)
                }
            } else {
                _events.emit(KalaUiEvent.ShowMessage("Applied ${dataActions.size} update(s) & recalculated predictions"))
            }
        }
    }

    fun selectPreviewEpochDay(epochDay: Long?) {
        modalState.update { it.copy(previewEpochDay = epochDay) }
    }

    fun dismissAiResponse() {
        modalState.update { it.copy(aiResponse = null) }
    }

    fun toggleAiChatDrawer(show: Boolean) {
        modalState.update { it.copy(showAiChatDrawer = show) }
    }

    fun clearAiChat() {
        modalState.update { it.copy(aiChatHistory = emptyList(), aiResponse = null) }
    }

    fun refreshDailyWisdom() {
        val dash = uiState.value.dashboard ?: return
        modalState.update { it.copy(isRefreshingWisdom = true) }
        viewModelScope.launch {
            repository.refreshDailyWisdom(dash)
            modalState.update { it.copy(isRefreshingWisdom = false) }
        }
    }

    fun analyzeAndSaveContextStory(
        rawText: String,
        baseProfile: ContextProfile,
        onAnalyzed: (ContextProfile) -> Unit
    ) {
        modalState.update { it.copy(isAnalyzingContext = true) }
        viewModelScope.launch {
            val analyzed = repository.analyzeContextWithAi(rawText, baseProfile)
            modalState.update { it.copy(isAnalyzingContext = false) }
            onAnalyzed(analyzed)
        }
    }

    fun openInspector(epochDay: Long) = modalState.update { it.copy(inspectorEpochDay = epochDay) }
    fun closeInspector() = modalState.update { it.copy(inspectorEpochDay = null) }

    fun openLogger(epochDay: Long) = modalState.update {
        it.copy(inspectorEpochDay = null, loggerEpochDay = epochDay)
    }

    fun closeLogger() = modalState.update { it.copy(loggerEpochDay = null) }

    fun saveDailyLog(log: DailyLogRecord) {
        viewModelScope.launch {
            repository.saveDailyLog(log)
            modalState.update { it.copy(loggerEpochDay = null) }
            _events.emit(KalaUiEvent.ShowMessage("Daily log saved"))
        }
    }

    fun incrementTodayHydration() {
        viewModelScope.launch {
            repository.incrementTodayHydration()
            _events.emit(KalaUiEvent.ShowMessage("Hydration +1 cup logged"))
        }
    }

    fun markDayOne(epochDay: Long) {
        viewModelScope.launch {
            repository.markDayOne(epochDay)
            _events.emit(KalaUiEvent.ShowMessage("Marked Day 1 & recalculated cycle"))
        }
    }

    fun markBleedEnd(epochDay: Long) {
        viewModelScope.launch {
            repository.markBleedEnd(epochDay)
            _events.emit(KalaUiEvent.ShowMessage("Recorded bleed end date"))
        }
    }

    fun markPreBleedOnly(epochDay: Long) {
        viewModelScope.launch {
            repository.markPreBleedSpottingOnly(epochDay)
            _events.emit(KalaUiEvent.ShowMessage("Marked as pre-bleed/spotting (Day 1 unchanged)"))
        }
    }

    fun toggleCycleSkipped(cycleId: Long) {
        viewModelScope.launch {
            repository.toggleIntentionalSkippedCycle(cycleId)
            _events.emit(KalaUiEvent.ShowMessage("Updated cycle skip status"))
        }
    }

    fun deleteCycle(cycleId: Long) {
        viewModelScope.launch {
            repository.deleteCycle(cycleId)
            _events.emit(KalaUiEvent.ShowMessage("Removed cycle entry"))
        }
    }

    fun toggleBreathingOrb(show: Boolean) = modalState.update { it.copy(showBreathingOrb = show) }
    fun toggleShareStudio(show: Boolean) = modalState.update { it.copy(showShareStudio = show) }
    fun toggleAiWizard(show: Boolean) = modalState.update { it.copy(showAiWizard = show, aiTestResult = null) }
    fun toggleProfileSheet(show: Boolean) = modalState.update { it.copy(showProfileSheet = show) }
    fun toggleCheckInMessages(show: Boolean) = modalState.update { it.copy(showCheckInMessages = show) }

    fun toggleGuideOnboarding(show: Boolean) {
        modalState.update { it.copy(showGuideOnboarding = show) }
        if (!show) {
            viewModelScope.launch { repository.setOnboardingCompleted(true) }
        }
    }

    fun completeOnboardingWithProfile(profile: ContextProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            repository.setOnboardingCompleted(true)
            modalState.update { it.copy(showGuideOnboarding = false) }
            _events.emit(KalaUiEvent.ShowMessage("Welcome to Kalā — profile & predictions calibrated"))
        }
    }

    fun openDoctorBrief() {
        val dash = uiState.value.dashboard ?: return
        val brief = repository.compileDoctorBrief(dash)
        modalState.update { it.copy(doctorBriefText = brief) }
    }

    fun closeDoctorBrief() = modalState.update { it.copy(doctorBriefText = null) }

    fun updateSummaryOptions(transform: (SummaryExportOptions) -> SummaryExportOptions) {
        modalState.update { it.copy(summaryOptions = transform(it.summaryOptions)) }
    }

    fun saveProfile(profile: ContextProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            repository.setOnboardingCompleted(true)
            modalState.update { it.copy(showProfileSheet = false) }
            _events.emit(KalaUiEvent.ShowMessage("Context profile updated & predictions refreshed"))
        }
    }

    fun testAiConnection(provider: AiProvider, key: String, modelId: String, customBaseUrl: String = "") {
        modalState.update { it.copy(aiTestResult = "Testing connection...") }
        viewModelScope.launch {
            val res = repository.testCloudAiConnection(provider, key, modelId, customBaseUrl)
            modalState.update {
                it.copy(
                    aiTestResult = res.fold(
                        onSuccess = { msg -> "✓ $msg" },
                        onFailure = { err -> "Failed: ${err.message}" }
                    )
                )
            }
        }
    }

    fun saveAiSettings(
        enabled: Boolean,
        provider: AiProvider,
        geminiKey: String,
        openAiKey: String,
        openRouterKey: String,
        modelId: String,
        customBaseUrl: String = ""
    ) {
        viewModelScope.launch {
            repository.updateAiSettings(enabled, provider, geminiKey, openAiKey, openRouterKey, modelId, customBaseUrl)
            modalState.update { it.copy(showAiWizard = false) }
            _events.emit(KalaUiEvent.ShowMessage("AI assistant configuration saved"))
        }
    }

    fun switchAppIconStyle(style: AppIconStyle) {
        viewModelScope.launch {
            repository.switchAppIconStyle(style)
            _events.emit(KalaUiEvent.ShowMessage("App icon updated to ${style.title}"))
        }
    }

    fun updateNotifications(enabled: Boolean, ultraDiscreet: Boolean, customText: String) {
        viewModelScope.launch {
            repository.updateNotificationSettings(enabled, ultraDiscreet, customText)
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricLock(enabled)
            if (enabled) modalState.update { it.copy(isUnlocked = true) }
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            repository.setPin(pin)
            modalState.update { it.copy(isUnlocked = true) }
            _events.emit(KalaUiEvent.ShowMessage(if (pin.isBlank()) "PIN cleared" else "4-digit PIN saved"))
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val stored = uiState.value.dashboard?.settings?.pinHash.orEmpty()
        val ok = repository.verifyPin(pin, stored)
        if (ok) modalState.update { it.copy(isUnlocked = true) }
        return ok
    }

    fun markBiometricUnlocked() {
        modalState.update { it.copy(isUnlocked = true) }
    }

    fun setFlagSecure(enabled: Boolean) {
        viewModelScope.launch { repository.setFlagSecure(enabled) }
    }

    fun setShowChandraKala(show: Boolean) {
        viewModelScope.launch { repository.setShowChandraKala(show) }
    }

    fun exportToSaf(uri: Uri) {
        viewModelScope.launch {
            val res = repository.exportToSafUri(uri)
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Export failed: ${it.message}" }))
        }
    }

    fun importFromSaf(uri: Uri) {
        viewModelScope.launch {
            val res = repository.importFromSafUri(uri)
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Restore failed: ${it.message}" }))
        }
    }

    fun triggerDriveAction(action: String) {
        viewModelScope.launch {
            when (val auth = repository.requestDriveAuth()) {
                is DriveAuthState.Authorized -> executeDriveWithToken(auth.accessToken, action)
                is DriveAuthState.NeedsResolution ->
                    _events.emit(KalaUiEvent.LaunchDriveResolution(auth.pendingIntent, action))
                is DriveAuthState.Error ->
                    _events.emit(KalaUiEvent.ShowMessage(auth.message))
            }
        }
    }

    fun completeDriveActionAfterResolution(accessToken: String, action: String) {
        viewModelScope.launch { executeDriveWithToken(accessToken, action) }
    }

    private suspend fun executeDriveWithToken(token: String, action: String) {
        val res = if (action == "RESTORE") {
            repository.restoreFromDrive(token)
        } else {
            repository.backupNowToDrive(token).map { "Backed up Kala_Cycle_Journal.md to Google Drive" }
        }
        _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Drive sync failed: ${it.message}" }))
    }

    fun setDriveWifiOnly(wifiOnly: Boolean) {
        val cur = uiState.value.dashboard?.settings ?: return
        viewModelScope.launch {
            repository.updateDrivePreferences(cur.driveBackupEnabled, cur.driveAccountEmail, wifiOnly)
        }
    }

    fun shareSummaryPng() {
        val dash = uiState.value.dashboard ?: return
        val opts = uiState.value.summaryOptions
        viewModelScope.launch {
            val uri = exportRenderer.exportPngToShareUri(dash.toSummaryBundle(), opts)
            _events.emit(KalaUiEvent.LaunchShareIntent(uri, "image/png", "Share Summary Card"))
        }
    }

    fun saveSummaryPngToGallery() {
        val dash = uiState.value.dashboard ?: return
        val opts = uiState.value.summaryOptions
        viewModelScope.launch {
            val res = exportRenderer.savePngToGallery(dash.toSummaryBundle(), opts)
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Save failed: ${it.message}" }))
        }
    }

    fun shareSummaryPdf() {
        val dash = uiState.value.dashboard ?: return
        val opts = uiState.value.summaryOptions
        viewModelScope.launch {
            val uri = exportRenderer.exportPdfToShareUri(dash.toSummaryBundle(), opts)
            _events.emit(KalaUiEvent.LaunchShareIntent(uri, "application/pdf", "Share A4 PDF Brief"))
        }
    }

    private fun KalaDashboardSnapshot.toSummaryBundle() = SummaryBundleData(
        prediction = prediction,
        variability = variability,
        lunar = lunarToday,
        chandraKala = chandraKalaToday,
        profile = profile,
        recentLogs = logs.sortedByDescending { it.epochDay }.take(8),
        comfortTips = thoughtfulActions.map { "${it.title}: ${it.description}" },
        todayEpochDay = todayEpochDay
    )
}
