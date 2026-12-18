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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kala.lunar.data.preferences.DecoyAlias
import com.kala.lunar.data.repository.KalaDashboardSnapshot
import com.kala.lunar.domain.astronomy.MeeusLunarCalculator
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.AppMode
import com.kala.lunar.domain.model.CompanionDistance
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.ui.theme.KalaColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    dashboard: KalaDashboardSnapshot,
    onOpenProfileSheet: () -> Unit,
    onOpenAiWizard: () -> Unit,
    onSwitchDecoyIcon: (DecoyAlias) -> Unit,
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_title") {
            Column {
                Text("Backup, AI & Discretion", style = MaterialTheme.typography.headlineSmall)
                Text("Privacy-first controls, encrypted sync & context tuning.", style = MaterialTheme.typography.bodySmall)
            }
        }

        // Context Profile & BYOK AI
        item(key = "context_and_ai") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                "${dashboard.profile.mode.label} • ${dashboard.profile.distance.label} • ${dashboard.profile.cityName}",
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
                                else "100% Offline Local Engine active (tap for optional Gemini/OpenRouter)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("Setup", style = MaterialTheme.typography.labelMedium, color = KalaColors.PhaseOvulatory)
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
                            Text(
                                "${settings.lastBackupStatus} • Last: $lastTime",
                                style = MaterialTheme.typography.bodySmall
                            )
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

        // Decoy App Icon & Launcher Name Switcher
        item(key = "decoy_icons") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = KalaColors.IndigoCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Decoy Launcher Icon & Name", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Switch home-screen icon & title cleanly via Android launcher aliases.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DecoyAlias.entries.forEach { alias ->
                            val selected = settings.activeAlias == alias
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
                                    .clickable { onSwitchDecoyIcon(alias) }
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
                                    Text(alias.title.take(1), fontWeight = FontWeight.Bold, color = KalaColors.RoseGold)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(alias.title, style = MaterialTheme.typography.labelMedium, color = KalaColors.StarlightIvory)
                                Text(alias.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Stealth Notification Engine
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
                        Text("Stealth Notification Engine", style = MaterialTheme.typography.titleMedium)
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
                            Text("Ultra-Discreet Poetic Phrasing", style = MaterialTheme.typography.bodySmall, color = KalaColors.StarlightIvory)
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

        // Security Suite (Biometric, PIN, FLAG_SECURE)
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
    onSave: (ContextProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(initial.mode) }
    var distance by remember { mutableStateOf(initial.distance) }
    var cycleLen by remember { mutableIntStateOf(initial.baselineCycleLength) }
    var bleedLen by remember { mutableIntStateOf(initial.baselineBleedLength) }
    var ageRange by remember { mutableStateOf(initial.ageRange) }
    var lengthensStress by remember { mutableStateOf(initial.lengthensUnderStress) }
    var lifestyle by remember { mutableStateOf(initial.lifestyleNotes) }
    var comfort by remember { mutableStateOf(initial.comfortFoodsAndDrinks) }
    var habits by remember { mutableStateOf(initial.calmingHabits) }
    var avoid by remember { mutableStateOf(initial.thingsToAvoid) }
    var affection by remember { mutableStateOf(initial.preferredAffectionStyle) }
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
            Text("Tailors predictions, care advice, and lunar coordinates.", style = MaterialTheme.typography.bodySmall)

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

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Baseline Cycle: ${cycleLen}d", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (cycleLen > 21) cycleLen-- }) { Text("-") }
                        OutlinedButton(onClick = { if (cycleLen < 42) cycleLen++ }) { Text("+") }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bleed Days: ${bleedLen}d", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { if (bleedLen > 2) bleedLen-- }) { Text("-") }
                        OutlinedButton(onClick = { if (bleedLen < 9) bleedLen++ }) { Text("+") }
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

            OutlinedTextField(value = ageRange, onValueChange = { ageRange = it }, label = { Text("Age range") }, modifier = Modifier.fillMaxWidth())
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
                            ageRange = ageRange,
                            lengthensUnderStress = lengthensStress,
                            lifestyleNotes = lifestyle,
                            comfortFoodsAndDrinks = comfort,
                            calmingHabits = habits,
                            thingsToAvoid = avoid,
                            preferredAffectionStyle = affection,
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
                "Optional enhancement on top of the 100% offline engine. Falls back silently if offline.",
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

            // Step 1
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

            // Step 2
            Text("Step 2 — Paste Key & Editable Model ID", style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
            val activeKey = if (provider == AiProvider.GEMINI) geminiKey else openRouterKey
            OutlinedTextField(
                value = activeKey,
                onValueChange = { v ->
                    if (provider == AiProvider.GEMINI) geminiKey = v else openRouterKey = v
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

            // Step 3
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
