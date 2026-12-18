package com.kala.lunar.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.HelpOutline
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.kala.lunar.ui.theme.KalaColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
                Text("Privacy-first controls, encrypted sync & context tuning.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Context Profile, Guide & BYOK AI
        item(key = "context_and_ai") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAiWizard),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.PhaseOvulatory)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hybrid Cloud AI (Optional BYOK)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (settings.cloudAiEnabled) "${settings.aiProvider.displayName} • ${settings.aiModelId}"
                                else "100% Offline Local Engine active (tap to connect Gemini Free Tier)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("Setup", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
                    }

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
        }

        // Google Drive Auto-Backup + Local SAF
        item(key = "backup_section") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        OutlinedButton(
                            onClick = onExportSaf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export .md", color = KalaColors.LavenderMuted)
                        }
                        OutlinedButton(
                            onClick = onImportSaf,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Import .md", color = KalaColors.LavenderMuted)
                        }
                    }
                }
            }
        }

        // App Appearance & Home Icon Switcher
        item(key = "app_appearance_icons") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Appearance & Home Icon", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Personalize how Kalā's icon and title appear on your phone's launcher.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconStyle.entries.forEach { style ->
                            val selected = settings.activeIconStyle == style
                            Column(
                                modifier = Modifier
                                    .width(102.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) KalaColors.IndigoElevated else KalaColors.VelvetSurface)
                                    .border(
                                        1.dp,
                                        if (selected) KalaColors.RoseGold else KalaColors.IndigoBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSwitchAppIconStyle(style) }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(KalaColors.ObsidianBg)
                                        .border(1.dp, if (selected) KalaColors.RoseGold else KalaColors.LavenderDim, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(style.title.take(1), fontWeight = FontWeight.Bold, color = KalaColors.RoseGold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(style.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.StarlightIvory)
                                Text(style.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Poetic Notification Engine
        item(key = "stealth_notifications") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.VelvetSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            onCheckedChange = { onUpdateNotifications(it, settings.ultraDiscreetNotifications, customNotifText) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Poetic Lunar Phrasing", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
                            Text("e.g. \"Lunar rhythm shifted to Waxing Phase\"", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.ultraDiscreetNotifications,
                            onCheckedChange = { onUpdateNotifications(settings.notificationsEnabled, it, customNotifText) }
                        )
                    }
                    OutlinedTextField(
                        value = customNotifText,
                        onValueChange = { customNotifText = it },
                        label = { Text("Custom reminder text (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onUpdateNotifications(settings.notificationsEnabled, settings.ultraDiscreetNotifications, customNotifText) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Notification Wording", color = KalaColors.RoseGold)
                    }
                }
            }
        }

        // Security Suite
        item(key = "security_suite") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                            label = { Text(if (settings.pinHash.isBlank()) "Set 4-digit PIN" else "Update 4-digit PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var bleedLen by remember { mutableIntStateOf(initial.baselineBleedLength) }
    var exactAge by remember { mutableIntStateOf(initial.exactAge.coerceIn(13, 60)) }
    var lengthensStress by remember { mutableStateOf(initial.lengthensUnderStress) }
    var lifestyle by remember { mutableStateOf(initial.lifestyleNotes) }
    var comfort by remember { mutableStateOf(initial.comfortFoodsAndDrinks) }
    var habits by remember { mutableStateOf(initial.calmingHabits) }
    var avoid by remember { mutableStateOf(initial.thingsToAvoid) }
    var affection by remember { mutableStateOf(initial.preferredAffectionStyle) }
    var rawStory by remember { mutableStateOf(initial.rawContextStory) }
    var aiSummary by remember { mutableStateOf(initial.aiContextSummary) }
    var selectedCity by remember {
        mutableStateOf(
            MeeusLunarCalculator.curatedCities.firstOrNull { it.name == initial.cityName }
                ?: MeeusLunarCalculator.curatedCities.first()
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Her Rhythm & World Profile", style = MaterialTheme.typography.headlineSmall)
            Text("Paste or write context naturally and let AI calibrate predictions & daily care.", style = MaterialTheme.typography.bodySmall)

            // AI Context Input Box + Auto-Fill
            OutlinedTextField(
                value = rawStory,
                onValueChange = { rawStory = it },
                label = { Text("Describe life context (e.g. NEET prep, sleep, habits)") },
                placeholder = { Text("She is 20, preparing for NEET UG, cycles stretch under stress...") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            cityName = selectedCity.name,
                            latitude = selectedCity.latitude,
                            longitude = selectedCity.longitude,
                            timeZoneOffsetHours = selectedCity.timeZoneOffsetHours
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Analyze & Fill with AI", color = KalaColors.RoseGold)
                }
            }
            if (aiSummary.isNotBlank()) {
                Text("AI Calibration: $aiSummary", style = MaterialTheme.typography.bodySmall, color = KalaColors.PhaseOvulatory)
            }

            Text("Tracking Mode", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppMode.entries.forEach { m ->
                    FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                }
            }

            if (mode == AppMode.COMPANION) {
                Text("Presence & Distance", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompanionDistance.entries.forEach { d ->
                        FilterChip(selected = distance == d, onClick = { distance = d }, label = { Text(d.label) })
                    }
                }
            }

            // Exact Age + Cycle/Bleed baselines
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Exact Age: $exactAge yrs", style = MaterialTheme.typography.bodySmall, color = KalaColors.RoseGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { if (exactAge > 13) exactAge-- }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("-") }
                        OutlinedButton(onClick = { if (exactAge < 60) exactAge++ }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+") }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cycle: ${cycleLen}d", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { if (cycleLen > 21) cycleLen-- }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("-") }
                        OutlinedButton(onClick = { if (cycleLen < 42) cycleLen++ }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+") }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bleed: ${bleedLen}d", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { if (bleedLen > 2) bleedLen-- }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("-") }
                        OutlinedButton(onClick = { if (bleedLen < 9) bleedLen++ }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+") }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cycles lengthen under high stress", style = MaterialTheme.typography.bodySmall)
                Switch(checked = lengthensStress, onCheckedChange = { lengthensStress = it })
            }

            Text("Lunar Location (City Picker — No GPS Required)", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MeeusLunarCalculator.curatedCities.take(10).forEach { city ->
                    FilterChip(
                        selected = selectedCity.name == city.name,
                        onClick = { selectedCity = city },
                        label = { Text(city.name) }
                    )
                }
            }

            OutlinedTextField(value = lifestyle, onValueChange = { lifestyle = it }, label = { Text("Daily lifestyle & stressors") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = comfort, onValueChange = { comfort = it }, label = { Text("Favorite warm drinks / comfort foods") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = habits, onValueChange = { habits = it }, label = { Text("Calming habits") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = avoid, onValueChange = { avoid = it }, label = { Text("Things to avoid when stressed") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = affection, onValueChange = { affection = it }, label = { Text("Preferred affection style") }, modifier = Modifier.fillMaxWidth())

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
                            cityName = selectedCity.name,
                            latitude = selectedCity.latitude,
                            longitude = selectedCity.longitude,
                            timeZoneOffsetHours = selectedCity.timeZoneOffsetHours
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
            "Top AI Command Dock & Chat" to "Type naturally ('Cramps yesterday, bleeding started tonight', 'Push prediction +3d due to exam stress', or 'What special thing should I do tonight?') to update logs, shift predictions, edit context, or chat with Gemini.",
            "Companion Forecast & Daily Wisdom" to "See how she is likely feeling today, thoughtful In-Person or Long-Distance gestures, 1-tap Check-In texts, and daily AI cycle tips & life facts.",
            "Cosmic Lunar Calendar" to "Scroll through astronomical moon phases, filter Bleed/Fertile/Logged days, inspect any future or past date, and separate pre-bleed cramps from true Day 1.",
            "Hormone Spline & Clinical Brief" to "Drag along Estrogen, Progesterone, and LH curves, track stress correlations, manage cycle history, and generate a 1-tap Doctor Visit Brief.",
            "Lunar Heritage & Ritu-Charya" to "Explore local Jean Meeus Tithi math, Chandra Kalā energy focus points, and Ayurvedic nourishment matched to today's phase.",
            "Vault, Appearance & Backup" to "Customize home icon & title, enable poetic notifications, lock with Biometrics/PIN, export 9:16 PNG or A4 PDF summaries, and sync lossless .md backups."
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Welcome to Kalā", fontFamily = FontFamily.Serif, fontSize = 24.sp, color = KalaColors.StarlightIvory)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = step == 0, onClick = { step = 0 }, label = { Text("Features") })
                    FilterChip(selected = step == 1, onClick = { step = 1 }, label = { Text("AI Context") })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step == 0) {
                    Text(
                        "How every feature in Kalā works together:",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.RoseGold
                    )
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
                        "Tell Kalā about her lifestyle, exam prep, age, and comforts so AI predictions & daily care adapt automatically:",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted
                    )

                    OutlinedTextField(
                        value = story,
                        onValueChange = { story = it },
                        label = { Text("Context Story (e.g. NEET prep, age, habits)") },
                        placeholder = { Text("She is 20, preparing for NEET UG, long study hours...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Exact Age: ${workingProfile.exactAge} yrs", style = MaterialTheme.typography.bodyMedium, color = KalaColors.RoseGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val nextAge = (workingProfile.exactAge - 1).coerceAtLeast(13)
                                workingProfile = workingProfile.copy(exactAge = nextAge, ageRange = nextAge.toString())
                            }) { Text("-") }
                            OutlinedButton(onClick = {
                                val nextAge = (workingProfile.exactAge + 1).coerceAtMost(60)
                                workingProfile = workingProfile.copy(exactAge = nextAge, ageRange = nextAge.toString())
                            }) { Text("+") }
                        }
                    }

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
                            Text("Gemini Key", color = KalaColors.PhaseOvulatory)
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
            Text("Gentle Check-In Messages", style = MaterialTheme.typography.headlineSmall)
            Text("Phase- & context-tailored low-pressure texts ready to copy or send.", style = MaterialTheme.typography.bodySmall)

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
    onTestConnection: (AiProvider, String, String) -> Unit,
    onSave: (Boolean, AiProvider, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val s = dashboard.settings

    var enabled by remember { mutableStateOf(s.cloudAiEnabled) }
    var provider by remember { mutableStateOf(s.aiProvider) }
    var geminiKey by remember { mutableStateOf(s.geminiApiKey) }
    var openRouterKey by remember { mutableStateOf(s.openRouterApiKey) }
    var modelId by remember { mutableStateOf(s.aiModelId) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("3-Step Cloud AI Setup (BYOK)", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Powers full Gemini conversations, AI daily facts/tips, and automatic context analysis. Falls back silently if offline.",
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Cloud AI Assistant", style = MaterialTheme.typography.titleMedium)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Text("Step 1 — Get a Free API Key", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiProvider.entries.forEach { p ->
                    FilterChip(
                        selected = provider == p,
                        onClick = {
                            provider = p
                            modelId = p.defaultModel
                        },
                        label = { Text(if (p == AiProvider.GEMINI) "Gemini (Free Tier)" else "OpenRouter") }
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    val url = if (provider == AiProvider.GEMINI) "https://aistudio.google.com/apikey" else "https://openrouter.ai/keys"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    if (provider == AiProvider.GEMINI) "Open Google AI Studio to Get Free Key" else "Open OpenRouter Keys",
                    color = KalaColors.RoseGold
                )
            }

            Text("Step 2 — Paste Key & Editable Model ID", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            val activeKey = if (provider == AiProvider.GEMINI) geminiKey else openRouterKey
            OutlinedTextField(
                value = activeKey,
                onValueChange = { v ->
                    if (provider == AiProvider.GEMINI) geminiKey = v else openRouterKey = v
                    if (v.isNotBlank()) enabled = true
                },
                label = { Text("${provider.displayName} API Key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = modelId,
                onValueChange = { modelId = it },
                label = { Text("Editable Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Step 3 — Test & Save", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onTestConnection(provider, activeKey, modelId) },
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
                onClick = { onSave(enabled, provider, geminiKey, openRouterKey, modelId) },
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
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        if (it.length <= 4 && it.all(Char::isDigit)) {
                            pin = it
                            errorMsg = null
                        }
                    },
                    label = { Text("Enter 4-digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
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
