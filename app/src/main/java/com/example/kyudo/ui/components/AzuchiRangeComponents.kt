package com.example.kyudo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.kyudo.model.ShotResult
import com.example.kyudo.model.TargetSpec
import com.example.kyudo.model.WindState
import com.example.ui.theme.AzuchiEarthDark
import com.example.ui.theme.AzuchiEarthMid
import com.example.ui.theme.AzuchiSandFloor
import com.example.ui.theme.CedarWood
import com.example.ui.theme.CedarWoodDark
import com.example.ui.theme.SumiInk
import com.example.ui.theme.TokutenBlue
import com.example.ui.theme.VermilionRed
import com.example.ui.theme.WashiCream
import com.example.ui.theme.WashiPaperCard
import com.example.ui.theme.ZanshinGold
import com.example.ui.theme.ZanshinGoldBright
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class BowDrawPhase {
    IDLE,
    DRAWING,
    SWEET_SPOT_FOCUS,
    OVERDRAW_TREMOR,
    IN_FLIGHT
}

data class BowDrawRenderState(
    val phase: BowDrawPhase = BowDrawPhase.IDLE,
    val aimX: Float = 0f,
    val aimY: Float = 0f,
    val holdSeconds: Float = 0f,
    val focusRingProgress: Float = 0f,
    val reticleRadiusUnits: Float = 18f,
    val flightProgress: Float = 0f,
    val flightTargetX: Float = 0f,
    val flightTargetY: Float = 0f
)

/**
 * Shared state holder connecting the bottom Thumb Draw Pad and the middle Azuchi Target Canvas
 * at a smooth 60fps animation loop.
 */
@Composable
fun rememberBowDrawController(
    enabled: Boolean,
    wind: WindState,
    onShotLanded: (rawAimX: Float, rawAimY: Float) -> Unit
): Pair<BowDrawRenderState, Modifier> {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isHolding by remember { mutableStateOf(false) }
    var dragAimX by remember { mutableFloatStateOf(0f) }
    var dragAimY by remember { mutableFloatStateOf(0f) }
    var jitterX by remember { mutableFloatStateOf(0f) }
    var jitterY by remember { mutableFloatStateOf(0f) }
    var holdSeconds by remember { mutableFloatStateOf(0f) }
    var sweetSpotHapticTriggered by remember { mutableStateOf(false) }
    var drawStartNanos by remember { mutableLongStateOf(0L) }

    val flightAnim = remember { Animatable(0f) }
    var isFlying by remember { mutableStateOf(false) }
    var committedAimX by remember { mutableFloatStateOf(0f) }
    var committedAimY by remember { mutableFloatStateOf(0f) }

    // 60fps frame loop while holding the bow draw
    LaunchedEffect(isHolding) {
        if (!isHolding) {
            holdSeconds = 0f
            jitterX = 0f
            jitterY = 0f
            sweetSpotHapticTriggered = false
            return@LaunchedEffect
        }
        drawStartNanos = 0L
        while (isHolding) {
            withFrameNanos { frameNanos ->
                if (drawStartNanos == 0L) drawStartNanos = frameNanos
                val elapsedSec = (frameNanos - drawStartNanos) / 1_000_000_000f
                holdSeconds = elapsedSec

                // Sweet spot window: 0.85s .. 2.35s (1.5-second Zanshin Focus sweet spot)
                when {
                    elapsedSec < 0.85f -> {
                        // Gentle breathing settle during initial draw (0..0.85s)
                        val settleFactor = 1f - (elapsedSec / 0.85f).coerceIn(0f, 1f)
                        val amp = 14f * settleFactor + 1.8f
                        jitterX = sin(elapsedSec * 7.2f) * amp * 0.65f
                        jitterY = cos(elapsedSec * 5.4f) * amp
                    }
                    elapsedSec <= 2.35f -> {
                        // 1.5-second "Focus" sweet spot (ring turns gold, serene micro-breathing)
                        if (!sweetSpotHapticTriggered) {
                            sweetSpotHapticTriggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        jitterX = sin(elapsedSec * 3.2f) * 1.1f
                        jitterY = cos(elapsedSec * 2.7f) * 1.1f
                    }
                    else -> {
                        // Holding past the 1.5s sweet spot adds progressive hand tremor
                        val overSec = elapsedSec - 2.35f
                        val tremorAmp = (3.5f + overSec * 14.5f).coerceAtMost(38f)
                        jitterX = (sin(elapsedSec * 29f) * 0.6f + cos(elapsedSec * 43f) * 0.4f) * tremorAmp
                        jitterY = (cos(elapsedSec * 31f) * 0.6f + sin(elapsedSec * 37f) * 0.4f) * tremorAmp
                    }
                }
            }
        }
    }

    val currentPhase = when {
        isFlying -> BowDrawPhase.IN_FLIGHT
        !isHolding -> BowDrawPhase.IDLE
        holdSeconds < 0.85f -> BowDrawPhase.DRAWING
        holdSeconds <= 2.35f -> BowDrawPhase.SWEET_SPOT_FOCUS
        else -> BowDrawPhase.OVERDRAW_TREMOR
    }

    val focusProgress = when (currentPhase) {
        BowDrawPhase.IDLE -> 0f
        BowDrawPhase.DRAWING -> (holdSeconds / 0.85f).coerceIn(0f, 1f)
        BowDrawPhase.SWEET_SPOT_FOCUS -> 1f - ((holdSeconds - 0.85f) / 1.5f).coerceIn(0f, 1f)
        BowDrawPhase.OVERDRAW_TREMOR -> 1f
        BowDrawPhase.IN_FLIGHT -> 0f
    }

    val reticleRadius = when (currentPhase) {
        BowDrawPhase.IDLE -> 16f
        BowDrawPhase.DRAWING -> 26f - (holdSeconds / 0.85f).coerceIn(0f, 1f) * 17f
        BowDrawPhase.SWEET_SPOT_FOCUS -> 8.5f
        BowDrawPhase.OVERDRAW_TREMOR -> (10f + (holdSeconds - 2.35f) * 8f).coerceAtMost(28f)
        BowDrawPhase.IN_FLIGHT -> 8f
    }

    val liveAimX = (dragAimX + jitterX).coerceIn(-135f, 135f)
    val liveAimY = (dragAimY + jitterY).coerceIn(-135f, 135f)

    val touchModifier = Modifier.pointerInput(enabled, isFlying) {
        if (!enabled || isFlying) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            // Begin bow draw centered at (0, 0) with slight natural initial offset
            dragAimX = 0f
            dragAimY = 0f
            isHolding = true

            // Relative drag sensitivity: full pad swipe shifts reticle smoothly across target grid
            val sensitivity = 0.72f
            do {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull()
                if (change != null && change.pressed) {
                    val delta = change.positionChange()
                    dragAimX = (dragAimX + delta.x * sensitivity).coerceIn(-125f, 125f)
                    dragAimY = (dragAimY + delta.y * sensitivity).coerceIn(-125f, 125f)
                    change.consume()
                }
            } while (event.changes.any { it.pressed })

            // Finger released -> Fire arrow!
            if (isHolding) {
                val finalRawX = (dragAimX + jitterX).coerceIn(-135f, 135f)
                val finalRawY = (dragAimY + jitterY).coerceIn(-135f, 135f)
                isHolding = false
                committedAimX = finalRawX
                committedAimY = finalRawY
                isFlying = true

                scope.launch {
                    flightAnim.snapTo(0f)
                    flightAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    )
                    // Arrow impacts target/azuchi -> Haptic feedback + score evaluation
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isFlying = false
                    onShotLanded(committedAimX, committedAimY)
                }
            }
        }
    }

    val renderState = BowDrawRenderState(
        phase = currentPhase,
        aimX = liveAimX,
        aimY = liveAimY,
        holdSeconds = holdSeconds,
        focusRingProgress = focusProgress,
        reticleRadiusUnits = reticleRadius,
        flightProgress = flightAnim.value,
        flightTargetX = committedAimX + wind.deflectionX,
        flightTargetY = committedAimY + wind.deflectionY
    )

    return renderState to touchModifier
}

/**
 * Compact directional wind gauge showing rotated arrow icon and wind speed in m/s.
 */
@Composable
fun DirectionalWindGauge(
    wind: WindState,
    modifier: Modifier = Modifier
) {
    val angleDegrees = Math.toDegrees(wind.angleRad.toDouble()).toFloat()
    val isCalm = wind.speedMps < 0.05f
    Surface(
        modifier = modifier.testTag("wind_gauge_badge"),
        shape = RoundedCornerShape(10.dp),
        color = WashiPaperCard,
        border = BorderStroke(1.dp, CedarWood.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isCalm) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(CedarWood.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Wind direction ${wind.directionLabel}",
                        tint = if (wind.speedMps >= 5.0f) VermilionRed else SumiInk,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(angleDegrees)
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
            }
            Column {
                Text(
                    text = String.format(Locale.US, "%.1f m/s", wind.speedMps),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (wind.speedMps >= 5.0f) VermilionRed else SumiInk
                )
                Text(
                    text = wind.directionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = CedarWoodDark
                )
            }
        }
    }
}

/**
 * Compose Canvas rendering the dark earthen sandbank (azuchi), the centered archery target
 * (100cm 5-color Tokuten-mato, 36cm Kasumi-mato, or shrunk 24cm Izume target),
 * pinned arrows, smooth arrow flight animation, wind drift preview line, and live aiming reticle.
 */
@Composable
fun AzuchiTargetCanvas(
    targetSpec: TargetSpec,
    pinnedShots: List<ShotResult>,
    drawState: BowDrawRenderState,
    wind: WindState,
    showWindDriftIndicator: Boolean,
    showIzumeShrunkBanner: Boolean,
    bannerText: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, CedarWood, RoundedCornerShape(16.dp))
            .testTag("azuchi_target_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Coordinate grid conversion: 145 normalized units fit half of the shorter canvas dimension
            val minDim = minOf(w, h)
            val pxPerUnit = (minDim * 0.44f) / 100f

            // 1. Azuchi dark earthen sandbank backdrop with cedar timber framing
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AzuchiEarthDark,
                        AzuchiEarthMid,
                        AzuchiEarthDark,
                        AzuchiSandFloor
                    )
                ),
                size = size
            )

            // Top cedar beam shadow & bottom sand mound ridge
            drawRect(
                color = CedarWoodDark.copy(alpha = 0.7f),
                topLeft = Offset(0f, 0f),
                size = Size(w, 16f)
            )
            drawLine(
                color = CedarWood.copy(alpha = 0.55f),
                start = Offset(0f, h * 0.84f),
                end = Offset(w, h * 0.84f),
                strokeWidth = 3f
            )

            // Subtle earthen texture contour lines on the azuchi bank
            for (i in 1..5) {
                val yLine = h * (0.15f + i * 0.12f)
                drawLine(
                    color = Color.White.copy(alpha = 0.04f),
                    start = Offset(w * 0.06f, yLine),
                    end = Offset(w * 0.94f, yLine),
                    strokeWidth = 2f
                )
            }

            // 2. Target shadow on earthen bank
            val targetRadiusPx = targetSpec.radiusUnits * pxPerUnit
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = targetRadiusPx + 6f,
                center = Offset(cx + 4f, cy + 7f)
            )

            // If shrunk to 24 cm Izume, draw a faint dashed ghost ring of the original 36 cm (58 unit) target
            if (targetSpec == TargetSpec.IZUME_24CM) {
                drawCircle(
                    color = VermilionRed.copy(alpha = 0.45f),
                    radius = 58f * pxPerUnit,
                    center = Offset(cx, cy),
                    style = Stroke(
                        width = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            // 3. Draw Target Face
            if (targetSpec.isRingScoring) {
                // Stage 1: 5-color Tokuten-mato (radius = 100 units)
                // r <= 100 White (3), r <= 80 Black (5), r <= 60 Blue (7), r <= 40 Red (9), r <= 20 Gold (10)
                drawCircle(color = WashiCream, radius = 100f * pxPerUnit, center = Offset(cx, cy))
                drawCircle(color = SumiInk, radius = 80f * pxPerUnit, center = Offset(cx, cy))
                drawCircle(color = TokutenBlue, radius = 60f * pxPerUnit, center = Offset(cx, cy))
                drawCircle(color = VermilionRed, radius = 40f * pxPerUnit, center = Offset(cx, cy))
                drawCircle(color = ZanshinGoldBright, radius = 20f * pxPerUnit, center = Offset(cx, cy))

                // Crisp ring dividers
                for (rUnit in listOf(20f, 40f, 60f, 80f, 100f)) {
                    drawCircle(
                        color = SumiInk.copy(alpha = 0.35f),
                        radius = rUnit * pxPerUnit,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5f)
                    )
                }
                // Center pinpoint cross
                drawLine(
                    color = SumiInk.copy(alpha = 0.55f),
                    start = Offset(cx - 5f, cy),
                    end = Offset(cx + 5f, cy),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = SumiInk.copy(alpha = 0.55f),
                    start = Offset(cx, cy - 5f),
                    end = Offset(cx, cy + 5f),
                    strokeWidth = 1.5f
                )
            } else {
                // Stage 2: Concentric Black-and-White Kasumi-mato (radius = 58 for 36cm, or 38 for 24cm Izume)
                val R = targetRadiusPx
                // Authentic Kasumi-mato proportions: outer black rim, white ring, black ring, white ring, black center bullseye
                drawCircle(color = SumiInk, radius = R, center = Offset(cx, cy))
                drawCircle(color = WashiCream, radius = R * 0.82f, center = Offset(cx, cy))
                drawCircle(color = SumiInk, radius = R * 0.60f, center = Offset(cx, cy))
                drawCircle(color = WashiCream, radius = R * 0.38f, center = Offset(cx, cy))
                drawCircle(color = SumiInk, radius = R * 0.18f, center = Offset(cx, cy))
                // Outer cedar rim highlight
                drawCircle(
                    color = CedarWoodLightColor,
                    radius = R,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f)
                )
            }

            // 4. Pinned arrows on target or azuchi
            pinnedShots.forEach { shot ->
                val pinX = cx + shot.x * pxPerUnit
                val pinY = cy + shot.y * pxPerUnit
                drawPinnedArrow(
                    impact = Offset(pinX, pinY),
                    isPlayer = shot.isPlayer
                )
            }

            // 5. Smooth in-flight arrow animation
            if (drawState.phase == BowDrawPhase.IN_FLIGHT) {
                val p = drawState.flightProgress.coerceIn(0f, 1f)
                val destX = cx + drawState.flightTargetX * pxPerUnit
                val destY = cy + drawState.flightTargetY * pxPerUnit
                val startX = cx + (drawState.flightTargetX * 0.35f) * pxPerUnit
                val startY = h * 0.96f
                // Parabolic arc height during arrow flight
                val arcLift = sin(p * Math.PI.toFloat()) * 42f
                val curX = startX + (destX - startX) * p
                val curY = startY + (destY - startY) * p - arcLift
                val tailY = curY + (1f - p * 0.65f) * 58f
                val tailX = curX - (destX - startX) * 0.12f

                // In-flight bamboo shaft
                drawLine(
                    color = Color(0xFFD7B377),
                    start = Offset(tailX, tailY),
                    end = Offset(curX, curY),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                // Fletching feathers
                drawCircle(
                    color = VermilionRed,
                    radius = 5.5f,
                    center = Offset(tailX, tailY)
                )
            }

            // 6. Live Aiming Reticle & Optional Wind Drift Indicator while holding Thumb Draw Pad
            if (drawState.phase == BowDrawPhase.DRAWING ||
                drawState.phase == BowDrawPhase.SWEET_SPOT_FOCUS ||
                drawState.phase == BowDrawPhase.OVERDRAW_TREMOR
            ) {
                val aimPxX = cx + drawState.aimX * pxPerUnit
                val aimPxY = cy + drawState.aimY * pxPerUnit

                // Optional Wind Drift Indicator (Dojo Practice toggle)
                if (showWindDriftIndicator) {
                    val driftPxX = cx + (drawState.aimX + wind.deflectionX) * pxPerUnit
                    val driftPxY = cy + (drawState.aimY + wind.deflectionY) * pxPerUnit
                    drawLine(
                        color = ZanshinGoldBright.copy(alpha = 0.85f),
                        start = Offset(aimPxX, aimPxY),
                        end = Offset(driftPxX, driftPxY),
                        strokeWidth = 2.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f)
                    )
                    drawCircle(
                        color = ZanshinGoldBright.copy(alpha = 0.85f),
                        radius = 5f,
                        center = Offset(driftPxX, driftPxY)
                    )
                }

                val reticleColor = when (drawState.phase) {
                    BowDrawPhase.SWEET_SPOT_FOCUS -> ZanshinGoldBright
                    BowDrawPhase.OVERDRAW_TREMOR -> VermilionRed
                    else -> WashiCream
                }
                val ringRadiusPx = (drawState.reticleRadiusUnits * pxPerUnit).coerceAtLeast(10f)

                // Outer dark contrast halo
                drawCircle(
                    color = Color.Black.copy(alpha = 0.55f),
                    radius = ringRadiusPx + 2f,
                    center = Offset(aimPxX, aimPxY),
                    style = Stroke(width = 4f)
                )
                // Main breathing/focus ring
                drawCircle(
                    color = reticleColor,
                    radius = ringRadiusPx,
                    center = Offset(aimPxX, aimPxY),
                    style = Stroke(width = 3f)
                )
                // Crosshair ticks
                val crossLen = 10f
                drawLine(
                    color = reticleColor,
                    start = Offset(aimPxX - crossLen, aimPxY),
                    end = Offset(aimPxX + crossLen, aimPxY),
                    strokeWidth = 2f
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(aimPxX, aimPxY - crossLen),
                    end = Offset(aimPxX, aimPxY + crossLen),
                    strokeWidth = 2f
                )
                // Center aim dot
                drawCircle(
                    color = reticleColor,
                    radius = 3.2f,
                    center = Offset(aimPxX, aimPxY)
                )
            }
        }

        // Top Overlay: Vermilion Izume Shrunk Target Banner (Sudden-Death Rounds 3-4+)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIzumeShrunkBanner) {
                Surface(
                    color = VermilionRed,
                    shape = RoundedCornerShape(8.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.testTag("izume_shrunk_banner")
                ) {
                    Text(
                        text = stringResource(R.string.izume_shrunk_banner),
                        color = WashiCream,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Target scale badge & arrow legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SumiInk.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = targetSpec.title,
                        color = WashiCream,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (pinnedShots.isNotEmpty()) {
                    Surface(
                        color = SumiInk.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(VermilionRed)
                            )
                            Text(
                                text = " You  ",
                                color = WashiCream,
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (pinnedShots.any { !it.isPlayer }) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(TokutenBlue)
                                )
                                Text(
                                    text = " Rival",
                                    color = WashiCream,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom overlay inside canvas: last shot feedback banner
        if (!bannerText.isNullOrBlank()) {
            Surface(
                color = SumiInk.copy(alpha = 0.85f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = bannerText,
                    color = WashiCream,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private val CedarWoodLightColor = Color(0xFFB68362)

private fun DrawScope.drawPinnedArrow(
    impact: Offset,
    isPlayer: Boolean
) {
    val tailOffset = if (isPlayer) Offset(14f, -15f) else Offset(-14f, -15f)
    val tailEnd = impact + tailOffset

    // Impact pinhole shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.7f),
        radius = 5.5f,
        center = impact
    )
    // Bamboo shaft
    drawLine(
        color = if (isPlayer) Color(0xFFE6C280) else Color(0xFFA8B8C8),
        start = impact,
        end = tailEnd,
        strokeWidth = 3.2f,
        cap = StrokeCap.Round
    )
    // Fletching crest
    val featherColor = if (isPlayer) VermilionRed else TokutenBlue
    drawCircle(
        color = featherColor,
        radius = 5.2f,
        center = tailEnd
    )
    drawCircle(
        color = WashiCream,
        radius = 2.2f,
        center = impact
    )
}

/**
 * Dedicated Thumb Draw Pad (bottom 30% of screen):
 * Clearly outlined touch zone labeled "HOLD & DRAG TO DRAW" with a circular draw/focus ring meter.
 */
@Composable
fun ThumbDrawPad(
    drawState: BowDrawRenderState,
    touchModifier: Modifier,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when (drawState.phase) {
        BowDrawPhase.SWEET_SPOT_FOCUS -> ZanshinGoldBright
        BowDrawPhase.OVERDRAW_TREMOR -> VermilionRed
        BowDrawPhase.DRAWING -> CedarWood
        else -> CedarWood.copy(alpha = 0.85f)
    }

    val statusText = when (drawState.phase) {
        BowDrawPhase.IDLE -> stringResource(R.string.thumb_pad_prompt)
        BowDrawPhase.DRAWING -> "DRAWING YUMI... SETTLE YOUR BREATH"
        BowDrawPhase.SWEET_SPOT_FOCUS -> stringResource(R.string.thumb_pad_focus)
        BowDrawPhase.OVERDRAW_TREMOR -> stringResource(R.string.thumb_pad_tremor)
        BowDrawPhase.IN_FLIGHT -> "HANARE — ARROW IN FLIGHT"
    }

    val statusColor = when (drawState.phase) {
        BowDrawPhase.SWEET_SPOT_FOCUS -> ZanshinGold
        BowDrawPhase.OVERDRAW_TREMOR -> VermilionRed
        else -> SumiInk
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(touchModifier)
            .testTag("thumb_draw_pad"),
        shape = RoundedCornerShape(18.dp),
        color = WashiPaperCard,
        border = BorderStroke(2.5.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Circular draw/focus ring meter + bowstring guide drawn in Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val meterRadius = (minOf(size.width, size.height) * 0.34f).coerceAtLeast(32f)

                // Subtle dojo tatami grid guides inside pad
                drawLine(
                    color = CedarWood.copy(alpha = 0.16f),
                    start = Offset(cx - meterRadius * 1.8f, cy),
                    end = Offset(cx + meterRadius * 1.8f, cy),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
                drawLine(
                    color = CedarWood.copy(alpha = 0.16f),
                    start = Offset(cx, cy - meterRadius * 1.2f),
                    end = Offset(cx, cy + meterRadius * 1.2f),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )

                // Outer meter track
                drawCircle(
                    color = CedarWood.copy(alpha = 0.22f),
                    radius = meterRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f)
                )

                // Active Draw / Focus ring arc
                val ringColor = when (drawState.phase) {
                    BowDrawPhase.SWEET_SPOT_FOCUS -> ZanshinGoldBright
                    BowDrawPhase.OVERDRAW_TREMOR -> VermilionRed
                    else -> CedarWood
                }
                val sweep = when (drawState.phase) {
                    BowDrawPhase.IDLE -> 360f
                    BowDrawPhase.DRAWING -> 360f * drawState.focusRingProgress
                    BowDrawPhase.SWEET_SPOT_FOCUS -> 360f * drawState.focusRingProgress
                    BowDrawPhase.OVERDRAW_TREMOR -> 360f
                    BowDrawPhase.IN_FLIGHT -> 0f
                }

                if (drawState.phase != BowDrawPhase.IDLE) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(cx - meterRadius, cy - meterRadius),
                        size = Size(meterRadius * 2f, meterRadius * 2f),
                        style = Stroke(width = 7f, cap = StrokeCap.Round)
                    )
                }

                // Thumb offset indicator dot inside meter
                val thumbDotX = cx + (drawState.aimX / 135f) * (meterRadius * 0.75f)
                val thumbDotY = cy + (drawState.aimY / 135f) * (meterRadius * 0.75f)
                drawCircle(
                    color = ringColor.copy(alpha = if (enabled) 0.88f else 0.35f),
                    radius = if (drawState.phase == BowDrawPhase.SWEET_SPOT_FOCUS) 11f else 8f,
                    center = Offset(thumbDotX, thumbDotY)
                )
            }

            // Top label inside Thumb Draw Pad
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor,
                    letterSpacing = 0.8.sp
                )
            }

            // Bottom helper caption inside Thumb Draw Pad
            Row(
                modifier = Modifier.align(Alignment.BottomCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Relative Offset Aim • 1.5s Gold Sweet Spot • Release to Shoot",
                    style = MaterialTheme.typography.labelSmall,
                    color = CedarWoodDark
                )
            }
        }
    }
}
