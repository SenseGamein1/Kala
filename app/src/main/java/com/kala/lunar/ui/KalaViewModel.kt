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
import com.kala.lunar.data.preferences.AppThemeMode
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.data.repository.KalaRepository
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.AppUpdateInfo
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.DailyLogRecord
import com.kala.lunar.domain.model.HygieneProductType
import com.kala.lunar.domain.model.ProductFullness
import com.kala.lunar.domain.model.ProposedActionType
import com.kala.lunar.domain.model.RemedyType
import com.kala.lunar.domain.model.SafetySnapshotMeta
import com.kala.lunar.domain.ai.SanitizedPayloadResult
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
    val isPolishingShare: Boolean = false,
    val isFetchingModels: Boolean = false,
    val liveModels: List<String> = emptyList(),
    val resolvedAiModelId: String? = null,
    val quickGlanceAiOverrides: Map<String, Pair<String, String>> = emptyMap(),
    val autoLodgedUndoLabel: String? = null,
    val previewEpochDay: Long? = null,
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showGuideOnboarding: Boolean = false,
    val showCheckInMessages: Boolean = false,
    val showSoakTimerSheet: Boolean = false,
    val showReliefSheet: Boolean = false,
    val showE2eeSyncSheet: Boolean = false,
    val showPayloadPreview: Boolean = false,
    val payloadPreview: SanitizedPayloadResult? = null,
    val e2eePairingCode: String = "",
    val safetySnapshots: List<SafetySnapshotMeta> = emptyList(),
    val availableUpdate: AppUpdateInfo? = null,
    val updateProgress: Float? = null,
    val isCheckingUpdate: Boolean = false,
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
    val isPolishingShare: Boolean = false,
    val isFetchingModels: Boolean = false,
    val liveModels: List<String> = emptyList(),
    val resolvedAiModelId: String? = null,
    val quickGlanceAiOverrides: Map<String, Pair<String, String>> = emptyMap(),
    val autoLodgedUndoLabel: String? = null,
    val previewEpochDay: Long? = null,
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showGuideOnboarding: Boolean? = null,
    val showCheckInMessages: Boolean = false,
    val showSoakTimerSheet: Boolean = false,
    val showReliefSheet: Boolean = false,
    val showE2eeSyncSheet: Boolean = false,
    val showPayloadPreview: Boolean = false,
    val payloadPreview: SanitizedPayloadResult? = null,
    val e2eePairingCode: String = "",
    val safetySnapshots: List<SafetySnapshotMeta> = emptyList(),
    val availableUpdate: AppUpdateInfo? = null,
    val updateProgress: Float? = null,
    val isCheckingUpdate: Boolean = false,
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
    private var lastAutoLodgedBackup: List<Pair<Long, DailyLogRecord?>> = emptyList()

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
            isPolishingShare = m.isPolishingShare,
            isFetchingModels = m.isFetchingModels,
            liveModels = m.liveModels,
            resolvedAiModelId = m.resolvedAiModelId,
            quickGlanceAiOverrides = m.quickGlanceAiOverrides,
            autoLodgedUndoLabel = m.autoLodgedUndoLabel,
            previewEpochDay = m.previewEpochDay,
            inspectorEpochDay = m.inspectorEpochDay,
            loggerEpochDay = m.loggerEpochDay,
            showBreathingOrb = m.showBreathingOrb,
            showShareStudio = m.showShareStudio,
            showAiWizard = m.showAiWizard,
            showProfileSheet = m.showProfileSheet,
            showGuideOnboarding = guideVisible,
            showCheckInMessages = m.showCheckInMessages,
            showSoakTimerSheet = m.showSoakTimerSheet,
            showReliefSheet = m.showReliefSheet,
            showE2eeSyncSheet = m.showE2eeSyncSheet,
            showPayloadPreview = m.showPayloadPreview,
            payloadPreview = m.payloadPreview,
            e2eePairingCode = m.e2eePairingCode,
            safetySnapshots = m.safetySnapshots,
            availableUpdate = m.availableUpdate,
            updateProgress = m.updateProgress,
            isCheckingUpdate = m.isCheckingUpdate,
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
            refreshSafetySnapshots()
            // Subtle daily release check (skipped automatically when Strict Offline Mode is enabled)
            repository.checkForAppUpdate(force = false).onSuccess { info ->
                if (info != null) modalState.update { it.copy(availableUpdate = info) }
            }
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
                showAiChatDrawer = true,
                aiChatHistory = priorHistory + userTurn
            )
        }
        viewModelScope.launch {
            val resp = repository.askAssistant(clean, priorHistory, dash)
            // Auto-lodge unambiguous symptom/mood/sleep/hydration logs when enabled, keeping an Undo snapshot!
            val autoEligible = dash.settings.autoLodgeAiLogs &&
                resp.proposedActions.isNotEmpty() &&
                resp.proposedActions.all { it.autoLodgeEligible }
            var remainingActions = resp.proposedActions
            var undoLabel: String? = null
            if (autoEligible) {
                lastAutoLodgedBackup = resp.proposedActions.map { act ->
                    act.targetEpochDay to repository.getDailyLogOnce(act.targetEpochDay)
                }
                repository.applyAiProposedActions(resp.proposedActions)
                undoLabel = "Logged: ${resp.proposedActions.joinToString(", ") { it.summaryLabel }}"
                remainingActions = emptyList()
            }
            // Jump Home timeline immediately if query asked about a specific future/past date
            val jumpAction = resp.proposedActions.firstOrNull { it.actionType == ProposedActionType.SET_HOME_DATE }
            if (jumpAction?.jumpToEpochDay != null) {
                val targetDay = jumpAction.jumpToEpochDay
                modalState.update {
                    it.copy(previewEpochDay = if (targetDay == dash.todayEpochDay) null else targetDay)
                }
                remainingActions = remainingActions.filterNot { it.actionType == ProposedActionType.SET_HOME_DATE }
            }
            val finalResp = resp.copy(proposedActions = remainingActions)
            val botTurn = AiChatTurn(
                id = System.nanoTime(),
                isUser = false,
                text = finalResp.replyText,
                sourceLabel = finalResp.sourceLabel,
                proposedActions = finalResp.proposedActions
            )
            modalState.update {
                it.copy(
                    isAiThinking = false,
                    aiResponse = finalResp,
                    autoLodgedUndoLabel = undoLabel ?: it.autoLodgedUndoLabel,
                    aiChatHistory = it.aiChatHistory + botTurn
                )
            }
        }
    }

    fun undoAutoLodgedAction() {
        val backup = lastAutoLodgedBackup
        if (backup.isEmpty()) return
        lastAutoLodgedBackup = emptyList()
        viewModelScope.launch {
            backup.forEach { (epochDay, prior) ->
                repository.restoreDailyLogSnapshot(epochDay, prior)
            }
            modalState.update { it.copy(autoLodgedUndoLabel = null) }
            _events.emit(KalaUiEvent.ShowMessage("Undid automatic log entry"))
        }
    }

    fun dismissAutoLodgedBanner() {
        modalState.update { it.copy(autoLodgedUndoLabel = null) }
    }

    fun confirmAiActions(actions: List<AiProposedAction>) {
        if (actions.isEmpty()) return
        val dash = uiState.value.dashboard
        viewModelScope.launch {
            val openAction = actions.firstOrNull { it.actionType == ProposedActionType.OPEN_SCREEN }
            val jumpAction = actions.firstOrNull { it.actionType == ProposedActionType.SET_HOME_DATE }
            val dataActions = actions.filter {
                it.actionType != ProposedActionType.OPEN_SCREEN && it.actionType != ProposedActionType.SET_HOME_DATE
            }
            if (dataActions.isNotEmpty()) {
                repository.applyAiProposedActions(dataActions)
            }
            if (jumpAction?.jumpToEpochDay != null && dash != null) {
                modalState.update {
                    it.copy(previewEpochDay = if (jumpAction.jumpToEpochDay == dash.todayEpochDay) null else jumpAction.jumpToEpochDay)
                }
                _events.emit(KalaUiEvent.SwitchTab(KalaTab.HOME))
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
            } else if (dataActions.isNotEmpty()) {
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

    fun deleteChatTurn(turnId: Long) {
        modalState.update { it.copy(aiChatHistory = it.aiChatHistory.filterNot { t -> t.id == turnId }) }
    }

    fun dismissTurnActions(turnId: Long) {
        modalState.update {
            it.copy(
                aiChatHistory = it.aiChatHistory.map { t ->
                    if (t.id == turnId) t.copy(proposedActions = emptyList()) else t
                }
            )
        }
    }

    fun refreshQuickGlanceWithAi() {
        val dash = uiState.value.dashboard ?: return
        viewModelScope.launch {
            _events.emit(KalaUiEvent.ShowMessage("Syncing Today's At-a-Glance with AI..."))
            val res = repository.enhanceQuickGlanceWithAi(dash, dash.prediction)
            res.onSuccess { map ->
                modalState.update { it.copy(quickGlanceAiOverrides = map) }
                _events.emit(KalaUiEvent.ShowMessage("At-a-Glance synced (${map.size} tiles updated with live AI)"))
            }.onFailure { err ->
                _events.emit(
                    KalaUiEvent.ShowMessage(
                        err.message?.take(72)?.let { "AI Sync skipped: $it" } ?: "AI Sync unavailable — showing local forecast"
                    )
                )
            }
        }
    }

    fun autoSelectBestModel(provider: AiProvider, key: String, customBaseUrl: String = "") {
        modalState.update { it.copy(isFetchingModels = true, aiTestResult = "Finding best suitable model...") }
        viewModelScope.launch {
            val modelsRes = repository.fetchAvailableModels(provider, key, customBaseUrl)
            modelsRes.fold(
                onSuccess = { models ->
                    val best = repository.pickBestModel(provider, models)
                    val testRes = repository.testCloudAiConnection(provider, key, best, customBaseUrl)
                    modalState.update {
                        it.copy(
                            isFetchingModels = false,
                            liveModels = models,
                            resolvedAiModelId = testRes.getOrNull()?.resolvedModelId ?: best,
                            aiTestResult = testRes.fold(
                                onSuccess = { r -> "✓ Auto-selected best: ${r.resolvedModelId}" },
                                onFailure = { err -> "Picked $best • Check: ${err.message}" }
                            )
                        )
                    }
                },
                onFailure = { err ->
                    modalState.update {
                        it.copy(
                            isFetchingModels = false,
                            aiTestResult = "Failed: ${err.message}"
                        )
                    }
                }
            )
        }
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
    fun toggleSoakTimerSheet(show: Boolean) = modalState.update { it.copy(showSoakTimerSheet = show) }
    fun toggleReliefSheet(show: Boolean) = modalState.update { it.copy(showReliefSheet = show) }
    fun toggleE2eeSyncSheet(show: Boolean) {
        modalState.update {
            it.copy(
                showE2eeSyncSheet = show,
                e2eePairingCode = if (show) repository.getOrCreateE2eePairingCode() else it.e2eePairingCode
            )
        }
    }
    fun dismissUpdateDialog() = modalState.update { it.copy(availableUpdate = null, updateProgress = null) }
    fun dismissPayloadPreview() = modalState.update { it.copy(showPayloadPreview = false) }

    fun logFlowChange(product: HygieneProductType, fullness: ProductFullness, notes: String) {
        viewModelScope.launch {
            repository.logFlowChange(product, fullness, notes)
            _events.emit(KalaUiEvent.ShowMessage("${product.label} change logged (${fullness.label})"))
        }
    }

    fun deleteFlowChange(id: Long) {
        viewModelScope.launch { repository.deleteFlowChange(id) }
    }

    fun logRemedy(type: RemedyType, rating: Int, notes: String) {
        viewModelScope.launch {
            repository.logRemedy(type, rating, notes)
            _events.emit(KalaUiEvent.ShowMessage("Saved ${type.label} ($rating/5)"))
        }
    }

    fun deleteRemedy(id: Long) {
        viewModelScope.launch { repository.deleteRemedy(id) }
    }

    fun refreshSafetySnapshots() {
        viewModelScope.launch {
            val snaps = repository.listSafetySnapshots()
            modalState.update { it.copy(safetySnapshots = snaps) }
        }
    }

    fun captureManualSnapshot() {
        viewModelScope.launch {
            val res = repository.captureManualSnapshot()
            refreshSafetySnapshots()
            _events.emit(KalaUiEvent.ShowMessage(res.fold(onSuccess = { "Encrypted safety snapshot saved" }, onFailure = { "Snapshot failed: ${it.message}" })))
        }
    }

    fun restoreSafetySnapshot(fileName: String) {
        viewModelScope.launch {
            val res = repository.restoreSafetySnapshot(fileName)
            refreshSafetySnapshots()
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Restore failed: ${it.message}" }))
        }
    }

    fun setStrictOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setStrictOfflineMode(enabled)
            _events.emit(
                KalaUiEvent.ShowMessage(
                    if (enabled) "Strict Offline Mode ON — all outbound HTTP blocked"
                    else "Online features enabled (AI / Drive / Updates)"
                )
            )
        }
    }

    fun updatePiiSanitizer(enabled: Boolean, customTerms: String) {
        viewModelScope.launch {
            repository.updatePiiSanitizer(enabled, customTerms)
        }
    }

    fun openPayloadPreview(sampleQuery: String) {
        val profile = uiState.value.dashboard?.profile ?: return
        val res = repository.inspectOutboundPayload(
            sampleQuery.ifBlank { "How is she feeling today? My email is user@example.com and phone +91 9876543210." },
            profile
        )
        modalState.update { it.copy(showPayloadPreview = true, payloadPreview = res) }
    }

    fun importExternalHistory(uri: Uri, displayName: String = "") {
        viewModelScope.launch {
            val res = repository.importExternalHistoryUri(uri, displayName)
            refreshSafetySnapshots()
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Import failed: ${it.message}" }))
        }
    }

    fun importE2eePairingCode(raw: String) {
        val res = repository.importE2eePairingCode(raw)
        viewModelScope.launch {
            res.fold(
                onSuccess = { code ->
                    modalState.update { it.copy(e2eePairingCode = code) }
                    _events.emit(KalaUiEvent.ShowMessage("E2EE pairing key updated"))
                },
                onFailure = { err ->
                    _events.emit(KalaUiEvent.ShowMessage("Invalid key: ${err.message}"))
                }
            )
        }
    }

    fun rotateE2eePairingCode() {
        viewModelScope.launch {
            val code = repository.rotateE2eePairingCode()
            modalState.update { it.copy(e2eePairingCode = code) }
            _events.emit(KalaUiEvent.ShowMessage("Generated fresh 256-bit E2EE pairing key"))
        }
    }

    fun exportE2eeSyncFile(uri: Uri) {
        viewModelScope.launch {
            val res = repository.exportE2eeSyncToUri(uri)
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "E2EE export failed: ${it.message}" }))
        }
    }

    fun importE2eeSyncFile(uri: Uri) {
        viewModelScope.launch {
            val res = repository.importAndMergeE2eeSyncFromUri(uri)
            refreshSafetySnapshots()
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "E2EE merge failed: ${it.message}" }))
        }
    }

    fun checkForUpdatesManually() {
        modalState.update { it.copy(isCheckingUpdate = true) }
        viewModelScope.launch {
            val res = repository.checkForAppUpdate(force = true)
            modalState.update { it.copy(isCheckingUpdate = false) }
            res.fold(
                onSuccess = { info ->
                    if (info != null) {
                        modalState.update { it.copy(availableUpdate = info) }
                    } else {
                        _events.emit(KalaUiEvent.ShowMessage("You're on the latest Kalā release!"))
                    }
                },
                onFailure = { err ->
                    _events.emit(KalaUiEvent.ShowMessage(err.message ?: "Update check failed"))
                }
            )
        }
    }

    fun downloadAndInstallUpdate() {
        val upd = uiState.value.availableUpdate ?: return
        modalState.update { it.copy(updateProgress = 0.02f) }
        viewModelScope.launch {
            // Automatically protect existing encrypted data with a rolling safety snapshot before update install
            runCatching { repository.captureManualSnapshot() }.onSuccess { refreshSafetySnapshots() }
            val res = repository.downloadAndInstallUpdate(upd) { frac ->
                modalState.update { it.copy(updateProgress = frac) }
            }
            modalState.update { it.copy(updateProgress = null) }
            _events.emit(KalaUiEvent.ShowMessage(res.getOrElse { "Update download failed: ${it.message}" }))
        }
    }

    fun toggleGuideOnboarding(show: Boolean) {
        modalState.update { it.copy(showGuideOnboarding = show) }
        if (!show) {
            viewModelScope.launch { repository.setOnboardingCompleted(true) }
        }
    }

    fun completeOnboardingWithProfile(profile: ContextProfile, lastPeriodStartEpochDay: Long? = null) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            if (lastPeriodStartEpochDay != null) {
                repository.markDayOne(lastPeriodStartEpochDay)
            }
            repository.setOnboardingCompleted(true)
            modalState.update { it.copy(showGuideOnboarding = false) }
            _events.emit(KalaUiEvent.ShowMessage("Welcome to Kalā — profile & predictions calibrated"))
        }
    }

    fun jumpHomeToDate(epochDay: Long) {
        val today = uiState.value.dashboard?.todayEpochDay ?: epochDay
        modalState.update {
            it.copy(
                inspectorEpochDay = null,
                previewEpochDay = if (epochDay == today) null else epochDay
            )
        }
        viewModelScope.launch {
            _events.emit(KalaUiEvent.SwitchTab(KalaTab.HOME))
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

    fun fetchLiveModels(provider: AiProvider, key: String, customBaseUrl: String = "") {
        modalState.update { it.copy(isFetchingModels = true, aiTestResult = "Fetching live models...") }
        viewModelScope.launch {
            val res = repository.fetchAvailableModels(provider, key, customBaseUrl)
            modalState.update {
                res.fold(
                    onSuccess = { models ->
                        it.copy(
                            isFetchingModels = false,
                            liveModels = models,
                            aiTestResult = "✓ Found ${models.size} live models"
                        )
                    },
                    onFailure = { err ->
                        it.copy(
                            isFetchingModels = false,
                            aiTestResult = "Failed: ${err.message}"
                        )
                    }
                )
            }
        }
    }

    fun testAiConnection(provider: AiProvider, key: String, modelId: String, customBaseUrl: String = "") {
        modalState.update { it.copy(aiTestResult = "Testing connection...", resolvedAiModelId = null) }
        viewModelScope.launch {
            val res = repository.testCloudAiConnection(provider, key, modelId, customBaseUrl)
            modalState.update {
                it.copy(
                    aiTestResult = res.fold(
                        onSuccess = { r -> "✓ ${r.message}" },
                        onFailure = { err -> "Failed: ${err.message}" }
                    ),
                    resolvedAiModelId = res.getOrNull()?.resolvedModelId
                )
            }
        }
    }

    fun polishShareSummaryWithAi() {
        val dash = uiState.value.dashboard ?: return
        modalState.update { it.copy(isPolishingShare = true) }
        viewModelScope.launch {
            val result = repository.generateAndCacheShareAnalysis(dash)
            modalState.update { it.copy(isPolishingShare = false) }
            _events.emit(
                KalaUiEvent.ShowMessage(
                    if (result.isAiGenerated) "Summary polished with ${result.sourceLabel}"
                    else "Refreshed with Local Clinical Analyzer"
                )
            )
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAutoLodgeAiLogs(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoLodgeAiLogs(enabled) }
    }

    fun clearAiTestResult() {
        modalState.update { it.copy(aiTestResult = null, resolvedAiModelId = null, liveModels = emptyList()) }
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
        val res = when (action) {
            "RESTORE" -> repository.restoreFromDrive(token).also { refreshSafetySnapshots() }
            "E2EE_PUSH" -> repository.pushE2eeSyncToDrive(token)
            "E2EE_PULL" -> repository.pullAndMergeE2eeSyncFromDrive(token).also { refreshSafetySnapshots() }
            "SNAPSHOT_UPLOAD" -> repository.uploadLatestSnapshotToDrive(token)
            else -> repository.backupNowToDrive(token).map { "Backed up Kala_Cycle_Journal.md to Google Drive" }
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
        analysis = shareAnalysis,
        lunar = lunarToday,
        chandraKala = chandraKalaToday,
        profile = profile,
        recentLogs = logs.sortedByDescending { it.epochDay }.take(8),
        comfortTips = thoughtfulActions.map { "${it.title}: ${it.description}" },
        todayEpochDay = todayEpochDay
    )
}
