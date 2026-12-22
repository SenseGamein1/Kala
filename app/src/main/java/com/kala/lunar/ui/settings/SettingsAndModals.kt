package com.kala.lunar.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.preferences.AppIconStyle
import com.kala.lunar.data.preferences.AppThemeMode
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.data.update.AppUpdateChecker
import com.kala.lunar.BuildConfig
import com.kala.lunar.domain.model.SafetySnapshotMeta
import com.kala.lunar.domain.ai.ContextProfileAnalyzer
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.cycle.AdaptiveCyclePredictor
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.ui.components.KalaDropdownField
import com.kala.lunar.ui.components.KalaMenuCard
import com.kala.lunar.ui.components.KalaSheetHeader
import com.kala.lunar.ui.components.KalaTextField
import com.kala.lunar.ui.theme.KalaColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class NotificationStyleMode(val label: String) {
    POETIC("Poetic Lunar Phrasing"),
    STANDARD("Standard Cycle & Tithi"),
    CUSTOM("Custom Reminder Text")
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    dashboard: KalaDashboardSnapshot,
    onOpenProfileSheet: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAiWizard: () -> Unit,
    onSwitchAppIconStyle: (AppIconStyle) -> Unit,
    onSwitchThemeMode: (AppThemeMode) -> Unit,
    onToggleAutoLodge: (Boolean) -> Unit,
    onUpdateNotifications: (Boolean, Boolean, String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onBackupDriveNow: () -> Unit,
    onRestoreDriveNow: () -> Unit,
    onToggleDriveWifiOnly: (Boolean) -> Unit,
    onExportSaf: () -> Unit,
    onImportSaf: () -> Unit,
    onImportExternalHistory: () -> Unit,
    safetySnapshots: List<SafetySnapshotMeta>,
    onCaptureSnapshot: () -> Unit,
    onRestoreSnapshot: (String) -> Unit,
    onUploadSnapshotDrive: () -> Unit,
    onToggleStrictOffline: (Boolean) -> Unit,
    onUpdatePiiSanitizer: (Boolean, String) -> Unit,
    onInspectPayload: (String) -> Unit,
    onOpenE2eeSync: () -> Unit,
    isCheckingUpdate: Boolean,
    onCheckUpdates: () -> Unit
) {
    val context = LocalContext.current
    val settings = dashboard.settings
    var customTerms by remember(settings.piiCustomTerms) { mutableStateOf(settings.piiCustomTerms) }
    var customNotifText by remember(settings.customNotificationText) { mutableStateOf(settings.customNotificationText) }
    var notifMode by remember(settings.ultraDiscreetNotifications, settings.customNotificationText) {
        mutableStateOf(
            when {
                settings.customNotificationText.isNotBlank() -> NotificationStyleMode.CUSTOM
                settings.ultraDiscreetNotifications -> NotificationStyleMode.POETIC
                else -> NotificationStyleMode.STANDARD
            }
        )
    }
    var pinInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_title") {
            Column {
                Text(
                    text = "Settings & Vault",
                    fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp,
                    color = KalaColors.StarlightIvory
                )
                Text("Encrypted backups, AI firewall, theme & privacy lock.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Context Profile, AI & Guide
        item(key = "context_and_ai") {
            KalaMenuCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfileSheet),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = KalaColors.RoseGold)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Her Rhythm & World Profile", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${dashboard.profile.mode.label} • Age ${dashboard.profile.exactAge} • ${dashboard.profile.weightKg.toInt()} kg • ${dashboard.profile.cityName}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Edit", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                }

                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAiWizard),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.PhaseOvulatory)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Engine (Gemini / OpenAI / OpenRouter)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (settings.cloudAiEnabled) "${settings.aiProvider.displayName} • ${settings.aiModelId}"
                            else "100% Offline Local Engine (tap to connect API key)",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Setup", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                }

                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-lodge simple AI logs", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        Text("Logs symptoms/sleep/water immediately with 1-tap Undo", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.autoLodgeAiLogs, onCheckedChange = onToggleAutoLodge)
                }

                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenGuide),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = KalaColors.LavenderMuted)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Feature Tour & Setup Wizard", style = MaterialTheme.typography.titleMedium)
                        Text("Revisit AI setup, baselines & feature guide", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Open", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                }
            }
        }

        // Theme & App Appearance
        item(key = "app_appearance_icons") {
            KalaMenuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = KalaColors.RoseGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("App Theme & Home Icon", style = MaterialTheme.typography.titleMedium)
                }
                KalaDropdownField(
                    label = "Visual Theme",
                    selectedLabel = "${settings.themeMode.title} — ${settings.themeMode.subtitle}",
                    options = AppThemeMode.entries.map { it to "${it.title} (${it.subtitle})" },
                    isSelected = { it == settings.themeMode },
                    onSelect = onSwitchThemeMode
                )
                KalaDropdownField(
                    label = "Launcher Icon & Title",
                    selectedLabel = "${settings.activeIconStyle.title} — ${settings.activeIconStyle.subtitle}",
                    options = AppIconStyle.entries.map { it to "${it.title} (${it.subtitle})" },
                    isSelected = { it == settings.activeIconStyle },
                    onSelect = onSwitchAppIconStyle
                )
            }
        }

        // Google Drive Auto-Backup + Local SAF
        item(key = "backup_section") {
            KalaMenuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = KalaColors.PhaseOvulatory)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Google Drive & Local Journal Backup", style = MaterialTheme.typography.titleMedium)
                        val lastTime = if (settings.lastBackupEpochMs > 0L) {
                            Instant.ofEpochMilli(settings.lastBackupEpochMs)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("dd MMM, HH:mm"))
                        } else "Never"
                        Text("${settings.lastBackupStatus} • Last: $lastTime", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text(
                    "Single-file Markdown + lossless JSON block (Kala_Backups/Kala_Cycle_Journal.md) using minimal drive.file scope.",
                    style = MaterialTheme.typography.bodySmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-sync over Wi-Fi only", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.driveWifiOnly, onCheckedChange = onToggleDriveWifiOnly)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onBackupDriveNow,
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Backup to Drive", color = KalaColors.OnAccent, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRestoreDriveNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Drive", color = KalaColors.StarlightIvory, maxLines = 1)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportSaf, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export .md", color = KalaColors.LavenderMuted)
                    }
                    OutlinedButton(onClick = onImportSaf, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Text("Import .md", color = KalaColors.LavenderMuted)
                    }
                }

                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                OutlinedButton(
                    onClick = onImportExternalHistory,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = KalaColors.PhaseOvulatory)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import History (CSV / JSON — Flo, Clue & Universal)", color = KalaColors.PhaseOvulatory, fontSize = 11.5.sp)
                }

                OutlinedButton(
                    onClick = onOpenE2eeSync,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp), tint = KalaColors.RoseGold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("E2EE Two-Device Sync (QR & Drive)", color = KalaColors.RoseGold, fontSize = 12.sp)
                }
            }
        }

        // Rolling Local Safety Snapshots (Last 3) + Optional Drive Upload
        item(key = "safety_snapshots") {
            val snapFmt = remember { DateTimeFormatter.ofPattern("dd MMM, HH:mm") }
            KalaMenuCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Safety Snapshots (Last 3)", style = MaterialTheme.typography.titleMedium)
                        Text("Encrypted AES-256-GCM snapshots saved before every import/restore.", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = onCaptureSnapshot, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("Save Now", fontSize = 11.sp, color = KalaColors.RoseGold)
                    }
                }
                if (safetySnapshots.isEmpty()) {
                    Text("No snapshots captured yet. Tap Save Now or run an import.", style = MaterialTheme.typography.bodySmall)
                } else {
                    safetySnapshots.forEach { snap ->
                        val ts = Instant.ofEpochMilli(snap.createdAtMs).atZone(ZoneId.systemDefault()).format(snapFmt)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KalaColors.ChipSurface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.reason, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                                Text("$ts • ${snap.cyclesCount} cycles • ${snap.logsCount} logs", fontSize = 10.5.sp, color = KalaColors.LavenderDim)
                            }
                            Text(
                                "Restore",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KalaColors.PhaseOvulatory,
                                modifier = Modifier.clickable { onRestoreSnapshot(snap.fileName) }.padding(4.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onUploadSnapshotDrive,
                    enabled = !settings.strictOfflineMode,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sync Latest Encrypted Snapshot to Drive", fontSize = 11.5.sp, color = KalaColors.LavenderMuted)
                }
            }
        }

        // On-Device AI PII Sanitizer & Master Air-Gap Switch
        item(key = "ai_privacy_airgap") {
            KalaMenuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = KalaColors.PhaseOvulatory)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Privacy, Sanitizer & Air-Gap", style = MaterialTheme.typography.titleMedium)
                }
                // Live Privacy Audit Pills (verifiable local security posture)
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "SQLCipher AES-256" to KalaColors.PhaseOvulatory,
                        "0 Trackers" to KalaColors.PhaseOvulatory,
                        "allowBackup=false" to KalaColors.LavenderMuted,
                        (if (settings.piiSanitizerEnabled) "PII Scrub ON" else "PII Scrub OFF") to (if (settings.piiSanitizerEnabled) KalaColors.PhaseOvulatory else KalaColors.PhaseFollicular),
                        (if (settings.strictOfflineMode) "Air-Gap ON" else "BYOK Ready") to (if (settings.strictOfflineMode) KalaColors.PhaseOvulatory else KalaColors.RoseGold)
                    ).forEach { (pillText, col) ->
                        Text(
                            text = "● $pillText",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = col,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(col.copy(alpha = 0.14f))
                                .border(0.6.dp, col.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Strict Offline / Air-Gap Mode", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        Text("Blocks all outbound HTTP calls. Leave off only when using cloud AI, Drive, or updates.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.strictOfflineMode, onCheckedChange = onToggleStrictOffline)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("On-Device PII Sanitizer", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        Text("Strips names, emails, phones & PIN codes while keeping personalization intact.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.piiSanitizerEnabled,
                        onCheckedChange = { onUpdatePiiSanitizer(it, customTerms) }
                    )
                }
                KalaTextField(
                    value = customTerms,
                    onValueChange = {
                        customTerms = it
                        onUpdatePiiSanitizer(settings.piiSanitizerEnabled, it)
                    },
                    label = "Custom words/names to strip (comma-separated)",
                    placeholder = "e.g., Alex, Hostel B"
                )
                OutlinedButton(
                    onClick = { onInspectPayload("") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Inspect Outbound AI Payload", color = KalaColors.PhaseOvulatory, fontSize = 12.sp)
                }
            }
        }

        // Poetic Notification Engine with Dropdown + Custom option
        item(key = "gentle_notifications") {
            KalaMenuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = KalaColors.RoseGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gentle Notification Wording", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily rhythm reminders", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = {
                            onUpdateNotifications(it, notifMode == NotificationStyleMode.POETIC, if (notifMode == NotificationStyleMode.CUSTOM) customNotifText else "")
                        }
                    )
                }

                KalaDropdownField(
                    label = "Notification Style",
                    selectedLabel = notifMode.label,
                    options = NotificationStyleMode.entries.map { it to it.label },
                    isSelected = { it == notifMode },
                    onSelect = { chosen ->
                        notifMode = chosen
                        if (chosen != NotificationStyleMode.CUSTOM) {
                            customNotifText = ""
                            onUpdateNotifications(settings.notificationsEnabled, chosen == NotificationStyleMode.POETIC, "")
                        }
                    }
                )

                if (notifMode == NotificationStyleMode.CUSTOM) {
                    KalaTextField(
                        value = customNotifText,
                        onValueChange = { customNotifText = it },
                        label = "Custom reminder text",
                        placeholder = "Evening check-in"
                    )
                    OutlinedButton(
                        onClick = { onUpdateNotifications(settings.notificationsEnabled, false, customNotifText) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Custom Reminder", color = KalaColors.RoseGold)
                    }
                }
            }
        }

        // Security Suite
        item(key = "security_suite") {
            KalaMenuCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = KalaColors.PhaseLuteal)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("App Lock & Screen Privacy", style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Biometric unlock on launch", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = settings.biometricLockEnabled, onCheckedChange = onToggleBiometric)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Block OS Screenshots (FLAG_SECURE)", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        Text("Hides recents thumbnail & disables screenshots", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.flagSecureEnabled, onCheckedChange = onToggleFlagSecure)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        KalaTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                            label = if (settings.pinHash.isBlank()) "Set 4-digit PIN" else "Update 4-digit PIN",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (pinInput.length == 4 || pinInput.isEmpty()) {
                                onSetPin(pinInput)
                                pinInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (pinInput.isEmpty() && settings.pinHash.isNotBlank()) "Clear" else "Save", color = KalaColors.OnAccent)
                    }
                }
                Text(
                    "Database encrypted at rest with SQLCipher AES-256 (AndroidKeyStore) • OS cloud backup disabled.",
                    fontSize = 10.5.sp,
                    color = KalaColors.PhaseOvulatory
                )
            }
        }

        // Updates, Help & Feedback, and Creator Credits
        item(key = "updates_and_credits") {
            KalaMenuCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = KalaColors.RoseGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Updates & Help", style = MaterialTheme.typography.titleMedium)
                            Text("Kalā v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(
                        onClick = onCheckUpdates,
                        enabled = !isCheckingUpdate,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                        } else {
                            Text("Check Updates", fontSize = 11.sp, color = KalaColors.RoseGold)
                        }
                    }
                }

                HorizontalDivider(color = KalaColors.IndigoBorder.copy(alpha = 0.5f), thickness = 0.6.dp)

                Text("Created by ${AppUpdateChecker.CREATOR_NAME}", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory, fontWeight = FontWeight.SemiBold)
                Text("Open-source privacy-first lunar wellness & care companion.", style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppUpdateChecker.SUPPORT_EMAIL}")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "Kalā Feedback (v${BuildConfig.VERSION_NAME})")
                                }
                                context.startActivity(mail)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(15.dp), tint = KalaColors.RoseGold)
                        Spacer(Modifier.width(5.dp))
                        Text("Feedback", fontSize = 11.5.sp, color = KalaColors.RoseGold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.REPO_URL)))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("GitHub Repo", fontSize = 11.5.sp, color = KalaColors.LavenderMuted)
                    }
                }
                Text(
                    AppUpdateChecker.SUPPORT_EMAIL,
                    fontSize = 11.sp,
                    color = KalaColors.LavenderDim,
                    modifier = Modifier.clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Support Email", AppUpdateChecker.SUPPORT_EMAIL))
                        android.widget.Toast.makeText(context, "Copied ${AppUpdateChecker.SUPPORT_EMAIL}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorSheet(
    initial: ContextProfile,
    isAnalyzing: Boolean,
    onAnalyzeStory: (String, ContextProfile, (ContextProfile) -> Unit) -> Unit,
    onSave: (ContextProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(initial.mode) }
    var distance by remember { mutableStateOf(initial.distance) }
    var cycleLen by remember { mutableIntStateOf(initial.baselineCycleLength) }
    var customCycleLen by remember { mutableStateOf(false) }
    var bleedLen by remember { mutableIntStateOf(initial.baselineBleedLength) }
    var customBleedLen by remember { mutableStateOf(false) }
    var exactAge by remember { mutableIntStateOf(initial.exactAge.coerceIn(13, 60)) }
    var customAge by remember { mutableStateOf(false) }
    var weightText by remember { mutableStateOf(initial.weightKg.toInt().toString()) }
    var heightText by remember { mutableStateOf(initial.heightCm.toString()) }
    var lengthensStress by remember { mutableStateOf(initial.lengthensUnderStress) }
    var lifestyle by remember { mutableStateOf(initial.lifestyleNotes) }
    var comfort by remember { mutableStateOf(initial.comfortFoodsAndDrinks) }
    var habits by remember { mutableStateOf(initial.calmingHabits) }
    var avoid by remember { mutableStateOf(initial.thingsToAvoid) }
    var affection by remember { mutableStateOf(initial.preferredAffectionStyle) }
    var rawStory by remember { mutableStateOf(initial.rawContextStory) }
    var aiSummary by remember { mutableStateOf(initial.aiContextSummary) }

    val presetCity = MeeusLunarCalculator.curatedCities.firstOrNull { it.name == initial.cityName }
    var isCustomCity by remember { mutableStateOf(presetCity == null) }
    var cityName by remember { mutableStateOf(initial.cityName) }
    var latText by remember { mutableStateOf(initial.latitude.toString()) }
    var lonText by remember { mutableStateOf(initial.longitude.toString()) }
    var tzText by remember { mutableStateOf(initial.timeZoneOffsetHours.toString()) }

    val ageOptions = remember { (16..38).toList() }
    val cycleOptions = remember { (24..36).toList() }
    val bleedOptions = remember { (3..7).toList() }

    val parsedWeight = weightText.toFloatOrNull()?.coerceIn(32f, 130f) ?: initial.weightKg
    val goalCups = AdaptiveCyclePredictor.recommendedHydrationCups(parsedWeight)
    val goalMl = AdaptiveCyclePredictor.recommendedHydrationMl(parsedWeight)
    val ageRange = AdaptiveCyclePredictor.clinicalNormalRangeForAge(exactAge)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KalaSheetHeader(
                title = "Her Rhythm & World Profile",
                subtitle = "Age $exactAge FIGO range ${ageRange.first}–${ageRange.last}d • Hydration goal: $goalCups cups (~${String.format("%.1fL", goalMl / 1000f)})",
                onDismiss = onDismiss
            )

            KalaTextField(
                value = rawStory,
                onValueChange = { rawStory = it },
                label = "AI Context Story (exams, sleep, habits)",
                placeholder = "18 years old, 52 kg, preparing for exams, cycles stretch under stress...",
                singleLine = false,
                minLines = 3
            )

            OutlinedButton(
                onClick = {
                    val current = ContextProfile(
                        mode = mode,
                        distance = distance,
                        baselineCycleLength = cycleLen,
                        baselineBleedLength = bleedLen,
                        exactAge = exactAge,
                        weightKg = parsedWeight,
                        heightCm = heightText.toIntOrNull()?.coerceIn(130, 200) ?: initial.heightCm,
                        ageRange = exactAge.toString(),
                        lengthensUnderStress = lengthensStress,
                        lifestyleNotes = lifestyle,
                        comfortFoodsAndDrinks = comfort,
                        calmingHabits = habits,
                        thingsToAvoid = avoid,
                        preferredAffectionStyle = affection,
                        rawContextStory = rawStory,
                        aiContextSummary = aiSummary,
                        cityName = cityName,
                        latitude = latText.toDoubleOrNull() ?: initial.latitude,
                        longitude = lonText.toDoubleOrNull() ?: initial.longitude,
                        timeZoneOffsetHours = tzText.toDoubleOrNull() ?: initial.timeZoneOffsetHours
                    )
                    onAnalyzeStory(rawStory, current) { parsed ->
                        mode = parsed.mode
                        distance = parsed.distance
                        cycleLen = parsed.baselineCycleLength
                        bleedLen = parsed.baselineBleedLength
                        exactAge = parsed.exactAge
                        weightText = parsed.weightKg.toInt().toString()
                        heightText = parsed.heightCm.toString()
                        lengthensStress = parsed.lengthensUnderStress
                        lifestyle = parsed.lifestyleNotes
                        comfort = parsed.comfortFoodsAndDrinks
                        habits = parsed.calmingHabits
                        avoid = parsed.thingsToAvoid
                        affection = parsed.preferredAffectionStyle
                        aiSummary = parsed.aiContextSummary
                    }
                },
                enabled = rawStory.isNotBlank() && !isAnalyzing,
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze & Auto-Fill with AI", color = KalaColors.RoseGold)
            }

            if (aiSummary.isNotBlank()) {
                Text("Calibration: $aiSummary", style = MaterialTheme.typography.bodySmall, color = KalaColors.PhaseOvulatory)
            }

            KalaDropdownField(
                label = "Tracking Mode",
                selectedLabel = mode.label,
                options = AppMode.entries.map { it to it.label },
                isSelected = { it == mode },
                onSelect = { mode = it }
            )

            if (mode == AppMode.COMPANION) {
                KalaDropdownField(
                    label = "Presence & Distance",
                    selectedLabel = distance.label,
                    options = CompanionDistance.entries.map { it to it.label },
                    isSelected = { it == distance },
                    onSelect = { distance = it }
                )
            }

            KalaDropdownField(
                label = "Exact Age",
                selectedLabel = "$exactAge years",
                options = ageOptions.map { it to "$it years" },
                isSelected = { it == exactAge },
                onSelect = { customAge = false; exactAge = it },
                customOptionLabel = "Custom age...",
                isCustomSelected = customAge || exactAge !in ageOptions,
                onSelectCustom = { customAge = true }
            )
            if (customAge || exactAge !in ageOptions) {
                KalaTextField(
                    value = exactAge.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { exactAge = it.coerceIn(13, 60) } },
                    label = "Enter exact age (13–60)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    KalaTextField(
                        value = weightText,
                        onValueChange = { v -> if (v.length <= 5) weightText = v.filter { it.isDigit() || it == '.' } },
                        label = "Weight (kg)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    KalaTextField(
                        value = heightText,
                        onValueChange = { v -> if (v.length <= 3) heightText = v.filter(Char::isDigit) },
                        label = "Height (cm)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    KalaDropdownField(
                        label = "Cycle Length",
                        selectedLabel = "$cycleLen days",
                        options = cycleOptions.map { it to "$it days" },
                        isSelected = { it == cycleLen },
                        onSelect = { customCycleLen = false; cycleLen = it },
                        customOptionLabel = "Custom...",
                        isCustomSelected = customCycleLen || cycleLen !in cycleOptions,
                        onSelectCustom = { customCycleLen = true }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    KalaDropdownField(
                        label = "Bleed Length",
                        selectedLabel = "$bleedLen days",
                        options = bleedOptions.map { it to "$it days" },
                        isSelected = { it == bleedLen },
                        onSelect = { customBleedLen = false; bleedLen = it },
                        customOptionLabel = "Custom...",
                        isCustomSelected = customBleedLen || bleedLen !in bleedOptions,
                        onSelectCustom = { customBleedLen = true }
                    )
                }
            }

            if (customCycleLen || cycleLen !in cycleOptions) {
                KalaTextField(
                    value = cycleLen.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { cycleLen = it.coerceIn(21, 45) } },
                    label = "Custom baseline cycle length (21–45)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            if (customBleedLen || bleedLen !in bleedOptions) {
                KalaTextField(
                    value = bleedLen.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { bleedLen = it.coerceIn(2, 10) } },
                    label = "Custom bleed length (2–10)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cycles lengthen under high stress", style = MaterialTheme.typography.bodySmall)
                Switch(checked = lengthensStress, onCheckedChange = { lengthensStress = it })
            }

            KalaDropdownField(
                label = "Lunar City (Astronomical Tithi)",
                selectedLabel = if (isCustomCity) "$cityName (Custom)" else cityName,
                options = MeeusLunarCalculator.curatedCities.map { it to it.name },
                isSelected = { !isCustomCity && it.name == cityName },
                onSelect = { c ->
                    isCustomCity = false
                    cityName = c.name
                    latText = c.latitude.toString()
                    lonText = c.longitude.toString()
                    tzText = c.timeZoneOffsetHours.toString()
                },
                customOptionLabel = "Custom city & coordinates...",
                isCustomSelected = isCustomCity,
                onSelectCustom = { isCustomCity = true }
            )
            if (isCustomCity) {
                KalaTextField(value = cityName, onValueChange = { cityName = it }, label = "City Name")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        KalaTextField(value = latText, onValueChange = { latText = it }, label = "Lat", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        KalaTextField(value = lonText, onValueChange = { lonText = it }, label = "Lon", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        KalaTextField(value = tzText, onValueChange = { tzText = it }, label = "UTC+", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
            }

            KalaTextField(value = lifestyle, onValueChange = { lifestyle = it }, label = "Daily lifestyle & stressors")
            KalaTextField(value = comfort, onValueChange = { comfort = it }, label = "Favorite warm drinks / comfort foods")
            KalaTextField(value = habits, onValueChange = { habits = it }, label = "Calming habits")
            KalaTextField(value = avoid, onValueChange = { avoid = it }, label = "Things to avoid when stressed")
            KalaTextField(value = affection, onValueChange = { affection = it }, label = "Preferred affection style")

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(
                        ContextProfile(
                            mode = mode,
                            distance = distance,
                            baselineCycleLength = cycleLen,
                            baselineBleedLength = bleedLen,
                            exactAge = exactAge,
                            weightKg = parsedWeight,
                            heightCm = heightText.toIntOrNull()?.coerceIn(130, 200) ?: initial.heightCm,
                            ageRange = exactAge.toString(),
                            lengthensUnderStress = lengthensStress,
                            lifestyleNotes = lifestyle,
                            comfortFoodsAndDrinks = comfort,
                            calmingHabits = habits,
                            thingsToAvoid = avoid,
                            preferredAffectionStyle = affection,
                            rawContextStory = rawStory,
                            aiContextSummary = aiSummary,
                            cityName = cityName.ifBlank { "Bengaluru" },
                            latitude = latText.toDoubleOrNull() ?: initial.latitude,
                            longitude = lonText.toDoubleOrNull() ?: initial.longitude,
                            timeZoneOffsetHours = tzText.toDoubleOrNull() ?: initial.timeZoneOffsetHours
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Context Profile", color = KalaColors.OnAccent)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Non-negotiable, non-closable sequential onboarding overlay:
 * Step 1: AI Integration FIRST (with live model discovery & auto-404 upgrade)
 * Step 2: Mandatory Basics (Exact Age, Weight kg, Cycle Length, Bleed Length, Last Period Day 1)
 * Step 3: Mandatory Context Story + AI calibration + compact feature guide
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeGuideAndContextSheet(
    dashboard: KalaDashboardSnapshot,
    isMandatory: Boolean,
    isAnalyzing: Boolean,
    isFetchingModels: Boolean,
    liveModels: List<String>,
    testResult: String?,
    resolvedModelId: String?,
    onFetchModels: (AiProvider, String, String) -> Unit,
    onAutoSelectBestModel: (AiProvider, String, String) -> Unit = { _, _, _ -> },
    onTestConnection: (AiProvider, String, String, String) -> Unit,
    onSaveAiSettings: (Boolean, AiProvider, String, String, String, String, String) -> Unit,
    onAnalyzeStory: (String, ContextProfile, (ContextProfile) -> Unit) -> Unit,
    onComplete: (ContextProfile, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    // Block back button when mandatory onboarding hasn't been completed
    BackHandler(enabled = isMandatory) { }

    val context = LocalContext.current
    val s = dashboard.settings
    val initialProfile = dashboard.profile

    var step by remember { mutableIntStateOf(0) } // 0 = AI First, 1 = Mandatory Basics, 2 = Context Story

    // Step 0 — AI Integration state
    var aiProvider by remember { mutableStateOf(s.aiProvider) }
    var geminiKey by remember { mutableStateOf(s.geminiApiKey) }
    var openAiKey by remember { mutableStateOf(s.openAiApiKey) }
    var openRouterKey by remember { mutableStateOf(s.openRouterApiKey) }
    var modelId by remember { mutableStateOf(s.aiModelId.ifBlank { s.aiProvider.defaultModel }) }
    var customModelMode by remember { mutableStateOf(false) }
    var customBaseUrl by remember { mutableStateOf(s.customAiBaseUrl) }
    var aiConnected by remember { mutableStateOf(s.cloudAiEnabled) }

    LaunchedEffect(resolvedModelId) {
        if (!resolvedModelId.isNullOrBlank()) {
            modelId = resolvedModelId
            customModelMode = resolvedModelId !in (liveModels + aiProvider.presetModels)
            aiConnected = true
        }
    }

    // Step 1 — Mandatory Basics
    var selectedAge by remember { mutableStateOf(if (isMandatory) "" else initialProfile.exactAge.toString()) }
    var weightText by remember { mutableStateOf(if (isMandatory) "" else initialProfile.weightKg.toInt().toString()) }
    var heightText by remember { mutableStateOf(initialProfile.heightCm.toString()) }
    var cycleLenText by remember { mutableStateOf(if (isMandatory) "" else initialProfile.baselineCycleLength.toString()) }
    var bleedLenText by remember { mutableStateOf(if (isMandatory) "" else initialProfile.baselineBleedLength.toString()) }
    var lastPeriodEpochDay by remember {
        mutableStateOf<Long?>(
            if (isMandatory) null else dashboard.cycles.maxByOrNull { it.startEpochDay }?.startEpochDay
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val ageVal = selectedAge.toIntOrNull()
    val weightVal = weightText.toFloatOrNull()
    val heightVal = heightText.toIntOrNull()?.coerceIn(130, 200) ?: 160
    val cycleVal = cycleLenText.toIntOrNull()
    val bleedVal = bleedLenText.toIntOrNull()
    val weightValid = weightText.isBlank() || (weightVal != null && weightVal in 32f..130f)
    val basicsValid = (ageVal != null && ageVal in 13..60) &&
        weightValid &&
        (cycleVal != null && cycleVal in 21..45) &&
        (bleedVal != null && bleedVal in 2..10) &&
        lastPeriodEpochDay != null

    // Step 2 — Mandatory Context Story
    var mode by remember { mutableStateOf(initialProfile.mode) }
    var distance by remember { mutableStateOf(initialProfile.distance) }
    var cityName by remember { mutableStateOf(initialProfile.cityName) }
    var lat by remember { mutableStateOf(initialProfile.latitude) }
    var lon by remember { mutableStateOf(initialProfile.longitude) }
    var tz by remember { mutableStateOf(initialProfile.timeZoneOffsetHours) }
    var story by remember { mutableStateOf(initialProfile.rawContextStory) }
    var analyzedSummary by remember { mutableStateOf(initialProfile.aiContextSummary) }
    var workingProfile by remember { mutableStateOf(initialProfile) }
    val storyValid = story.trim().length >= 15

    if (showDatePicker) {
        val initialMs = (lastPeriodEpochDay ?: dashboard.todayEpochDay).let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        lastPeriodEpochDay = picked.coerceAtMost(dashboard.todayEpochDay)
                    }
                    showDatePicker = false
                }) { Text("Confirm Date", color = KalaColors.RoseGold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = KalaColors.LavenderMuted)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val activeKey = when (aiProvider) {
        AiProvider.GEMINI -> geminiKey
        AiProvider.OPENAI -> openAiKey
        AiProvider.OPENROUTER -> openRouterKey
    }
    val modelChoices = remember(aiProvider, liveModels) {
        (liveModels + aiProvider.presetModels).distinct()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KalaColors.ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Header (no close button if mandatory!)
            KalaSheetHeader(
                title = when (step) {
                    0 -> "Welcome to Kalā"
                    1 -> "Your Core Baseline"
                    else -> "Rhythm & Context"
                },
                subtitle = when (step) {
                    0 -> "Step 1 of 3 • Connect AI first so context analysis works properly"
                    1 -> "Step 2 of 3 • Age & cycle basics (weight & height optional)"
                    else -> "Step 3 of 3 • Tell Kalā your daily world & stress rhythm"
                },
                onDismiss = if (isMandatory) null else onDismiss
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Clean 3-segment progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("1. AI Engine", "2. Basics", "3. Context").forEachIndexed { idx, label ->
                    val done = idx < step
                    val active = idx == step
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> KalaColors.RoseGold
                                        done -> KalaColors.PhaseOvulatory
                                        else -> KalaColors.IndigoBorder
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            color = if (active) KalaColors.RoseGold else if (done) KalaColors.PhaseOvulatory else KalaColors.LavenderDim,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Scrollable step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        KalaMenuCard {
                            Text(
                                "Why connect AI first?",
                                style = MaterialTheme.typography.titleMedium,
                                color = KalaColors.RoseGold
                            )
                            Text(
                                "Linking your free Google Gemini or OpenAI API key powers real context understanding, science-backed daily forecasts, natural-language logging, and bespoke Cycle Summary analysis. Keys stay strictly on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.StarlightIvory
                            )
                        }

                        KalaDropdownField(
                            label = "AI Provider",
                            selectedLabel = aiProvider.displayName,
                            options = AiProvider.entries.map { it to it.displayName },
                            isSelected = { it == aiProvider },
                            onSelect = { p ->
                                aiProvider = p
                                modelId = p.defaultModel
                                customModelMode = false
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                val url = when (aiProvider) {
                                    AiProvider.GEMINI -> "https://aistudio.google.com/apikey"
                                    AiProvider.OPENAI -> "https://platform.openai.com/api-keys"
                                    AiProvider.OPENROUTER -> "https://openrouter.ai/keys"
                                }
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (aiProvider) {
                                    AiProvider.GEMINI -> "Get Free Gemini API Key (Google AI Studio)"
                                    AiProvider.OPENAI -> "Get OpenAI (ChatGPT) API Key"
                                    AiProvider.OPENROUTER -> "Get OpenRouter API Key"
                                },
                                color = KalaColors.RoseGold
                            )
                        }

                        KalaTextField(
                            value = activeKey,
                            onValueChange = { v ->
                                val clean = v.filterNot(Char::isWhitespace)
                                when (aiProvider) {
                                    AiProvider.GEMINI -> geminiKey = clean
                                    AiProvider.OPENAI -> openAiKey = clean
                                    AiProvider.OPENROUTER -> openRouterKey = clean
                                }
                            },
                            label = "${aiProvider.displayName} API Key",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                autoCorrectEnabled = false
                            ),
                            visualTransformation = PasswordVisualTransformation()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                KalaDropdownField(
                                    label = "Model (Live-Ready)",
                                    selectedLabel = if (customModelMode) "Custom: $modelId" else modelId,
                                    options = modelChoices.map { it to it },
                                    isSelected = { !customModelMode && it == modelId },
                                    onSelect = { customModelMode = false; modelId = it },
                                    customOptionLabel = "Custom Model ID...",
                                    isCustomSelected = customModelMode,
                                    onSelectCustom = { customModelMode = true }
                                )
                            }
                            OutlinedButton(
                                onClick = { onFetchModels(aiProvider, activeKey, customBaseUrl) },
                                enabled = activeKey.isNotBlank() && !isFetchingModels,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                if (isFetchingModels) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Fetch Live Models", tint = KalaColors.RoseGold, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (customModelMode) {
                            KalaTextField(
                                value = modelId,
                                onValueChange = { modelId = it },
                                label = "Custom Model ID"
                            )
                        }

                        if (aiProvider != AiProvider.GEMINI) {
                            KalaTextField(
                                value = customBaseUrl,
                                onValueChange = { customBaseUrl = it },
                                label = "Custom Base URL (optional)",
                                placeholder = "Leave blank for official endpoint"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAutoSelectBestModel(aiProvider, activeKey, customBaseUrl) },
                                enabled = activeKey.isNotBlank() && !isFetchingModels,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val autoTint = if (activeKey.isNotBlank()) KalaColors.RoseGold else KalaColors.LavenderDim
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = autoTint, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Best Model", color = autoTint, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onTestConnection(aiProvider, activeKey, modelId, customBaseUrl) },
                                enabled = activeKey.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val testTint = if (activeKey.isNotBlank()) KalaColors.PhaseOvulatory else KalaColors.LavenderDim
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = testTint, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Test", color = testTint, maxLines = 1)
                            }
                        }

                        testResult?.let { msg ->
                            val ok = msg.startsWith("✓")
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background((if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual).copy(alpha = 0.14f))
                                    .border(0.7.dp, (if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual
                                )
                            }
                        }
                    }

                    1 -> {
                        KalaMenuCard {
                            Text("Required for clinical accuracy", style = MaterialTheme.typography.titleMedium, color = KalaColors.RoseGold)
                            Text(
                                "FIGO normal ranges shift by age, hydration targets scale with body mass (~33 mL/kg), and last Day 1 anchors your live hormone curve.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                KalaTextField(
                                    value = selectedAge,
                                    onValueChange = { v -> if (v.length <= 2) selectedAge = v.filter(Char::isDigit) },
                                    label = "Exact Age *",
                                    placeholder = "e.g. 18",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                KalaTextField(
                                    value = weightText,
                                    onValueChange = { v -> if (v.length <= 5) weightText = v.filter { it.isDigit() || it == '.' } },
                                    label = "Weight (kg) *",
                                    placeholder = "e.g. 52",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                )
                            }
                        }

                        KalaTextField(
                            value = heightText,
                            onValueChange = { v -> if (v.length <= 3) heightText = v.filter(Char::isDigit) },
                            label = "Height (cm, optional)",
                            placeholder = "e.g. 160",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                KalaTextField(
                                    value = cycleLenText,
                                    onValueChange = { v -> if (v.length <= 2) cycleLenText = v.filter(Char::isDigit) },
                                    label = "Cycle Length (days) *",
                                    placeholder = "21–45",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                KalaTextField(
                                    value = bleedLenText,
                                    onValueChange = { v -> if (v.length <= 2) bleedLenText = v.filter(Char::isDigit) },
                                    label = "Bleed Length (days) *",
                                    placeholder = "2–10",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        }

                        // Last Period Day 1 Picker
                        val lastDateFmt = remember { DateTimeFormatter.ofPattern("EEE, dd MMM yyyy") }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.IndigoCard)
                                .border(
                                    0.9.dp,
                                    if (lastPeriodEpochDay != null) KalaColors.PhaseOvulatory else KalaColors.IndigoBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Last Period Day 1 *", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = lastPeriodEpochDay?.let { LocalDate.ofEpochDay(it).format(lastDateFmt) }
                                            ?: "Tap to select exact start date",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (lastPeriodEpochDay != null) KalaColors.StarlightIvory else KalaColors.LavenderMuted
                                    )
                                }
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Live Calibration Preview
                        if (ageVal != null && weightVal != null) {
                            val r = AdaptiveCyclePredictor.clinicalNormalRangeForAge(ageVal)
                            val wCups = AdaptiveCyclePredictor.recommendedHydrationCups(weightVal)
                            val wMl = AdaptiveCyclePredictor.recommendedHydrationMl(weightVal)
                            Text(
                                text = "Preview: Age $ageVal FIGO range ${r.first}–${r.last} days • Daily fluid goal ~$wCups cups (${String.format("%.1f L", wMl / 1000f)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.PhaseOvulatory
                            )
                        }
                    }

                    else -> {
                        Text(
                            "Tell Kalā about daily life, study/work load, sleep rhythm, and favorite comforts (minimum 15 characters):",
                            style = MaterialTheme.typography.bodySmall
                        )

                        KalaTextField(
                            value = story,
                            onValueChange = { story = it },
                            label = "Context Story *",
                            placeholder = "Preparing for competitive exams, long study hours, cycles stretch under stress, loves ginger tea...",
                            singleLine = false,
                            minLines = 3
                        )

                        Text("Quick example templates:", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                        ContextProfileAnalyzer.examples.forEach { ex ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KalaColors.IndigoCard)
                                    .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                    .clickable { story = ex.prompt }
                                    .padding(10.dp)
                            ) {
                                Text(ex.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(ex.prompt, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                KalaDropdownField(
                                    label = "Mode",
                                    selectedLabel = mode.label,
                                    options = AppMode.entries.map { it to it.label },
                                    isSelected = { it == mode },
                                    onSelect = { mode = it }
                                )
                            }
                            if (mode == AppMode.COMPANION) {
                                Box(modifier = Modifier.weight(1f)) {
                                    KalaDropdownField(
                                        label = "Distance",
                                        selectedLabel = if (distance == CompanionDistance.IN_PERSON) "In-Person" else "Long-Dist",
                                        options = CompanionDistance.entries.map { it to it.label },
                                        isSelected = { it == distance },
                                        onSelect = { distance = it }
                                    )
                                }
                            }
                        }

                        KalaDropdownField(
                            label = "Lunar City (Tithi Math)",
                            selectedLabel = cityName,
                            options = MeeusLunarCalculator.curatedCities.map { it to it.name },
                            isSelected = { it.name == cityName },
                            onSelect = { c ->
                                cityName = c.name
                                lat = c.latitude
                                lon = c.longitude
                                tz = c.timeZoneOffsetHours
                            }
                        )

                        Button(
                            onClick = {
                                val base = workingProfile.copy(
                                    mode = mode,
                                    distance = distance,
                                    exactAge = ageVal ?: workingProfile.exactAge,
                                    weightKg = weightVal ?: workingProfile.weightKg,
                                    heightCm = heightVal,
                                    baselineCycleLength = cycleVal ?: workingProfile.baselineCycleLength,
                                    baselineBleedLength = bleedVal ?: workingProfile.baselineBleedLength,
                                    cityName = cityName,
                                    latitude = lat,
                                    longitude = lon,
                                    timeZoneOffsetHours = tz
                                )
                                onAnalyzeStory(story, base) { parsed ->
                                    workingProfile = parsed
                                    analyzedSummary = parsed.aiContextSummary
                                }
                            },
                            enabled = storyValid && !isAnalyzing,
                            colors = ButtonDefaults.buttonColors(containerColor = KalaColors.IndigoElevated),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyze Context with AI", color = KalaColors.RoseGold)
                        }

                        if (analyzedSummary.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KalaColors.PhaseOvulatory.copy(alpha = 0.12f))
                                    .border(0.7.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                            ) {
                                Text("AI Calibration Ready", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(analyzedSummary, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("What's inside Kalā:", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                        val guideItems = listOf(
                            "Unified Time-Travel Hormone Slider" to "Scrub past, today, and future dates directly on Home to update every forecast & gesture.",
                            "Smart Top AI Dock" to "Ask anything or report logs—simple symptoms auto-lodge with instant 1-tap Undo.",
                            "AI Editorial Share Studio" to "Soft Pastel Dawn & Cosmic Velvet 9:16 PNG cards and A4 PDF briefs."
                        )
                        guideItems.forEach { (t, d) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text("• $t: ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = KalaColors.RoseGold)
                                Text(d, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Pinned Navigation Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Back", color = KalaColors.LavenderMuted)
                        }
                    }
                    val navBtnColors = ButtonDefaults.buttonColors(
                        containerColor = KalaColors.RoseGold,
                        contentColor = KalaColors.OnAccent,
                        disabledContainerColor = KalaColors.IndigoCard,
                        disabledContentColor = KalaColors.LavenderDim
                    )
                    when (step) {
                        0 -> Button(
                            onClick = {
                                val hasKey = activeKey.isNotBlank()
                                if (hasKey) {
                                    onSaveAiSettings(true, aiProvider, geminiKey, openAiKey, openRouterKey, modelId, customBaseUrl)
                                    aiConnected = true
                                }
                                step = 1
                            },
                            enabled = activeKey.isNotBlank() || aiConnected,
                            colors = navBtnColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save AI & Next: Basics")
                        }

                        1 -> Button(
                            onClick = { step = 2 },
                            enabled = basicsValid,
                            colors = navBtnColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next: Context Story")
                        }

                        else -> Button(
                            onClick = {
                                val base = workingProfile.copy(
                                    mode = mode,
                                    distance = distance,
                                    exactAge = (ageVal ?: initialProfile.exactAge).coerceIn(13, 60),
                                    weightKg = (weightVal ?: initialProfile.weightKg).coerceIn(32f, 130f),
                                    heightCm = heightVal,
                                    ageRange = (ageVal ?: initialProfile.exactAge).toString(),
                                    baselineCycleLength = (cycleVal ?: initialProfile.baselineCycleLength).coerceIn(21, 45),
                                    baselineBleedLength = (bleedVal ?: initialProfile.baselineBleedLength).coerceIn(2, 10),
                                    cityName = cityName,
                                    latitude = lat,
                                    longitude = lon,
                                    timeZoneOffsetHours = tz
                                )
                                val finalProfile = if (story.trim() != workingProfile.rawContextStory.trim() || workingProfile.aiContextSummary.isBlank()) {
                                    ContextProfileAnalyzer.analyzeLocally(story, base)
                                } else base
                                onComplete(finalProfile, lastPeriodEpochDay)
                            },
                            enabled = storyValid && (basicsValid || !isMandatory),
                            colors = navBtnColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save & Enter Kalā")
                        }
                    }
                }
                if (step == 0 && activeKey.isBlank()) {
                    Text(
                        text = "No API key right now? Use Local Offline Engine →",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable { step = 1 }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckInMessagesSheet(
    wisdom: DailyWisdomBundle,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val messages = listOf(
        wisdom.checkInTone1 to wisdom.checkInMsg1,
        wisdom.checkInTone2 to wisdom.checkInMsg2,
        wisdom.checkInTone3 to wisdom.checkInMsg3
    ).filter { it.second.isNotBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KalaSheetHeader(
                title = "Gentle Check-In Messages",
                subtitle = "Phase- & context-tailored low-pressure texts ready to copy or send.",
                onDismiss = onDismiss
            )

            messages.forEach { (tone, msg) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(KalaColors.IndigoCard)
                        .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(tone, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = KalaColors.StarlightIvory)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Kala Check-In", msg))
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", color = KalaColors.StarlightIvory)
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Send Check-In"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = KalaColors.OnAccent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send", color = KalaColors.OnAccent)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSetupWizardSheet(
    dashboard: KalaDashboardSnapshot,
    testResult: String?,
    resolvedModelId: String?,
    isFetchingModels: Boolean,
    liveModels: List<String>,
    onFetchModels: (AiProvider, String, String) -> Unit,
    onAutoSelectBestModel: (AiProvider, String, String) -> Unit = { _, _, _ -> },
    onTestConnection: (AiProvider, String, String, String) -> Unit,
    onSave: (Boolean, AiProvider, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val s = dashboard.settings

    var enabled by remember { mutableStateOf(s.cloudAiEnabled) }
    var provider by remember { mutableStateOf(s.aiProvider) }
    var geminiKey by remember { mutableStateOf(s.geminiApiKey) }
    var openAiKey by remember { mutableStateOf(s.openAiApiKey) }
    var openRouterKey by remember { mutableStateOf(s.openRouterApiKey) }
    var modelId by remember { mutableStateOf(s.aiModelId) }
    var customModelMode by remember { mutableStateOf(s.aiModelId !in s.aiProvider.presetModels) }
    var customBaseUrl by remember { mutableStateOf(s.customAiBaseUrl) }

    val modelChoices = remember(provider, liveModels) {
        (liveModels + provider.presetModels).distinct()
    }

    LaunchedEffect(resolvedModelId) {
        if (!resolvedModelId.isNullOrBlank()) {
            modelId = resolvedModelId
            customModelMode = resolvedModelId !in modelChoices
        }
    }

    val activeKey = when (provider) {
        AiProvider.GEMINI -> geminiKey
        AiProvider.OPENAI -> openAiKey
        AiProvider.OPENROUTER -> openRouterKey
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KalaSheetHeader(
                title = "AI Backend Setup (BYOK)",
                subtitle = "Connect Gemini 3.5 Flash-Lite, OpenAI GPT-6 Luna, or OpenRouter with live model discovery.",
                onDismiss = onDismiss
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Cloud AI Assistant", style = MaterialTheme.typography.titleMedium)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            KalaDropdownField(
                label = "Step 1 — Choose AI Provider",
                selectedLabel = provider.displayName,
                options = AiProvider.entries.map { it to it.displayName },
                isSelected = { it == provider },
                onSelect = { p ->
                    provider = p
                    modelId = p.defaultModel
                    customModelMode = false
                }
            )

            OutlinedButton(
                onClick = {
                    val url = when (provider) {
                        AiProvider.GEMINI -> "https://aistudio.google.com/apikey"
                        AiProvider.OPENAI -> "https://platform.openai.com/api-keys"
                        AiProvider.OPENROUTER -> "https://openrouter.ai/keys"
                    }
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                val btnText = when (provider) {
                    AiProvider.GEMINI -> "Get Free Gemini Key (Google AI Studio)"
                    AiProvider.OPENAI -> "Get ChatGPT / OpenAI API Key"
                    AiProvider.OPENROUTER -> "Get OpenRouter API Key"
                }
                Text(btnText, color = KalaColors.RoseGold)
            }

            KalaTextField(
                value = activeKey,
                onValueChange = { v ->
                    val clean = v.filterNot(Char::isWhitespace)
                    when (provider) {
                        AiProvider.GEMINI -> geminiKey = clean
                        AiProvider.OPENAI -> openAiKey = clean
                        AiProvider.OPENROUTER -> openRouterKey = clean
                    }
                    if (clean.isNotBlank()) enabled = true
                },
                label = "Step 2 — ${provider.displayName} API Key",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false
                ),
                visualTransformation = PasswordVisualTransformation()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    KalaDropdownField(
                        label = "Model Selection (Auto-Updates on 404)",
                        selectedLabel = if (customModelMode) "Custom: $modelId" else modelId,
                        options = modelChoices.map { it to it },
                        isSelected = { !customModelMode && it == modelId },
                        onSelect = {
                            customModelMode = false
                            modelId = it
                        },
                        customOptionLabel = "Custom Model ID...",
                        isCustomSelected = customModelMode,
                        onSelectCustom = { customModelMode = true }
                    )
                }
                OutlinedButton(
                    onClick = { onFetchModels(provider, activeKey, customBaseUrl) },
                    enabled = activeKey.isNotBlank() && !isFetchingModels,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    if (isFetchingModels) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Fetch Live Models", tint = KalaColors.RoseGold, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (customModelMode) {
                KalaTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = "Custom Model ID"
                )
            }

            if (provider != AiProvider.GEMINI) {
                KalaTextField(
                    value = customBaseUrl,
                    onValueChange = { customBaseUrl = it },
                    label = "Custom Base URL (optional OpenAI-compatible endpoint)",
                    placeholder = "Leave blank for official ${provider.displayName}"
                )
            }

            // Step 3 — Auto-Select Best Model + Test Connection + Compact Status Pill
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onAutoSelectBestModel(provider, activeKey, customBaseUrl) },
                        enabled = activeKey.isNotBlank() && !isFetchingModels,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val autoTint = if (activeKey.isNotBlank()) KalaColors.RoseGold else KalaColors.LavenderDim
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = autoTint, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Best Model", color = autoTint, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onTestConnection(provider, activeKey, modelId, customBaseUrl) },
                        enabled = activeKey.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Test Connection", color = if (activeKey.isNotBlank()) KalaColors.PhaseOvulatory else KalaColors.LavenderDim, maxLines = 1)
                    }
                }
                if (testResult != null) {
                    val ok = testResult.startsWith("✓")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background((if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual).copy(alpha = 0.14f))
                            .border(0.7.dp, (if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = testResult,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(enabled, provider, geminiKey, openAiKey, openRouterKey, modelId, customBaseUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save AI Configuration", color = KalaColors.OnAccent)
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
fun DoctorBriefDialog(
    briefText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KalaColors.VelvetSurface,
        titleContentColor = KalaColors.StarlightIvory,
        textContentColor = KalaColors.StarlightIvory,
        title = { Text("Doctor Visit Brief") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(briefText, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Kala Doctor Brief", briefText))
                onDismiss()
            }) {
                Text("Copy Brief", color = KalaColors.RoseGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KalaColors.LavenderMuted)
            }
        }
    )
}

@Composable
fun LockGateScreen(
    hasBiometric: Boolean,
    hasPin: Boolean,
    onTriggerBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KalaColors.ObsidianBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = KalaColors.RoseGold,
                modifier = Modifier.size(44.dp)
            )
            Text("Kalā is Locked", style = MaterialTheme.typography.headlineSmall)

            if (hasPin) {
                KalaTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all(Char::isDigit)) {
                            pin = it
                            errorMsg = null
                        }
                    },
                    label = "Enter 4-digit PIN",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation()
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = KalaColors.PhaseMenstrual) }
                Button(
                    onClick = {
                        if (!onVerifyPin(pin)) errorMsg = "Incorrect PIN"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Unlock", color = KalaColors.OnAccent)
                }
            }

            if (hasBiometric) {
                OutlinedButton(onClick = onTriggerBiometric, shape = RoundedCornerShape(14.dp)) {
                    Text("Use Biometrics", color = KalaColors.RoseGold)
                }
            }
        }
    }
}
