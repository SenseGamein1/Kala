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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kala.lunar.R
import com.kala.lunar.data.preferences.AppThemeMode
import com.kala.lunar.domain.model.CyclePhase

@OptIn(ExperimentalTextApi::class)
val KalaDisplayFont = FontFamily(
    Font(
        R.font.fraunces,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(450),
            FontVariation.Setting("SOFT", 85f),
            FontVariation.Setting("WONK", 0f)
        )
    ),
    Font(
        R.font.fraunces,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(560),
            FontVariation.Setting("SOFT", 90f),
            FontVariation.Setting("WONK", 0f)
        )
    ),
    Font(
        R.font.fraunces,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(650),
            FontVariation.Setting("SOFT", 95f),
            FontVariation.Setting("WONK", 0f)
        )
    ),
    Font(
        R.font.fraunces,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(720),
            FontVariation.Setting("SOFT", 100f),
            FontVariation.Setting("WONK", 0f)
        )
    )
)

@OptIn(ExperimentalTextApi::class)
val KalaBodyFont = FontFamily(
    Font(
        R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(420))
    ),
    Font(
        R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(520))
    ),
    Font(
        R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(640))
    ),
    Font(
        R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(740))
    )
)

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

// Brighter, warmer, playful luminous plum-indigo (Velvet Twilight)
private val VelvetTwilightPalette = KalaPalette(
    isDark = true,
    bg = Color(0xFF120C29),
    bgMid = Color(0xFF1D1340),
    bgBot = Color(0xFF140D2F),
    surface = Color(0xFF1C143A),
    card = Color(0xFF251B4C),
    cardTop = Color(0xFF221846),
    cardBottom = Color(0xFF181136),
    chipSurface = Color(0xFF271D50),
    elevated = Color(0xFF312462),
    border = Color(0xFF42327B),
    heroTop = Color(0xEC271C50),
    heroBot = Color(0xF2171033),
    navTop = Color(0xF6251B4A),
    navBot = Color(0xFA161031),
    textPrimary = Color(0xFFFBF8FF),
    textSecondary = Color(0xFFC4B6E3),
    textDim = Color(0xFF9485BA),
    phaseMenstrual = Color(0xFFFF7A98),
    phaseFollicular = Color(0xFFFFB469),
    phaseOvulatory = Color(0xFF7BE3B8),
    phaseLuteal = Color(0xFFB49CF7),
    roseGold = Color(0xFFF5BFA9),
    sageTint = Color(0xFF203431),
    onAccent = Color(0xFF170F2C)
)

// Bright, airy cream-peach-blush-lavender editorial (Soft Dawn)
private val SoftDawnPalette = KalaPalette(
    isDark = false,
    bg = Color(0xFFFFF6EC),
    bgMid = Color(0xFFFDE8F1),
    bgBot = Color(0xFFEDE4FB),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardTop = Color(0xFFFFFFFF),
    cardBottom = Color(0xFFFCF6FD),
    chipSurface = Color(0xFFF6ECF8),
    elevated = Color(0xFFF9EFFA),
    border = Color(0xFFE7D7EE),
    heroTop = Color(0xFAFFFFFF),
    heroBot = Color(0xF4F7EEFC),
    navTop = Color(0xFCFFFFFF),
    navBot = Color(0xFAF7EFFA),
    textPrimary = Color(0xFF341E36),
    textSecondary = Color(0xFF6B5672),
    textDim = Color(0xFF96809E),
    phaseMenstrual = Color(0xFFE05978),
    phaseFollicular = Color(0xFFE0883F),
    phaseOvulatory = Color(0xFF369E76),
    phaseLuteal = Color(0xFF8164C4),
    roseGold = Color(0xFFBA5D7F),
    sageTint = Color(0xFFE1EBE2),
    onAccent = Color(0xFFFFFFFF)
)

object KalaColors {
    var palette by mutableStateOf(VelvetTwilightPalette)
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
        fontFamily = KalaDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 31.sp,
        lineHeight = 37.sp,
        letterSpacing = (-0.2).sp,
        color = p.textPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = KalaDisplayFont,
        fontWeight = FontWeight.Medium,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        color = p.textPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = KalaBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = p.textPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = KalaBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.5.sp,
        color = p.textPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = KalaBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = p.textSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = KalaBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp
    )
)

@Composable
fun KalaTheme(
    themeMode: AppThemeMode = AppThemeMode.COSMIC_VELVET,
    content: @Composable () -> Unit
) {
    val activePalette = if (themeMode == AppThemeMode.WARM_PEARL) SoftDawnPalette else VelvetTwilightPalette
    KalaColors.palette = activePalette
    MaterialTheme(
        colorScheme = buildColorScheme(activePalette),
        typography = buildTypography(activePalette),
        content = content
    )
}
