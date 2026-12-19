package com.kala.lunar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kala.lunar.data.preferences.AppThemeMode
import com.kala.lunar.domain.model.CyclePhase

@Immutable
data class KalaPalette(
    val isDark: Boolean,
    val bg: Color,
    val bgMid: Color,
    val bgBot: Color,
    val surface: Color,
    val card: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val chipSurface: Color,
    val elevated: Color,
    val border: Color,
    val heroTop: Color,
    val heroBot: Color,
    val navTop: Color,
    val navBot: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDim: Color,
    val phaseMenstrual: Color,
    val phaseFollicular: Color,
    val phaseOvulatory: Color,
    val phaseLuteal: Color,
    val roseGold: Color,
    val sageTint: Color,
    val onAccent: Color
)

private val CosmicVelvetPalette = KalaPalette(
    isDark = true,
    bg = Color(0xFF090714),
    bgMid = Color(0xFF0E091E),
    bgBot = Color(0xFF090714),
    surface = Color(0xFF120E24),
    card = Color(0xFF1B1536),
    cardTop = Color(0xFF16102B),
    cardBottom = Color(0xFF0E0A1D),
    chipSurface = Color(0xFF191332),
    elevated = Color(0xFF231C44),
    border = Color(0xFF2F2657),
    heroTop = Color(0xEA17112D),
    heroBot = Color(0xF20B0818),
    navTop = Color(0xFF17112D),
    navBot = Color(0xFF0C0919),
    textPrimary = Color(0xFFF5F2FA),
    textSecondary = Color(0xFFA99EC4),
    textDim = Color(0xFF7B7099),
    phaseMenstrual = Color(0xFFE85D75),
    phaseFollicular = Color(0xFFF4A261),
    phaseOvulatory = Color(0xFF6ED6A5),
    phaseLuteal = Color(0xFF8E7CC3),
    roseGold = Color(0xFFE9B2A8),
    sageTint = Color(0xFF182422),
    onAccent = Color(0xFF090714)
)

private val WarmPearlPalette = KalaPalette(
    isDark = false,
    bg = Color(0xFFFFF5EB),
    bgMid = Color(0xFFFCE8F0),
    bgBot = Color(0xFFEDE6FA),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardTop = Color(0xFFFFFFFF),
    cardBottom = Color(0xFFFAF6FC),
    chipSurface = Color(0xFFF4ECF5),
    elevated = Color(0xFFF7F0F9),
    border = Color(0xFFE4D6E8),
    heroTop = Color(0xF5FFFFFF),
    heroBot = Color(0xF2F7EFF9),
    navTop = Color(0xFCFFFFFF),
    navBot = Color(0xFAF8F0FA),
    textPrimary = Color(0xFF332033),
    textSecondary = Color(0xFF6E5B74),
    textDim = Color(0xFF938299),
    phaseMenstrual = Color(0xFFD65672),
    phaseFollicular = Color(0xFFD98743),
    phaseOvulatory = Color(0xFF3C9973),
    phaseLuteal = Color(0xFF7A63B2),
    roseGold = Color(0xFFA85E79),
    sageTint = Color(0xFFE2E8E0),
    onAccent = Color(0xFFFFFFFF)
)

object KalaColors {
    var palette by mutableStateOf(CosmicVelvetPalette)
        internal set

    val isDark: Boolean get() = palette.isDark
    val ObsidianBg: Color get() = palette.bg
    val BgMid: Color get() = palette.bgMid
    val BgBot: Color get() = palette.bgBot
    val VelvetSurface: Color get() = palette.surface
    val IndigoCard: Color get() = palette.card
    val CardTop: Color get() = palette.cardTop
    val CardBottom: Color get() = palette.cardBottom
    val ChipSurface: Color get() = palette.chipSurface
    val IndigoElevated: Color get() = palette.elevated
    val IndigoBorder: Color get() = palette.border
    val HeroGlassTop: Color get() = palette.heroTop
    val HeroGlassBot: Color get() = palette.heroBot
    val NavTop: Color get() = palette.navTop
    val NavBottom: Color get() = palette.navBot
    val StarlightIvory: Color get() = palette.textPrimary
    val LavenderMuted: Color get() = palette.textSecondary
    val LavenderDim: Color get() = palette.textDim
    val PhaseMenstrual: Color get() = palette.phaseMenstrual
    val PhaseFollicular: Color get() = palette.phaseFollicular
    val PhaseOvulatory: Color get() = palette.phaseOvulatory
    val PhaseLuteal: Color get() = palette.phaseLuteal
    val RoseGold: Color get() = palette.roseGold
    val SageTint: Color get() = palette.sageTint
    val OnAccent: Color get() = palette.onAccent
}

fun CyclePhase.accentColor(): Color = when (this) {
    CyclePhase.MENSTRUAL -> KalaColors.PhaseMenstrual
    CyclePhase.FOLLICULAR -> KalaColors.PhaseFollicular
    CyclePhase.OVULATORY -> KalaColors.PhaseOvulatory
    CyclePhase.LUTEAL -> KalaColors.PhaseLuteal
}

private fun buildColorScheme(p: KalaPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.roseGold,
        onPrimary = p.onAccent,
        secondary = p.phaseLuteal,
        onSecondary = p.textPrimary,
        tertiary = p.phaseOvulatory,
        background = p.bg,
        onBackground = p.textPrimary,
        surface = p.surface,
        onSurface = p.textPrimary,
        surfaceVariant = p.card,
        onSurfaceVariant = p.textSecondary,
        outline = p.border,
        error = p.phaseMenstrual
    )
} else {
    lightColorScheme(
        primary = p.roseGold,
        onPrimary = p.onAccent,
        secondary = p.phaseLuteal,
        onSecondary = Color.White,
        tertiary = p.phaseOvulatory,
        background = p.bg,
        onBackground = p.textPrimary,
        surface = p.surface,
        onSurface = p.textPrimary,
        surfaceVariant = p.chipSurface,
        onSurfaceVariant = p.textSecondary,
        outline = p.border,
        error = p.phaseMenstrual
    )
}

private fun buildTypography(p: KalaPalette) = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        color = p.textPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = p.textPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = p.textPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = p.textPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = p.textSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp
    )
)

@Composable
fun KalaTheme(
    themeMode: AppThemeMode = AppThemeMode.COSMIC_VELVET,
    content: @Composable () -> Unit
) {
    val activePalette = if (themeMode == AppThemeMode.WARM_PEARL) WarmPearlPalette else CosmicVelvetPalette
    KalaColors.palette = activePalette
    MaterialTheme(
        colorScheme = buildColorScheme(activePalette),
        typography = buildTypography(activePalette),
        content = content
    )
}
