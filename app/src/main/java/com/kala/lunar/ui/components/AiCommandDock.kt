package com.kala.lunar.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.AiAssistantResponse
import com.kala.lunar.domain.model.AiProposedAction
import com.kala.lunar.ui.theme.KalaColors

@Composable
fun AiCommandDock(
    query: String,
    isThinking: Boolean,
    response: AiAssistantResponse?,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onConfirmAction: (AiProposedAction) -> Unit,
    onDismissResponse: () -> Unit,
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
                                text = "Tell Kalā what happened today, or ask anything...",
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
                }
            }
        }

        // Quick natural-language prompts
        if (response == null && query.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickPrompts = listOf(
                    "What special thing should I do tonight?",
                    "Cramps yesterday, bleeding started tonight",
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
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = resp.replyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = KalaColors.StarlightIvory
                        )

                        resp.proposedAction?.let { action ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = KalaColors.IndigoCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "1-Tap Confirm Action",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KalaColors.PhaseOvulatory
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = action.summaryLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KalaColors.StarlightIvory
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onConfirmAction(action) },
                                            colors = ButtonDefaults.buttonColors(containerColor = KalaColors.PhaseOvulatory),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = KalaColors.ObsidianBg, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Confirm & Update", color = KalaColors.ObsidianBg)
                                        }
                                        OutlinedButton(
                                            onClick = onDismissResponse,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Dismiss", color = KalaColors.LavenderMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
