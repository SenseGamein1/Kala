package com.kala.lunar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.ui.theme.KalaColors

@Composable
fun KalaMenuCard(
    modifier: Modifier = Modifier,
    borderColor: Color = KalaColors.IndigoBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardBrush = Brush.verticalGradient(colors = listOf(KalaColors.CardTop, KalaColors.CardBottom))
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBrush)
            .border(0.8.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun KalaSheetHeader(
    title: String,
    subtitle: String? = null,
    onDismiss: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                fontSize = 23.sp,
                color = KalaColors.StarlightIvory
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = KalaColors.LavenderMuted)
            }
        }
        if (onDismiss != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(KalaColors.IndigoCard)
                    .border(0.7.dp, KalaColors.IndigoBorder, CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = KalaColors.LavenderMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun <T> KalaDropdownField(
    label: String,
    selectedLabel: String,
    options: List<Pair<T, String>>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    customOptionLabel: String? = null,
    isCustomSelected: Boolean = false,
    onSelectCustom: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = KalaColors.RoseGold)
        Spacer(modifier = Modifier.height(5.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KalaColors.IndigoCard)
                    .border(0.8.dp, if (expanded) KalaColors.RoseGold else KalaColors.IndigoBorder, RoundedCornerShape(14.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KalaColors.StarlightIvory,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Expand $label",
                    tint = KalaColors.RoseGold,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(KalaColors.VelvetSurface)
                    .border(0.8.dp, KalaColors.IndigoBorder, RoundedCornerShape(8.dp))
            ) {
                options.forEach { (value, text) ->
                    val chosen = !isCustomSelected && isSelected(value)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = text,
                                color = if (chosen) KalaColors.RoseGold else KalaColors.StarlightIvory
                            )
                        },
                        trailingIcon = if (chosen) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
                if (customOptionLabel != null && onSelectCustom != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = customOptionLabel,
                                color = if (isCustomSelected) KalaColors.RoseGold else KalaColors.PhaseOvulatory
                            )
                        },
                        trailingIcon = if (isCustomSelected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = KalaColors.RoseGold, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelectCustom()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun KalaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = KalaColors.LavenderDim) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = KalaColors.RoseGold,
            unfocusedBorderColor = KalaColors.IndigoBorder,
            focusedContainerColor = KalaColors.IndigoCard,
            unfocusedContainerColor = KalaColors.IndigoCard,
            focusedTextColor = KalaColors.StarlightIvory,
            unfocusedTextColor = KalaColors.StarlightIvory,
            focusedLabelColor = KalaColors.RoseGold,
            unfocusedLabelColor = KalaColors.LavenderMuted,
            cursorColor = KalaColors.RoseGold
        ),
        modifier = modifier.fillMaxWidth()
    )
}
