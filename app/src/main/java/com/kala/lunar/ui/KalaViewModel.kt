package com.kala.lunar.ui

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kala.lunar.data.backup.DriveAuthState
import com.kala.lunar.data.export.SummaryBundleData
import com.kala.lunar.data.export.SummaryExportOptions
import com.kala.lunar.data.export.SummaryExportRenderer
import com.kala.lunar.data.preferences.DecoyAlias
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.data.repository.KalaRepository
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.DailyLogRecord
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
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
    val doctorBriefText: String? = null,
    val summaryOptions: SummaryExportOptions = SummaryExportOptions(),
    val aiTestResult: String? = null,
    val isUnlocked: Boolean = false,
    val statusBanner: String? = null
)

sealed class KalaUiEvent {
    data class LaunchShareIntent(val uri: Uri, val mimeType: String, val chooserTitle: String) : KalaUiEvent()
    data class LaunchDriveResolution(val pendingIntent: PendingIntent, val pendingAction: String) : KalaUiEvent()
    data class ShowMessage(val message: String) : KalaUiEvent()
}

private data class ModalState(
    val aiQuery: String = "",
    val isAiThinking: Boolean = false,
    val aiResponse: AiAssistantResponse? = null,
    val inspectorEpochDay: Long? = null,
    val loggerEpochDay: Long? = null,
    val showBreathingOrb: Boolean = false,
    val showShareStudio: Boolean = false,
    val showAiWizard: Boolean = false,
    val showProfileSheet: Boolean = false,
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
        KalaUiState(
            dashboard = dash,
            aiQuery = m.aiQuery,
            isAiThinking = m.isAiThinking,
            aiResponse = m.aiResponse,
            inspectorEpochDay = m.inspectorEpochDay,
            loggerEpochDay = m.loggerEpochDay,
            showBreathingOrb = m.showBreathingOrb,
            showShareStudio = m.showShareStudio,
            showAiWizard = m.showAiWizard,
            showProfileSheet = m.showProfileSheet,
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
        }
    }

    fun updateAiQuery(q: String) {
        modalState.update { it.copy(aiQuery = q) }
    }

    fun submitAiQuery(queryText: String) {
        val dash = uiState.value.dashboard ?: return
        val clean = queryText.trim()
        if (clean.isEmpty()) return
        modalState.update { it.copy(aiQuery = clean, isAiThinking = true) }
        viewModelScope.launch {
            val resp = repository.askAssistant(clean, dash)
            modalState.update { it.copy(isAiThinking = false, aiResponse = resp, aiQuery = "") }
        }
    }

    fun confirmAiAction(action: AiProposedAction) {
        viewModelScope.launch {
            repository.applyAiProposedAction(action)
            modalState.update {
                it.copy(
                    aiResponse = null,
                    statusBanner = "Updated & predictions refreshed"
                )
            }
            _events.emit(KalaUiEvent.ShowMessage("Saved update & refreshed predictions"))
        }
    }

    fun dismissAiResponse() {
        modalState.update { it.copy(aiResponse = null) }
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

    fun markDayOne(epochDay: Long) {
        viewModelScope.launch {
            repository.markDayOne(epochDay)
            _events.emit(KalaUiEvent.ShowMessage("Marked Day 1 & recalculated cycle"))
        }
    }

    fun markPreBleedOnly(epochDay: Long) {
        viewModelScope.launch {
            repository.markPreBleedSpottingOnly(epochDay)
            _events.emit(KalaUiEvent.ShowMessage("Marked as pre-bleed/spotting (Day 1 unchanged)"))
        }
    }

    fun toggleBreathingOrb(show: Boolean) = modalState.update { it.copy(showBreathingOrb = show) }
    fun toggleShareStudio(show: Boolean) = modalState.update { it.copy(showShareStudio = show) }
    fun toggleAiWizard(show: Boolean) = modalState.update { it.copy(showAiWizard = show, aiTestResult = null) }
    fun toggleProfileSheet(show: Boolean) = modalState.update { it.copy(showProfileSheet = show) }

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
            _events.emit(KalaUiEvent.ShowMessage("Context profile updated"))
        }
    }

    fun testAiConnection(provider: AiProvider, key: String, modelId: String) {
        modalState.update { it.copy(aiTestResult = "Testing connection...") }
        viewModelScope.launch {
            val res = repository.testCloudAiConnection(provider, key, modelId)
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
        openRouterKey: String,
        modelId: String
    ) {
        viewModelScope.launch {
            repository.updateAiSettings(enabled, provider, geminiKey, openRouterKey, modelId)
            modalState.update { it.copy(showAiWizard = false) }
            _events.emit(KalaUiEvent.ShowMessage("AI assistant configuration saved"))
        }
    }

    fun switchDecoyIcon(alias: DecoyAlias) {
        viewModelScope.launch {
            repository.switchDecoyIcon(alias)
            _events.emit(KalaUiEvent.ShowMessage("Launcher icon switched to ${alias.title}"))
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
            _events.emit(
                KalaUiEvent.ShowMessage(
                    res.getOrElse { "Export failed: ${it.message}" }
                )
            )
        }
    }

    fun importFromSaf(uri: Uri) {
        viewModelScope.launch {
            val res = repository.importFromSafUri(uri)
            _events.emit(
                KalaUiEvent.ShowMessage(
                    res.getOrElse { "Restore failed: ${it.message}" }
                )
            )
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
