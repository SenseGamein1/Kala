package com.kala.lunar.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiChatTurn
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.ui.theme.KalaColors

@Composable
fun AiCommandDock(
    query: String,
    isThinking: Boolean,
    cloudAiEnabled: Boolean,
    response: AiAssistantResponse?,
    autoLodgedUndoLabel: String? = null,
    onUndoAutoLodge: () -> Unit = {},
    onDismissAutoLodge: () -> Unit = {},
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onConfirmActions: (List<AiProposedAction>) -> Unit,
    onDismissResponse: () -> Unit,
    onOpenChatDrawer: () -> Unit,
    onOpenAiSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = KalaColors.IndigoCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(26.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = KalaColors.RoseGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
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
                                text = "Tell Kalā what happened, or ask anything...",
                                style = MaterialTheme.typography.bodySmall,
                                color = KalaColors.LavenderMuted
                            )
                        }
                        inner()
                    }
                )
                if (isThinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = KalaColors.RoseGold
                    )
                } else if (query.isNotBlank()) {
                    IconButton(
                        onClick = { onSubmit(query) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = KalaColors.RoseGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onOpenChatDrawer,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Open AI Conversation",
                            tint = KalaColors.LavenderMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Quick prompts + 1-tap Gemini connect chip when offline-only
        if (response == null && query.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!cloudAiEnabled) {
                    Text(
                        text = "✦ Connect Gemini / ChatGPT AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.RoseGold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(KalaColors.RoseGold.copy(alpha = 0.14f))
                            .border(0.8.dp, KalaColors.RoseGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAiSetup)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                val quickPrompts = listOf(
                    "What special thing should I do tonight?",
                    "Cramps yesterday, bleeding started tonight",
                    "Push prediction 3 days due to exam stress",
                    "Low energy & 2 small clots today"
                )
                quickPrompts.forEach { prompt ->
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = KalaColors.LavenderMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(KalaColors.VelvetSurface)
                            .border(1.dp, KalaColors.IndigoBorder, RoundedCornerShape(16.dp))
                            .clickable { onSubmit(prompt) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = !autoLodgedUndoLabel.isNullOrBlank()) {
            autoLodgedUndoLabel?.let { lbl ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KalaColors.PhaseOvulatory.copy(alpha = 0.14f))
                        .border(0.8.dp, KalaColors.PhaseOvulatory.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lbl,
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

        AnimatedVisibility(visible = response != null) {
            response?.let { resp ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = KalaColors.VelvetSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KalaColors.RoseGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resp.sourceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = KalaColors.RoseGold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Full Chat",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KalaColors.PhaseOvulatory,
                                    modifier = Modifier
                                        .clickable(onClick = onOpenChatDrawer)
                                        .padding(end = 10.dp)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = KalaColors.LavenderMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissResponse)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = resp.replyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KalaColors.StarlightIvory
                        )

                        if (resp.proposedActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            ActionConfirmCard(
                                actions = resp.proposedActions,
                                onConfirm = { onConfirmActions(resp.proposedActions) },
                                onDismiss = onDismissResponse
                            )
                        }
                    }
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
        color = KalaColors.IndigoCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (actions.size > 1) "1-Tap Confirm ${actions.size} Actions" else "1-Tap Confirm Action",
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
                        Text("Confirm", color = KalaColors.OnAccent, maxLines = 1, softWrap = false)
                    }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Dismiss", color = KalaColors.LavenderMuted)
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
    cloudAiEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onConfirmActions: (List<AiProposedAction>) -> Unit,
    onClearChat: () -> Unit,
    onOpenAiSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Kalā AI Companion", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (cloudAiEnabled) "Cloud AI + Full App Control Active" else "Local Engine Active (link Gemini/ChatGPT for full AI)",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cloudAiEnabled) KalaColors.PhaseOvulatory else KalaColors.RoseGold,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!cloudAiEnabled) {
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (history.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(KalaColors.IndigoCard)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Ask or instruct Kalā anything:", style = MaterialTheme.typography.titleMedium, color = KalaColors.RoseGold)
                            Text("• \"She's studying for NEET, sleeps at 1am, loves matcha\"", style = MaterialTheme.typography.bodySmall)
                            Text("• \"Push prediction +4 days due to exam stress\"", style = MaterialTheme.typography.bodySmall)
                            Text("• \"Why do cramps peak on Day 1–2 and what foods help?\"", style = MaterialTheme.typography.bodySmall)
                            Text("• \"Open hormone graph\" or \"Show doctor brief\"", style = MaterialTheme.typography.bodySmall)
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
                                .fillMaxWidth(0.90f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (turn.isUser) KalaColors.IndigoElevated else KalaColors.IndigoCard)
                                .border(
                                    0.7.dp,
                                    if (turn.isUser) KalaColors.RoseGold.copy(alpha = 0.4f) else KalaColors.IndigoBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Column {
                                if (!turn.isUser && turn.sourceLabel.isNotBlank()) {
                                    Text(turn.sourceLabel, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(turn.text, style = MaterialTheme.typography.bodyMedium, color = KalaColors.StarlightIvory)
                                if (turn.proposedActions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    ActionConfirmCard(
                                        actions = turn.proposedActions,
                                        onConfirm = { onConfirmActions(turn.proposedActions) },
                                        onDismiss = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Ask Kalā or tell what happened...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { if (query.isNotBlank()) onSubmit(query) },
                    enabled = !isThinking && query.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isThinking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = KalaColors.ObsidianBg)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = KalaColors.ObsidianBg)
                    }
                }
            }
        }
    }
}
