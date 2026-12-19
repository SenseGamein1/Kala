package com.kala.lunar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.ui.theme.KalaColors

/**
 * Lightweight, zero-WebView native Compose Markdown renderer for AI chat responses.
 * Supports **bold**, *italic*, `inline code`, ### headings, bullet lists, and numbered lists at 60fps.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    baseColor: Color = KalaColors.StarlightIvory,
    accentColor: Color = KalaColors.RoseGold,
    style: TextStyle = MaterialTheme.typography.bodyMedium
) {
    val lines = remember(markdown) { markdown.replace("\r\n", "\n").lines() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { rawLine ->
            val line = rawLine.trimEnd()
            val trimmed = line.trimStart()
            when {
                trimmed.isEmpty() -> Spacer(modifier = Modifier.width(0.dp))
                trimmed.startsWith("### ") -> Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("### "), accentColor, baseColor),
                    style = style.copy(fontWeight = FontWeight.Bold, fontSize = (style.fontSize.value + 1.5f).sp),
                    color = accentColor
                )
                trimmed.startsWith("## ") -> Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("## "), accentColor, baseColor),
                    style = style.copy(fontWeight = FontWeight.Bold, fontSize = (style.fontSize.value + 2.5f).sp),
                    color = accentColor
                )
                trimmed.startsWith("# ") -> Text(
                    text = parseInlineMarkdown(trimmed.removePrefix("# "), accentColor, baseColor),
                    style = style.copy(fontWeight = FontWeight.Bold, fontSize = (style.fontSize.value + 3.5f).sp),
                    color = baseColor
                )
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val body = trimmed.drop(2).trimStart()
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "•",
                            style = style.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = parseInlineMarkdown(body, accentColor, baseColor),
                            style = style,
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Regex("""^\d+\.\s+""").containsMatchIn(trimmed) -> {
                    val numEnd = trimmed.indexOf('.')
                    val prefix = trimmed.substring(0, numEnd + 1)
                    val body = trimmed.substring(numEnd + 1).trimStart()
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = prefix,
                            style = style.copy(fontWeight = FontWeight.SemiBold),
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = parseInlineMarkdown(body, accentColor, baseColor),
                            style = style,
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> Text(
                    text = parseInlineMarkdown(trimmed, accentColor, baseColor),
                    style = style,
                    color = baseColor
                )
            }
        }
    }
}

internal fun parseInlineMarkdown(
    input: String,
    accentColor: Color,
    @Suppress("UNUSED_PARAMETER") baseColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < input.length) {
        when {
            input.startsWith("**", i) -> {
                val close = input.indexOf("**", i + 2)
                if (close > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = accentColor))
                    append(input.substring(i + 2, close))
                    pop()
                    i = close + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            input.startsWith("`", i) -> {
                val close = input.indexOf("`", i + 1)
                if (close > i + 1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = accentColor,
                            background = accentColor.copy(alpha = 0.14f)
                        )
                    )
                    append(input.substring(i + 1, close))
                    pop()
                    i = close + 1
                } else {
                    append("`")
                    i++
                }
            }
            input.startsWith("*", i) || input.startsWith("_", i) -> {
                val marker = input[i]
                val close = input.indexOf(marker, i + 1)
                if (close > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(input.substring(i + 1, close))
                    pop()
                    i = close + 1
                } else {
                    append(marker)
                    i++
                }
            }
            else -> {
                append(input[i])
                i++
            }
        }
    }
}
