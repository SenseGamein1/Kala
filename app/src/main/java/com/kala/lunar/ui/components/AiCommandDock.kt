package com.kala.lunar.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.ui.theme.KalaBodyFont
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.KalaDisplayFont

/**
 * Sleek unified Home AI Omni-Bar.
 * Never dumps raw chat replies directly onto Home — submitting smoothly opens the integrated Chat sheet.
 */
@Composable
fun AiCommandDock(
    query: String,
    isThinking: Boolean,
    cloudAiConfigured: Boolean,
    chatTurnCount: Int,
    autoLodgedUndoLabel: String? = null,
    onUndoAutoLodge: () -> Unit = {},
    onDismissAutoLodge: () -> Unit = {},
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onOpenChatDrawer: () -> Unit,
    onOpenAiSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                onQueryChange(if (query.isBlank()) spoken else "$query $spoken")
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val barBrush = Brush.horizontalGradient(
            listOf(
                KalaColors.CardTop,
                KalaColors.IndigoElevated.copy(alpha = 0.85f),
                KalaColors.CardTop
            )
        )
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(barBrush)
                .border(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(
                            KalaColors.RoseGold.copy(alpha = 0.45f),
                            KalaColors.PhaseLuteal.copy(alpha = 0.45f),
                            KalaColors.PhaseOvulatory.copy(alpha = 0.35f)
                        )
                    ),
                    RoundedCornerShape(30.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(KalaColors.RoseGold.copy(alpha = 0.16f))
                        .clickable { onOpenChatDrawer() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (query.isBlank()) Icons.Rounded.AutoAwesome else Icons.Rounded.Search,
                        contentDescription = "Ask Kalā",
                        tint = KalaColors.RoseGold,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = KalaBodyFont,
                        color = KalaColors.StarlightIvory,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(KalaColors.RoseGold),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (query.isNotBlank()) onSubmit(query)
                    }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = "Ask anything or tell Kalā what happened…",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.LavenderMuted,
                                maxLines = 1
                            )
                        }
                        inner()
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                // Hands-free Voice-to-Log button (system SpeechRecognizer intent — zero extra permissions!)
                if (!isThinking && query.isBlank()) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                runCatching {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a quick note or question for Kalā")
                                    }
                                    voiceLauncher.launch(intent)
                                }.onFailure {
                                    Toast.makeText(ctx, "Voice input not available on this device", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice to Log",
                            tint = KalaColors.LavenderMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                }
                if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = KalaColors.RoseGold
                    )
                } else if (query.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(KalaColors.RoseGold)
                            .clickable { onSubmit(query) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = KalaColors.OnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    // Seamlessly integrated Chat pill button with subtle badge when chat history exists
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(KalaColors.ChipSurface)
                            .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenChatDrawer)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = "Open AI Chat",
                            tint = KalaColors.RoseGold,
                            modifier = Modifier.size(15.dp)
                        )
                        if (chatTurnCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$chatTurnCount",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KalaColors.StarlightIvory
                            )
                        }
                    }
                }
            }
        }

        // Only show "Set up AI" chip when NOT configured yet!
        if (!cloudAiConfigured) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "✦ Connect AI Key for Open Chat",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KalaColors.RoseGold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(KalaColors.RoseGold.copy(alpha = 0.14f))
                        .border(0.8.dp, KalaColors.RoseGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenAiSetup)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }

        // Sleek Auto-Lodge Undo Pill
        AnimatedVisibility(visible = !autoLodgedUndoLabel.isNullOrBlank()) {
            autoLodgedUndoLabel?.let { lbl ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(KalaColors.PhaseOvulatory.copy(alpha = 0.14f))
                        .border(0.8.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✓ $lbl",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.StarlightIvory,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onUndoAutoLodge) {
                        Text("Undo", color = KalaColors.RoseGold, maxLines = 1, softWrap = false)
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = KalaColors.LavenderMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onDismissAutoLodge)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionConfirmCard(
    actions: List<AiProposedAction>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = KalaColors.VelvetSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (actions.size > 1) "1-Tap Confirm ${actions.size} Updates" else "1-Tap Confirm Update",
                style = MaterialTheme.typography.labelMedium,
                color = KalaColors.PhaseOvulatory
            )
            Spacer(modifier = Modifier.height(4.dp))
            actions.forEach { act ->
                Text(
                    text = "• ${act.summaryLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KalaColors.StarlightIvory
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.PhaseOvulatory),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = KalaColors.OnAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply", color = KalaColors.OnAccent, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Dismiss", color = KalaColors.LavenderMuted, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatDrawerSheet(
    history: List<AiChatTurn>,
    query: String,
    isThinking: Boolean,
    cloudAiConfigured: Boolean,
    activeModelLabel: String,
    quickSuggestions: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onConfirmActions: (List<AiProposedAction>) -> Unit,
    onDismissTurnActions: (Long) -> Unit,
    onDeleteTurn: (Long) -> Unit,
    onClearChat: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(history.size, isThinking) {
        if (history.isNotEmpty()) {
            listState.animateScrollToItem(history.lastIndex)
        }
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
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kalā AI Companion",
                        fontFamily = KalaDisplayFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KalaColors.StarlightIvory
                    )
                    Text(
                        text = if (cloudAiConfigured) "✦ $activeModelLabel • Full Chat & Logging" else "Offline Local Engine (connect key for open chat)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cloudAiConfigured) KalaColors.PhaseOvulatory else KalaColors.RoseGold,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!cloudAiConfigured) {
                        TextButton(onClick = onOpenAiSetup) {
                            Text("Connect AI", color = KalaColors.RoseGold, maxLines = 1, softWrap = false)
                        }
                    }
                    if (history.isNotEmpty()) {
                        TextButton(onClick = onClearChat) {
                            Text("Clear", color = KalaColors.LavenderMuted, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (history.isEmpty()) {
                    item(key = "empty_prompt_card") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(KalaColors.IndigoElevated, KalaColors.IndigoCard)
                                    )
                                )
                                .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(20.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ask, understand, or log anything ✨",
                                fontFamily = KalaDisplayFont,
                                fontSize = 18.sp,
                                color = KalaColors.RoseGold
                            )
                            Text(
                                text = "Every reply is grounded in her cycle history, age, lifestyle, and comfort guardrails. Tap Copy or Delete on any message.",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.LavenderMuted
                            )
                            quickSuggestions.forEach { prompt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KalaColors.VelvetSurface.copy(alpha = 0.72f))
                                        .border(0.6.dp, KalaColors.IndigoBorder, RoundedCornerShape(12.dp))
                                        .clickable { onSubmit(prompt) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KalaColors.StarlightIvory,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                items(items = history, key = { it.id }) { turn ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (turn.isUser) Alignment.End else Alignment.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (turn.isUser) 0.84f else 0.94f)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (turn.isUser) 18.dp else 5.dp,
                                        bottomEnd = if (turn.isUser) 5.dp else 18.dp
                                    )
                                )
                                .background(
                                    if (turn.isUser) KalaColors.IndigoElevated
                                    else KalaColors.IndigoCard
                                )
                                .border(
                                    0.7.dp,
                                    if (turn.isUser) KalaColors.RoseGold.copy(alpha = 0.42f) else KalaColors.IndigoBorder,
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (turn.isUser) 18.dp else 5.dp,
                                        bottomEnd = if (turn.isUser) 5.dp else 18.dp
                                    )
                                )
                                .padding(horizontal = 13.dp, vertical = 10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!turn.isUser && turn.sourceLabel.isNotBlank()) {
                                    Text(
                                        text = turn.sourceLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KalaColors.RoseGold
                                    )
                                }
                                if (turn.isUser) {
                                    Text(
                                        text = turn.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = KalaColors.StarlightIvory
                                    )
                                } else {
                                    MarkdownText(
                                        markdown = turn.text,
                                        baseColor = KalaColors.StarlightIvory,
                                        accentColor = KalaColors.RoseGold
                                    )
                                }
                                if (turn.proposedActions.isNotEmpty()) {
                                    ActionConfirmCard(
                                        actions = turn.proposedActions,
                                        onConfirm = { onConfirmActions(turn.proposedActions) },
                                        onDismiss = { onDismissTurnActions(turn.id) }
                                    )
                                }
                            }
                        }

                        // Compact Copy + Delete message action bar on every turn
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Kalā Chat", turn.text))
                                        Toast.makeText(context, "Copied message", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = KalaColors.LavenderDim, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Copy", fontSize = 10.5.sp, color = KalaColors.LavenderDim)
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDeleteTurn(turn.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = KalaColors.LavenderDim, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Delete", fontSize = 10.5.sp, color = KalaColors.LavenderDim)
                            }
                        }
                    }
                }

                if (isThinking) {
                    item(key = "thinking_dots") {
                        ThinkingPulseBubble()
                    }
                }
            }

            if (history.isNotEmpty() && quickSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.take(3).forEach { chip ->
                        Text(
                            text = chip,
                            fontSize = 11.sp,
                            color = KalaColors.LavenderMuted,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(KalaColors.ChipSurface)
                                .border(0.6.dp, KalaColors.IndigoBorder, RoundedCornerShape(14.dp))
                                .clickable { onSubmit(chip) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Ask anything or report an update…", color = KalaColors.LavenderDim) },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KalaColors.RoseGold,
                        unfocusedBorderColor = KalaColors.IndigoBorder,
                        focusedContainerColor = KalaColors.IndigoCard,
                        unfocusedContainerColor = KalaColors.IndigoCard,
                        focusedTextColor = KalaColors.StarlightIvory,
                        unfocusedTextColor = KalaColors.StarlightIvory,
                        cursorColor = KalaColors.RoseGold
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { if (query.isNotBlank()) onSubmit(query) },
                    enabled = !isThinking && query.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (query.isNotBlank() && !isThinking) KalaColors.RoseGold else KalaColors.ChipSurface)
                ) {
                    if (isThinking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KalaColors.RoseGold)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (query.isNotBlank()) KalaColors.OnAccent else KalaColors.LavenderDim
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingPulseBubble() {
    val inf = rememberInfiniteTransition(label = "ai_thinking")
    val a1 by inf.animateFloat(0.3f, 1f, infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "d1")
    val a2 by inf.animateFloat(1f, 0.3f, infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "d2")

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(KalaColors.IndigoCard)
            .border(0.7.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(14.dp))
        listOf(a1, a2, a1).forEach { alpha ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .clip(CircleShape)
                    .background(KalaColors.RoseGold)
            )
        }
    }
}
