package com.kala.lunar.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalContext
import com.kala.lunar.domain.model.CyclePhase
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kala.lunar.domain.model.CyclePrediction
import com.kala.lunar.domain.model.LunarSnapshot
import com.kala.lunar.ui.theme.KalaColors
import com.kala.lunar.ui.theme.accentColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Bakes the entire Apple Music–style multi-orb liquid mesh + vertical sky gradient into
 * ONE tiny opaque 64x128 ImageBitmap (~32 KB) only when phase, symptoms, or theme change.
 * Hardware bilinear upscaling produces silky true Gaussian softness at 1x GPU fill-rate
 * (instead of 5-6x overlapping fullscreen shader passes) with subtle dithering to kill banding.
 */
private fun bakeAmbientMeshBitmap(
    bgTop: Color,
    bgMid: Color,
    bgBot: Color,
    orbA: Color,
    orbB: Color,
    orbC: Color,
    orbD: Color,
    includeFifthOrb: Boolean,
    widthPx: Int = 64,
    heightPx: Int = 128
): ImageBitmap {
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(widthPx * heightPx)
    data class MeshOrb(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val c: Color, val aScale: Float = 1f)
    val orbs = buildList {
        add(MeshOrb(0.24f, 0.16f, 0.92f, 0.44f, orbA))
        add(MeshOrb(0.84f, 0.30f, 0.80f, 0.40f, orbB))
        add(MeshOrb(0.16f, 0.74f, 0.86f, 0.44f, orbC))
        add(MeshOrb(0.80f, 0.88f, 0.82f, 0.40f, orbD))
        if (includeFifthOrb) {
            add(MeshOrb(0.52f, 0.50f, 0.70f, 0.34f, orbB, 0.55f))
        }
    }
    for (y in 0 until heightPx) {
        val ny = y.toFloat() / (heightPx - 1)
        val baseR: Float
        val baseG: Float
        val baseB: Float
        if (ny < 0.5f) {
            val t = ny * 2f
            baseR = bgTop.red + (bgMid.red - bgTop.red) * t
            baseG = bgTop.green + (bgMid.green - bgTop.green) * t
            baseB = bgTop.blue + (bgMid.blue - bgTop.blue) * t
        } else {
            val t = (ny - 0.5f) * 2f
            baseR = bgMid.red + (bgBot.red - bgMid.red) * t
            baseG = bgMid.green + (bgBot.green - bgMid.green) * t
            baseB = bgMid.blue + (bgBot.blue - bgMid.blue) * t
        }
        for (x in 0 until widthPx) {
            val nx = x.toFloat() / (widthPx - 1)
            var r = baseR
            var g = baseG
            var b = baseB
            for (i in orbs.indices) {
                val o = orbs[i]
                val dx = (nx - o.cx) / o.rx
                val dy = (ny - o.cy) / o.ry
                val d2 = dx * dx + dy * dy
                if (d2 < 1f) {
                    val t = 1f - d2
                    val a = (t * t * t) * o.c.alpha * o.aScale
                    val inv = 1f - a
                    r = o.c.red * a + r * inv
                    g = o.c.green * a + g * inv
                    b = o.c.blue * a + b * inv
                }
            }
            // Subtle deterministic 4x4-style hash dither prevents dark-indigo 8-bit banding
            val dither = ((((x * 37 + y * 17) and 7) - 3.5f) / 1400f)
            val ri = ((r + dither).coerceIn(0f, 1f) * 255f).roundToInt()
            val gi = ((g + dither).coerceIn(0f, 1f) * 255f).roundToInt()
            val bi = ((b + dither).coerceIn(0f, 1f) * 255f).roundToInt()
            pixels[y * widthPx + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
    }
    bmp.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
    return bmp.asImageBitmap()
}

private data class AmbientMeshKey(
    val isDark: Boolean,
    val phase: CyclePhase,
    val warmBoost: Boolean,
    val coolBoost: Boolean,
    val isLowRam: Boolean
)

private val starGroupA = listOf(
    0.08f to 0.06f, 0.41f to 0.05f, 0.88f to 0.07f, 0.14f to 0.24f,
    0.76f to 0.25f, 0.05f to 0.42f, 0.85f to 0.44f, 0.12f to 0.63f,
    0.72f to 0.71f, 0.19f to 0.84f, 0.37f to 0.93f, 0.52f to 0.38f
)

private val starGroupB = listOf(
    0.22f to 0.12f, 0.67f to 0.09f, 0.93f to 0.19f, 0.34f to 0.29f,
    0.55f to 0.18f, 0.27f to 0.47f, 0.94f to 0.58f, 0.46f to 0.68f,
    0.89f to 0.79f, 0.61f to 0.89f, 0.81f to 0.95f, 0.06f to 0.91f
)

private val sparkleStars = listOf(
    0.16f to 0.14f, 0.84f to 0.16f, 0.91f to 0.36f, 0.09f to 0.52f, 0.78f to 0.62f
)

/**
 * Apple Music–style ambient blurred liquid mesh backdrop.
 * Pre-bakes the multi-orb sky into a single opaque 64x128 ImageBitmap (~32 KB) and animates it
 * purely on the GPU via graphicsLayer drift, tab-switch parallax, and scroll response —
 * zero per-frame shader builds, zero overdraw, and zero Compose recomposition during motion.
 */
@Composable
fun CosmicBackdrop(
    activePhase: CyclePhase = CyclePhase.LUTEAL,
    crampIntensity: Int = 0,
    stressLevel: Int = 2,
    tabIndex: Int = 0,
    scrollProgress: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val isDark = KalaColors.isDark
    val context = LocalContext.current
    val isLowRam = remember(context) {
        runCatching {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice
        }.getOrDefault(false)
    }

    val bgTop = KalaColors.ObsidianBg
    val bgMid = KalaColors.BgMid
    val bgBot = KalaColors.BgBot

    val warmBoost = crampIntensity >= 5
    val coolBoost = stressLevel >= 4 && !warmBoost
    val meshKey = remember(isDark, activePhase, warmBoost, coolBoost, isLowRam) {
        AmbientMeshKey(isDark, activePhase, warmBoost, coolBoost, isLowRam)
    }

    val (targetA, targetB, targetC, targetD) = remember(meshKey) {
        when (activePhase) {
            CyclePhase.MENSTRUAL -> if (isDark) {
                listOf(Color(0x6EA83A5E), Color(0x56C96452), Color(0x424C2B73), Color(0x458F2B4B))
            } else {
                listOf(Color(0x60FFB3C6), Color(0x52FFCFB3), Color(0x42E8D4F8), Color(0x48FFD8DF))
            }
            CyclePhase.FOLLICULAR -> if (isDark) {
                listOf(Color(0x64C97A42), Color(0x52E896A8), Color(0x464E3B96), Color(0x3D5EB99F))
            } else {
                listOf(Color(0x66FFE0B5), Color(0x52FFD1E0), Color(0x46EDE0FF), Color(0x3ECCF2E4))
            }
            CyclePhase.OVULATORY -> if (isDark) {
                listOf(Color(0x642E9C7B), Color(0x4D4480B8), Color(0x52E2A0B8), Color(0x4251409C))
            } else {
                listOf(Color(0x5EB8F2D8), Color(0x4ECAE6FF), Color(0x48FFE0EC), Color(0x42E5DCFA))
            }
            CyclePhase.LUTEAL -> if (isDark) {
                listOf(
                    if (warmBoost) Color(0x6E9E4168) else if (coolBoost) Color(0x663A468E) else Color(0x686A46B8),
                    if (warmBoost) Color(0x52D47D64) else Color(0x4CE08BB0),
                    Color(0x402B6E7D),
                    Color(0x454B2D7A)
                )
            } else {
                listOf(
                    if (warmBoost) Color(0x5EFFC7CE) else Color(0x58E3D4FF),
                    Color(0x4EFFD6E4),
                    Color(0x3ECCEEE8),
                    Color(0x46F5E5FF)
                )
            }
        }
    }

    val initialMesh = remember {
        bakeAmbientMeshBitmap(bgTop, bgMid, bgBot, targetA, targetB, targetC, targetD, !isLowRam)
    }
    var prevMesh by remember { mutableStateOf<ImageBitmap?>(null) }
    var currMesh by remember { mutableStateOf(initialMesh) }
    var lastKey by remember { mutableStateOf(meshKey) }
    val meshFade = remember { Animatable(1f) }

    LaunchedEffect(meshKey) {
        if (meshKey != lastKey) {
            prevMesh = currMesh
            currMesh = bakeAmbientMeshBitmap(bgTop, bgMid, bgBot, targetA, targetB, targetC, targetD, !isLowRam)
            lastKey = meshKey
            meshFade.snapTo(0f)
            meshFade.animateTo(1f, tween(durationMillis = 1000, easing = FastOutSlowInEasing))
            prevMesh = null
        }
    }

    // Keep animation States (NO `by` delegation in composition scope -> zero 60fps recomposition!)
    val tabDriftState = animateFloatAsState(
        targetValue = tabIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessVeryLow),
        label = "tab_drift"
    )
    val skyAnim = rememberInfiniteTransition(label = "ambient_mesh")
    val driftPhaseState = skyAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLowRam) 22_000 else 15_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_phase"
    )
    val twinkleAState = skyAnim.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_a"
    )
    val twinkleBState = skyAnim.animateFloat(
        initialValue = 0.84f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle_b"
    )

    val driftModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            val drift = driftPhaseState.value - 0.5f
            val sp = scrollProgress().coerceIn(0f, 1.5f)
            val td = (tabDriftState.value - 2f) * 0.04f
            scaleX = 1.24f + drift * 0.05f
            scaleY = 1.24f - drift * 0.04f
            translationX = size.width * (drift * 0.05f - td)
            translationY = size.height * (-sp * 0.06f + drift * 0.03f)
            rotationZ = drift * 2.4f
        }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        prevMesh?.let { oldBmp ->
            Image(
                bitmap = oldBmp,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                filterQuality = FilterQuality.Low,
                modifier = driftModifier
            )
        }
        Image(
            bitmap = currMesh,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.Low,
            modifier = driftModifier.graphicsLayer {
                alpha = meshFade.value
            }
        )

        if (isDark) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sp = scrollProgress().coerceIn(0f, 1.5f)
                val a1 = twinkleAState.value * 0.44f
                val a2 = twinkleBState.value * 0.40f
                val yShift = -sp * 28.dp.toPx()
                starGroupA.forEachIndexed { idx, (nx, ny) ->
                    val r = if (idx % 3 == 0) 2.1f else 1.3f
                    drawCircle(
                        color = KalaColors.StarlightIvory.copy(alpha = a1),
                        radius = r,
                        center = Offset(size.width * nx, (size.height * ny + yShift + size.height) % size.height)
                    )
                }
                if (!isLowRam) {
                    sparkleStars.forEach { (nx, ny) ->
                        val cx = size.width * nx
                        val cy = (size.height * ny + yShift * 1.4f + size.height) % size.height
                        val len = 3.6.dp.toPx()
                        val c = KalaColors.RoseGold.copy(alpha = a1 * 0.65f)
                        drawLine(color = c, start = Offset(cx - len, cy), end = Offset(cx + len, cy), strokeWidth = 0.9.dp.toPx())
                        drawLine(color = c, start = Offset(cx, cy - len), end = Offset(cx, cy + len), strokeWidth = 0.9.dp.toPx())
                    }
                }
                starGroupB.forEachIndexed { idx, (nx, ny) ->
                    val r = if (idx % 4 == 0) 1.9f else 1.2f
                    drawCircle(
                        color = KalaColors.LavenderMuted.copy(alpha = a2),
                        radius = r,
                        center = Offset(size.width * nx, (size.height * ny + yShift * 0.6f + size.height) % size.height)
                    )
                }
            }
        }
    }
}

@Composable
fun MoonPhaseDisk(
    phaseFraction: Double,
    size: Dp,
    modifier: Modifier = Modifier,
    litColor: Color = KalaColors.StarlightIvory,
    darkColor: Color = KalaColors.IndigoCard,
    ringColor: Color? = null,
    dottedRing: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = this.size.minDimension / 2f
        val moonR = if (ringColor != null) outerR * 0.74f else outerR * 0.92f

        if (ringColor != null) {
            drawCircle(
                color = ringColor,
                radius = outerR * 0.94f,
                center = center,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = if (dottedRing) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null
                )
            )
        }

        drawCircle(color = darkColor, radius = moonR, center = center)

        val rect = Rect(
            left = center.x - moonR,
            top = center.y - moonR,
            right = center.x + moonR,
            bottom = center.y + moonR
        )
        val cosPhase = cos(phaseFraction * 2.0 * PI).toFloat()
        val waxing = phaseFraction <= 0.5
        val rx = moonR * abs(cosPhase)
        val ovalTopLeft = Offset(center.x - rx, center.y - moonR)
        val ovalSize = Size(rx * 2f, moonR * 2f)

        if (waxing) {
            drawArc(
                color = litColor,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = rect.topLeft,
                size = rect.size
            )
            drawOval(
                color = if (cosPhase >= 0f) darkColor else litColor,
                topLeft = ovalTopLeft,
                size = ovalSize
            )
        } else {
            drawArc(
                color = litColor,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = rect.topLeft,
                size = rect.size
            )
            drawOval(
                color = if (cosPhase >= 0f) darkColor else litColor,
                topLeft = ovalTopLeft,
                size = ovalSize
            )
        }
    }
}

@Composable
fun HeroLunarOrb(
    prediction: CyclePrediction,
    lunar: LunarSnapshot,
    scrollFraction: () -> Float = { 0f },
    onTapBreathing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseColor = prediction.activePhase.accentColor()
    val orbitTransition = rememberInfiniteTransition(label = "celestial_wheel")
    // Keep animation States (read inside graphicsLayer / drawBehind -> zero 60fps recomposition!)
    val slowOrbitDegState = orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 80_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rot"
    )
    val breathScaleState = orbitTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )
    val breathAlphaState = orbitTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    val totalDays = prediction.expectedCycleLength.coerceIn(21, 45)
    val bleedDays = prediction.expectedBleedLength.coerceIn(2, 9)
    val activeDay = prediction.currentCycleDay.coerceIn(1, totalDays)
    val ovDay = (totalDays - 14).coerceIn(bleedDays + 3, totalDays - 7)
    val fertileRange = (ovDay - 4)..(ovDay + 1)
    val progressPct = ((activeDay.toFloat() / totalDays) * 100f).toInt().coerceIn(1, 100)
    val animatedSweepState = animateFloatAsState(
        targetValue = activeDay.toFloat() / totalDays.toFloat(),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow),
        label = "orb_sweep"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val sf = scrollFraction().coerceIn(0f, 1f)
                val sc = 1f - sf * 0.14f
                scaleX = sc
                scaleY = sc
                translationY = sf * 26.dp.toPx()
                // No parent alpha < 1f here so Skia avoids allocating a fullscreen saveLayer RenderTarget
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(284.dp),
            contentAlignment = Alignment.Center
        ) {
            // 1. Living breathing aura halo (direct radial circle without offscreen alpha RenderNode)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val halo = Brush.radialGradient(
                            colors = listOf(
                                phaseColor.copy(alpha = 0.24f),
                                KalaColors.PhaseLuteal.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension / 2f
                        )
                        onDrawBehind {
                            drawCircle(
                                brush = halo,
                                radius = (size.minDimension / 2f) * breathScaleState.value,
                                alpha = breathAlphaState.value
                            )
                        }
                    }
            )

            // 2. Slowly rotating celestial astrolabe ring (GPU-only rotation)
            Box(
                modifier = Modifier
                    .size(256.dp)
                    .graphicsLayer { rotationZ = slowOrbitDegState.value }
                    .drawWithCache {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 6.dp.toPx()))
                        onDrawBehind {
                            drawCircle(
                                color = KalaColors.LavenderMuted.copy(alpha = 0.22f),
                                radius = r * 0.96f,
                                center = c,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
                            )
                            for (k in 0 until 4) {
                                val ang = k * PI / 2.0
                                val sx = c.x + (r * 0.96f) * cos(ang).toFloat()
                                val sy = c.y + (r * 0.96f) * sin(ang).toFloat()
                                drawCircle(
                                    color = KalaColors.RoseGold.copy(alpha = 0.65f),
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(sx, sy)
                                )
                            }
                        }
                    }
            )

            // 3. Multi-Phase Color Segment Ring + Smooth Progress Arc + Bead Orbit
            Box(
                modifier = Modifier
                    .size(234.dp)
                    .drawWithCache {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f * 0.90f
                        val arcRect = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
                        val bleedSweep = (bleedDays.toFloat() / totalDays) * 360f
                        val fertStartAng = -90f + ((fertileRange.first - 1).toFloat() / totalDays) * 360f
                        val fertSweep = ((fertileRange.last - fertileRange.first + 1).toFloat() / totalDays) * 360f
                        val folStartAng = -90f + bleedSweep
                        val folSweep = (fertStartAng - folStartAng).coerceAtLeast(0f)
                        val lutStartAng = fertStartAng + fertSweep
                        val lutSweep = (270f - lutStartAng).coerceAtLeast(0f)
                        onDrawBehind {
                            // Subtle 4-phase background arc segments
                            drawArc(KalaColors.PhaseMenstrual.copy(alpha = 0.24f), -90f, bleedSweep, false, arcRect.topLeft, arcRect.size, style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(KalaColors.PhaseFollicular.copy(alpha = 0.20f), folStartAng, folSweep, false, arcRect.topLeft, arcRect.size, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(KalaColors.PhaseOvulatory.copy(alpha = 0.26f), fertStartAng, fertSweep, false, arcRect.topLeft, arcRect.size, style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(KalaColors.PhaseLuteal.copy(alpha = 0.20f), lutStartAng, lutSweep, false, arcRect.topLeft, arcRect.size, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))

                            // Live spring-interpolated elapsed arc
                            drawArc(
                                color = phaseColor.copy(alpha = 0.92f),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedSweepState.value,
                                useCenter = false,
                                topLeft = arcRect.topLeft,
                                size = arcRect.size,
                                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                            )

                            for (d in 1..totalDays) {
                                val angleRad = (-90.0 + (d.toDouble() / totalDays) * 360.0) * PI / 180.0
                                val bx = c.x + r * cos(angleRad).toFloat()
                                val by = c.y + r * sin(angleRad).toFloat()
                                val beadPos = Offset(bx, by)
                                when {
                                    d == activeDay -> {
                                        drawCircle(phaseColor.copy(alpha = 0.42f), 10.dp.toPx(), beadPos)
                                        drawCircle(KalaColors.StarlightIvory, 4.4.dp.toPx(), beadPos)
                                    }
                                    d <= bleedDays -> drawCircle(KalaColors.PhaseMenstrual.copy(alpha = 0.88f), 2.3.dp.toPx(), beadPos)
                                    d in fertileRange -> drawCircle(KalaColors.PhaseOvulatory.copy(alpha = 0.88f), 2.3.dp.toPx(), beadPos)
                                    else -> drawCircle(KalaColors.LavenderDim.copy(alpha = 0.42f), 1.3.dp.toPx(), beadPos)
                                }
                            }
                        }
                    }
            )

            // 4. Inner Celestial Medallion (tap flips smoothly between Cycle Day & Live Moon/Tithi!)
            var showMoonFace by remember { mutableStateOf(false) }
            val orbHaptic = LocalHapticFeedback.current
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(184.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(KalaColors.HeroGlassTop, KalaColors.HeroGlassBot)
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            orbHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showMoonFace = !showMoonFace
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                AnimatedContent(
                    targetState = showMoonFace,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.92f)) togetherWith
                            (fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.92f))
                    },
                    label = "hero_orb_flip"
                ) { moonMode ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (!moonMode) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                MoonPhaseDisk(
                                    phaseFraction = lunar.phaseFraction,
                                    size = 12.dp,
                                    litColor = KalaColors.RoseGold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${lunar.illuminationPercent}% • ${lunar.tithiName.replace(" Paksha", "")}",
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = KalaColors.LavenderMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = "Day ${prediction.currentCycleDay}",
                                style = TextStyle(
                                    fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 35.sp,
                                    lineHeight = 36.sp,
                                    letterSpacing = 0.2.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = KalaColors.StarlightIvory
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = prediction.activePhase.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = phaseColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            val countdownLabel = when {
                                prediction.daysUntilNextPeriod > 0 -> "Next phase in ~${prediction.daysUntilNextPeriod}d"
                                prediction.daysUntilNextPeriod == 0 -> "New phase begins today"
                                else -> "Phase window +${-prediction.daysUntilNextPeriod}d"
                            }
                            Text(
                                text = countdownLabel,
                                fontSize = 10.sp,
                                maxLines = 1,
                                color = KalaColors.LavenderMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$progressPct% • Tap for Moon",
                                fontSize = 8.5.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.Medium,
                                color = phaseColor.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(phaseColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        } else {
                            MoonPhaseDisk(
                                phaseFraction = lunar.phaseFraction,
                                size = 30.dp,
                                litColor = KalaColors.RoseGold,
                                ringColor = KalaColors.RoseGold.copy(alpha = 0.35f)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "${lunar.illuminationPercent}% Lit",
                                style = TextStyle(
                                    fontFamily = com.kala.lunar.ui.theme.KalaDisplayFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 24.sp,
                                    lineHeight = 25.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = KalaColors.StarlightIvory
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = lunar.phaseDisplayName,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = KalaColors.RoseGold
                            )
                            Text(
                                text = "${lunar.tithiName} • ${lunar.tithiNumberInPaksha}/15",
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = KalaColors.LavenderMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap for Cycle Day",
                                fontSize = 8.5.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.Medium,
                                color = KalaColors.RoseGold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KalaColors.RoseGold.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class BreathingPattern(val label: String, val inhaleSec: Int, val holdSec: Int, val exhaleSec: Int) {
    FOUR_SEVEN_EIGHT("4-7-8 Calm", 4, 7, 8),
    BOX("Box 4-4-4", 4, 4, 4)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmBreathingOrbModal(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pattern by remember { mutableStateOf(BreathingPattern.FOUR_SEVEN_EIGHT) }
    var isRunning by remember { mutableStateOf(true) }
    var phaseText by remember { mutableStateOf("Inhale gently") }
    var secondsLeft by remember { mutableIntStateOf(pattern.inhaleSec) }
    var targetScale by remember { mutableStateOf(1f) }

    val petalRotTransition = rememberInfiniteTransition(label = "petal_rot")
    val petalSpin by petalRotTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "petal_spin"
    )

    LaunchedEffect(pattern, isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (true) {
            phaseText = "Inhale gently"
            targetScale = 1.0f
            for (s in pattern.inhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            phaseText = "Hold softly"
            targetScale = 1.0f
            for (s in pattern.holdSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
            phaseText = "Exhale slowly"
            targetScale = 0.54f
            for (s in pattern.exhaleSec downTo 1) {
                secondsLeft = s
                delay(1000)
            }
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "breath_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KalaColors.VelvetSurface,
        contentColor = KalaColors.StarlightIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Calm Breathing Orb", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Ease cramps or evening tension with unhurried breath.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BreathingPattern.entries.forEach { p ->
                    FilterChip(
                        selected = pattern == p,
                        onClick = { pattern = p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KalaColors.IndigoElevated,
                            selectedLabelColor = KalaColors.RoseGold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            rotationZ = petalSpin
                        }
                        .drawWithCache {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val r = size.minDimension / 2f * 0.85f
                            val halo = Brush.radialGradient(
                                colors = listOf(KalaColors.PhaseOvulatory.copy(alpha = 0.44f), Color.Transparent),
                                center = c,
                                radius = size.minDimension / 2f
                            )
                            val petalPath = Path().apply {
                                for (k in 0 until 6) {
                                    val ang = k * PI / 3.0
                                    val px = c.x + r * 0.25f * cos(ang).toFloat()
                                    val py = c.y + r * 0.25f * sin(ang).toFloat()
                                    addOval(Rect(px - r * 0.56f, py - r * 0.56f, px + r * 0.56f, py + r * 0.56f))
                                }
                            }
                            onDrawBehind {
                                drawCircle(halo)
                                drawPath(
                                    path = petalPath,
                                    color = KalaColors.PhaseOvulatory.copy(alpha = 0.28f),
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                                drawCircle(
                                    color = KalaColors.IndigoCard.copy(alpha = 0.9f),
                                    radius = r * 0.66f,
                                    center = c
                                )
                                drawCircle(
                                    color = KalaColors.PhaseOvulatory.copy(alpha = 0.85f),
                                    radius = r * 0.66f,
                                    center = c,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$secondsLeft",
                        fontFamily = FontFamily.Serif,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = KalaColors.StarlightIvory
                    )
                    Text(phaseText, style = MaterialTheme.typography.bodyMedium, color = KalaColors.PhaseOvulatory)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.IndigoElevated),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isRunning) "Pause" else "Resume", color = KalaColors.StarlightIvory)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = KalaColors.RoseGold),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Done", color = KalaColors.ObsidianBg)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
