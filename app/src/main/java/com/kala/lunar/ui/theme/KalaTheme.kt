package com.kala.lunar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.CyclePhase

object KalaColors {
    val ObsidianBg = Color(0xFF090714)
    val VelvetSurface = Color(0xFF120E24)
    val IndigoCard = Color(0xFF1B1536)
    val IndigoElevated = Color(0xFF231C44)
    val IndigoBorder = Color(0xFF2F2657)
    val StarlightIvory = Color(0xFFF5F2FA)
    val LavenderMuted = Color(0xFFA99EC4)
    val LavenderDim = Color(0xFF746991)

    val PhaseMenstrual = Color(0xFFE85D75)
    val PhaseFollicular = Color(0xFFF4A261)
    val PhaseOvulatory = Color(0xFF6ED6A5)
    val PhaseLuteal = Color(0xFF8E7CC3)
    val RoseGold = Color(0xFFE9B2A8)
}

fun CyclePhase.accentColor(): Color = when (this) {
    CyclePhase.MENSTRUAL -> KalaColors.PhaseMenstrual
    CyclePhase.FOLLICULAR -> KalaColors.PhaseFollicular
    CyclePhase.OVULATORY -> KalaColors.PhaseOvulatory
    CyclePhase.LUTEAL -> KalaColors.PhaseLuteal
}

private val KalaDarkScheme = darkColorScheme(
    primary = KalaColors.RoseGold,
    onPrimary = KalaColors.ObsidianBg,
    secondary = KalaColors.PhaseLuteal,
    onSecondary = KalaColors.StarlightIvory,
    tertiary = KalaColors.PhaseOvulatory,
    background = KalaColors.ObsidianBg,
    onBackground = KalaColors.StarlightIvory,
    surface = KalaColors.VelvetSurface,
    onSurface = KalaColors.StarlightIvory,
    surfaceVariant = KalaColors.IndigoCard,
    onSurfaceVariant = KalaColors.LavenderMuted,
    outline = KalaColors.IndigoBorder,
    error = KalaColors.PhaseMenstrual
)

private val KalaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        color = KalaColors.StarlightIvory
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = KalaColors.StarlightIvory
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = KalaColors.StarlightIvory
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = KalaColors.StarlightIvory
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = KalaColors.LavenderMuted
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun KalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KalaDarkScheme,
        typography = KalaTypography,
        content = content
    )
}
