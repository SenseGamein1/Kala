package com.kala.lunar.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.preferences.AppIconStyle
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.ai.ContextProfileAnalyzer
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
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
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class NotificationStyleMode(val label: String) {
    POETIC("Poetic Lunar Phrasing"),
    STANDARD("Standard Cycle & Tithi"),
    CUSTOM("Custom Reminder Text")
}

@Composable
fun SettingsScreen(
    dashboard: KalaDashboardSnapshot,
    onOpenProfileSheet: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAiWizard: () -> Unit,
    onSwitchAppIconStyle: (AppIconStyle) -> Unit,
    onUpdateNotifications: (Boolean, Boolean, String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onBackupDriveNow: () -> Unit,
    onRestoreDriveNow: () -> Unit,
    onToggleDriveWifiOnly: (Boolean) -> Unit,
    onExportSaf: () -> Unit,
    onImportSaf: () -> Unit
) {
    val settings = dashboard.settings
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
                    text = "Backup, AI & Appearance",
                    fontFamily = FontFamily.Serif,
                    fontSize = 24.sp,
                    color = KalaColors.StarlightIvory
                )
                Text("Consistent cosmic controls, AI backend & encrypted sync.", style = MaterialTheme.typography.bodySmall)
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
                            "${dashboard.profile.mode.label} • Age ${dashboard.profile.exactAge} • ${dashboard.profile.cityName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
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
                        Text("AI Engine (Gemini / ChatGPT / OpenRouter)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (settings.cloudAiEnabled) "${settings.aiProvider.displayName} • ${settings.aiModelId}"
                            else "100% Offline Local Engine (tap to add Gemini or ChatGPT key)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("Setup", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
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
                        Text("Feature Tour & AI Context Setup", style = MaterialTheme.typography.titleMedium)
                        Text("View every feature guide & context examples", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Open", style = MaterialTheme.typography.labelMedium, color = KalaColors.LavenderMuted)
                }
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
                        Text("Backup to Drive", color = KalaColors.ObsidianBg)
                    }
                    OutlinedButton(
                        onClick = onRestoreDriveNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Drive", color = KalaColors.StarlightIvory)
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
            }
        }

        // App Appearance & Home Icon Dropdown
        item(key = "app_appearance_icons") {
            KalaMenuCard {
                Text("App Appearance & Home Icon", style = MaterialTheme.typography.titleMedium)
                Text("Personalize how Kalā's icon and title appear on your phone's launcher.", style = MaterialTheme.typography.bodySmall)
                KalaDropdownField(
                    label = "Launcher Icon & Title",
                    selectedLabel = "${settings.activeIconStyle.title} — ${settings.activeIconStyle.subtitle}",
                    options = AppIconStyle.entries.map { it to "${it.title} (${it.subtitle})" },
                    isSelected = { it == settings.activeIconStyle },
                    onSelect = onSwitchAppIconStyle
                )
            }
        }

        // Poetic Notification Engine with Dropdown + Custom option
        item(key = "stealth_notifications") {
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
                        Text(if (pinInput.isEmpty() && settings.pinHash.isNotBlank()) "Clear" else "Save", color = KalaColors.ObsidianBg)
                    }
                }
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
                subtitle = "Describe life context naturally or choose structured options below.",
                onDismiss = onDismiss
            )

            KalaTextField(
                value = rawStory,
                onValueChange = { rawStory = it },
                label = "AI Context Story (e.g. NEET prep, sleep, habits)",
                placeholder = "She is 20, preparing for NEET UG, cycles stretch under stress...",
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
                Text("Analyze & Auto-Fill Profile with AI", color = KalaColors.RoseGold)
            }

            if (aiSummary.isNotBlank()) {
                Text("AI Calibration: $aiSummary", style = MaterialTheme.typography.bodySmall, color = KalaColors.PhaseOvulatory)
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

            // Exact Age dropdown + Custom option
            KalaDropdownField(
                label = "Exact Age",
                selectedLabel = "$exactAge years",
                options = ageOptions.map { it to "$it years" },
                isSelected = { it == exactAge },
                onSelect = {
                    customAge = false
                    exactAge = it
                },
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

            // Lunar City Dropdown + Custom Coordinates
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
                Text("Save Context Profile", color = KalaColors.ObsidianBg)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeGuideAndContextSheet(
    initialProfile: ContextProfile,
    isAnalyzing: Boolean,
    onAnalyzeStory: (String, ContextProfile, (ContextProfile) -> Unit) -> Unit,
    onOpenAiWizard: () -> Unit,
    onComplete: (ContextProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableIntStateOf(0) }
    var story by remember { mutableStateOf(initialProfile.rawContextStory) }
    var workingProfile by remember { mutableStateOf(initialProfile) }

    val features = remember {
        listOf(
            "Top AI Command Dock & Full Chat" to "Powered by Gemini or ChatGPT (or offline engine). Tell Kalā anything ('Cramps yesterday, bleeding started tonight', 'Push prediction +3d due to exam stress', 'Update profile') or ask open-ended questions.",
            "See Into the Future (Home Horizon)" to "Select +3d, +7d, +14d, Next Tide, or pick any date right on Home to preview her predicted cycle phase, Moon Tithi, emotional/physical state, and thoughtful plans.",
            "Companion Forecast & Daily AI Wisdom" to "Tailored In-Person or Long-Distance gestures, 1-tap Check-In texts, quick hydration counter, and daily AI tips, cycle science facts & life insights.",
            "Cosmic Lunar Calendar" to "Single-canvas 60fps calendar with moon phases, Bleed/Fertile/Logged filters, month jump pills, future date previews, and 1-tap Day 1 vs Pre-Bleed classification.",
            "Hormone Spline & Clinical Brief" to "Scrub Estrogen, Progesterone, and LH curves, track stress shifts, manage cycle history, and generate a 1-tap Doctor Visit Brief.",
            "Appearance, Share Studio & Backup" to "Customize home icon & title, enable poetic notifications, lock with PIN/Biometrics, export 9:16 PNG or A4 PDF cards, and sync lossless .md backups."
        )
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
                .fillMaxHeight(0.9f)
                .padding(horizontal = 20.dp)
        ) {
            KalaSheetHeader(
                title = "Welcome to Kalā",
                subtitle = "Feature guide & AI context calibration",
                onDismiss = onDismiss
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = step == 0, onClick = { step = 0 }, label = { Text("1. Feature Guide") })
                FilterChip(selected = step == 1, onClick = { step = 1 }, label = { Text("2. AI Context & Age") })
            }
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step == 0) {
                    features.forEach { (title, desc) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.IndigoCard)
                                .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = KalaColors.RoseGold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                        }
                    }
                } else {
                    Text(
                        "Tell Kalā about her lifestyle, exam prep, exact age, and comforts so AI predictions & daily care adapt automatically:",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted
                    )

                    KalaTextField(
                        value = story,
                        onValueChange = { story = it },
                        label = "Context Story (e.g. NEET prep, age, habits)",
                        placeholder = "She is 20, preparing for NEET UG, long study hours...",
                        singleLine = false,
                        minLines = 3
                    )

                    Text("Tap an Example Context to load:", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                    ContextProfileAnalyzer.examples.forEach { ex ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(KalaColors.IndigoCard)
                                .border(0.6.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                .clickable { story = ex.prompt }
                                .padding(10.dp)
                        ) {
                            Text(ex.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(ex.prompt, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
                        }
                    }

                    KalaDropdownField(
                        label = "Exact Age",
                        selectedLabel = "${workingProfile.exactAge} years",
                        options = (16..38).map { it to "$it years" },
                        isSelected = { it == workingProfile.exactAge },
                        onSelect = { workingProfile = workingProfile.copy(exactAge = it, ageRange = it.toString()) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onAnalyzeStory(story, workingProfile) { parsed ->
                                    workingProfile = parsed
                                }
                            },
                            enabled = story.isNotBlank() && !isAnalyzing,
                            colors = ButtonDefaults.buttonColors(containerColor = KalaColors.IndigoElevated),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                            } else {
                                Text("Analyze Context with AI", color = KalaColors.RoseGold)
                            }
                        }
                        OutlinedButton(onClick = onOpenAiWizard, shape = RoundedCornerShape(14.dp)) {
                            Text("AI Key", color = KalaColors.PhaseOvulatory)
                        }
                    }

                    if (workingProfile.aiContextSummary.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.PhaseOvulatory.copy(alpha = 0.12f))
                                .border(0.7.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text("Analyzed Profile Calibration", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Age ${workingProfile.exactAge} • ${workingProfile.mode.label} (${workingProfile.distance.label})\n" +
                                    "Lifestyle: ${workingProfile.lifestyleNotes}\n" +
                                    "Comfort: ${workingProfile.comfortFoodsAndDrinks}\n" +
                                    "Impact: ${workingProfile.aiContextSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.StarlightIvory
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step == 0) {
                    Button(
                        onClick = { step = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next: Set Up AI Context", color = KalaColors.ObsidianBg)
                    }
                } else {
                    Button(
                        onClick = {
                            val finalProfile = if (story.isNotBlank() && workingProfile.rawContextStory != story) {
                                ContextProfileAnalyzer.analyzeLocally(story, workingProfile)
                            } else workingProfile
                            onComplete(finalProfile)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save & Enter Kalā", color = KalaColors.ObsidianBg)
                    }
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
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = KalaColors.ObsidianBg, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send", color = KalaColors.ObsidianBg)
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
                subtitle = "Connect Gemini, ChatGPT (OpenAI), or OpenRouter for full-app AI control & open-ended chat.",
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

            // Provider Dropdown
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

            // API Key Input
            val activeKey = when (provider) {
                AiProvider.GEMINI -> geminiKey
                AiProvider.OPENAI -> openAiKey
                AiProvider.OPENROUTER -> openRouterKey
            }
            KalaTextField(
                value = activeKey,
                onValueChange = { v ->
                    when (provider) {
                        AiProvider.GEMINI -> geminiKey = v
                        AiProvider.OPENAI -> openAiKey = v
                        AiProvider.OPENROUTER -> openRouterKey = v
                    }
                    if (v.isNotBlank()) enabled = true
                },
                label = "Step 2 — ${provider.displayName} API Key",
                visualTransformation = PasswordVisualTransformation()
            )

            // Model Preset Dropdown + Custom Model option
            KalaDropdownField(
                label = "Model Selection",
                selectedLabel = if (customModelMode) "Custom: $modelId" else modelId,
                options = provider.presetModels.map { it to it },
                isSelected = { !customModelMode && it == modelId },
                onSelect = {
                    customModelMode = false
                    modelId = it
                },
                customOptionLabel = "Custom Model ID...",
                isCustomSelected = customModelMode,
                onSelectCustom = { customModelMode = true }
            )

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

            // Step 3 — Test Connection
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onTestConnection(provider, activeKey, modelId, customBaseUrl) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Test Connection", color = KalaColors.PhaseOvulatory)
                }
                if (testResult != null) {
                    Text(
                        text = testResult,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (testResult.startsWith("✓")) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Button(
                onClick = { onSave(enabled, provider, geminiKey, openAiKey, openRouterKey, modelId, customBaseUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save AI Configuration", color = KalaColors.ObsidianBg)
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
                    Text("Unlock", color = KalaColors.ObsidianBg)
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
