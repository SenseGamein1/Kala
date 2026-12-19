package com.kala.lunar.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.ai.SanitizedPayloadResult
import com.kala.lunar.domain.model.AppUpdateInfo
import com.kala.lunar.ui.components.KalaSheetHeader
import com.kala.lunar.ui.components.KalaTextField
import com.kala.lunar.ui.components.QrCodeCanvas
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun E2eeSyncSheet(
    pairingCode: String,
    strictOffline: Boolean,
    onRotateKey: () -> Unit,
    onImportKey: (String) -> Unit,
    onExportEncryptedFile: () -> Unit,
    onImportEncryptedFile: () -> Unit,
    onPushDrive: () -> Unit,
    onPullDrive: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pasteInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KalaSheetHeader(
                title = "Serverless E2EE Two-Device Sync",
                subtitle = "Pair Self Mode & Companion Mode phones with AES-256-GCM encryption—zero servers, zero plaintext.",
                onDismiss = onDismiss
            )

            if (pairingCode.isNotBlank()) {
                QrCodeCanvas(content = pairingCode, size = 188.dp)
                Text(
                    "Scan this QR on the second device or copy the pairing key below.",
                    fontSize = 11.5.sp,
                    color = KalaColors.LavenderMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KalaColors.ChipSurface)
                        .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pairingCode.take(26) + "…",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = KalaColors.StarlightIvory,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy key",
                        tint = KalaColors.RoseGold,
                        modifier = Modifier.size(18.dp).clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Kalā E2EE Key", pairingCode))
                            Toast.makeText(context, "Pairing key copied", Toast.LENGTH_SHORT).show()
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Rotate key",
                        tint = KalaColors.LavenderMuted,
                        modifier = Modifier.size(18.dp).clickable(onClick = onRotateKey)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    KalaTextField(
                        value = pasteInput,
                        onValueChange = { pasteInput = it },
                        label = "Paste partner key",
                        placeholder = "KALA-KEY:..."
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (pasteInput.isNotBlank()) {
                            onImportKey(pasteInput)
                            pasteInput = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Link", color = KalaColors.RoseGold)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPushDrive,
                    enabled = !strictOffline,
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(15.dp), tint = KalaColors.OnAccent)
                    Spacer(Modifier.width(4.dp))
                    Text("Push Drive", color = KalaColors.OnAccent, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onPullDrive,
                    enabled = !strictOffline,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Pull & Merge", color = KalaColors.StarlightIvory, fontSize = 12.sp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportEncryptedFile, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Text("Export .enc File", color = KalaColors.LavenderMuted, fontSize = 12.sp)
                }
                OutlinedButton(onClick = onImportEncryptedFile, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                    Text("Merge .enc File", color = KalaColors.LavenderMuted, fontSize = 12.sp)
                }
            }
            if (strictOffline) {
                Text(
                    "Strict Offline Mode is ON — use local .enc file transfer, or toggle off Strict Offline for Drive E2EE sync.",
                    fontSize = 11.sp,
                    color = KalaColors.PhaseFollicular
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
fun PiiPayloadPreviewDialog(
    result: SanitizedPayloadResult,
    sanitizerEnabled: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KalaColors.VelvetSurface,
        icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = KalaColors.PhaseOvulatory) },
        title = { Text("Inspect Outbound AI Payload", fontFamily = KalaDisplayFont, color = KalaColors.StarlightIvory) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (sanitizerEnabled) {
                        if (result.redactions.isEmpty()) "Sanitizer active — no sensitive identifiers detected."
                        else "Redacted locally: ${result.redactions.joinToString(", ")}"
                    } else "Sanitizer is OFF — raw text below would be sent to your BYOK provider.",
                    fontSize = 12.sp,
                    color = if (sanitizerEnabled) KalaColors.PhaseOvulatory else KalaColors.PhaseMenstrual
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KalaColors.ObsidianBg)
                        .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = result.sanitizedText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = KalaColors.StarlightIvory
                    )
                }
                Text(
                    "Personalization signals (age, cycle lengths, phase, lifestyle stressors) stay intact so AI replies remain tailored.",
                    fontSize = 11.sp,
                    color = KalaColors.LavenderDim
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = KalaColors.RoseGold) }
        }
    )
}

@Composable
fun AppUpdateDialog(
    update: AppUpdateInfo,
    progress: Float?,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        containerColor = KalaColors.VelvetSurface,
        title = {
            Text("Kalā v${update.latestVersion} Available", fontFamily = KalaDisplayFont, color = KalaColors.StarlightIvory)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    update.releaseNotes.take(420),
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.StarlightIvory
                )
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = KalaColors.RoseGold,
                        trackColor = KalaColors.ChipSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Downloading APK… ${(progress * 100).toInt()}%", fontSize = 11.sp, color = KalaColors.LavenderMuted)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadAndInstall,
                enabled = progress == null,
                colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (progress == null) "Download & Install" else "Downloading…", color = KalaColors.OnAccent)
            }
        },
        dismissButton = {
            if (progress == null) {
                TextButton(onClick = onDismiss) { Text("Later", color = KalaColors.LavenderMuted) }
            }
        }
    )
}
