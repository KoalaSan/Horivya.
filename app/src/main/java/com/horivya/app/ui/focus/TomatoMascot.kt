package com.horivya.app.ui.focus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.ui.common.LocalAnimationsEnabled
import com.horivya.app.ui.common.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How Tomi, Horivya's tomato, feels right now. One mood per Pomodoro situation. */
enum class TomatoMood {
    /** No session running: he breathes calmly and blinks now and then. */
    Idle,

    /** A work phase is running: gentle sway, determined brows, wandering gaze. */
    Focusing,

    /** A break is running: eyes closed, relaxed, a sleepy "Z" bubble floats by. */
    Break,

    /** A phase just finished: happy hop with sparkles, then a rest before repeating. */
    Completed,

    /** The timer is paused: completely still, asleep, head tilted. */
    Paused,
}

/**
 * Tomi, Horivya's own tomato mascot, drawn from scratch in Compose Canvas as a
 * pseudo-3D character (sphere shading, specular, rim light, parallax face/leaves;
 * drag to turn him, he springs back): a round
 * soft pink-red tomato with a green leafy calyx, cheeks and a shine. No image assets
 * and no extra dependencies; the drawing scales to whatever square [modifier] gives
 * it (a `Modifier.size(180.dp)` is a good Pomodoro size), and the fixed palette reads
 * on both light and dark themes.
 *
 * [timerText], when passed, is shown in tabular figures right under Tomi and takes
 * its space from the height [modifier] allows, so `Modifier.size(200.dp)` is the
 * whole component, text included. The text keeps its own semantics and is not a live
 * region, so a per-second countdown is never announced unprompted; Tomi himself
 * carries a localized content description per [mood] (his name is
 * `R.string.tomato_mascot_name`).
 *
 * Motion honours [rememberAnimationsEnabled] (the user's preference and the system
 * "remove animations" / `ANIMATOR_DURATION_SCALE == 0` setting): with animations off
 * — and always in [TomatoMood.Paused] — no animation clock runs at all and each mood
 * is a static, finished pose. When animations run, a single phase value is read only
 * in the draw phase, so frames redraw the canvas without recomposing the screen.
 *
 * Integrating it into the Pomodoro (Focus) screen, mapping the existing focus state
 * (`com.horivya.app.focus.FocusPhase`):
 * ```
 * val mood = when {
 *     state.isPaused -> TomatoMood.Paused
 *     state.isRunning && state.phase == FocusPhase.WORK -> TomatoMood.Focusing
 *     state.isRunning -> TomatoMood.Break
 *     state.hasPending -> TomatoMood.Completed // phase finished, next one waiting
 *     else -> TomatoMood.Idle
 * }
 * TomatoMascot(
 *     mood = mood,
 *     modifier = Modifier.size(200.dp),
 *     timerText = remainingText, // e.g. "24:59"; omit to show Tomi alone
 * )
 * ```
 * If the celebration should last only a few seconds instead of while the next phase
 * waits, hold a short-lived flag in the screen and map it to [TomatoMood.Completed].
 *
 * Glance widgets: this component does not fit there — Glance renders RemoteViews and
 * has no Compose Canvas, only bitmap/drawable images. A widget Tomi would need a
 * static vector drawable (one per mood) or a pre-rendered bitmap; not forced here.
 */
@Composable
fun TomatoMascot(
    mood: TomatoMood,
    modifier: Modifier = Modifier,
    timerText: String? = null,
    progress: Float? = null,
) {
    val animationsEnabled = rememberAnimationsEnabled()
    // One looping 0..1 phase drives every mood; the pose maths lives in the draw
    // phase. A cancellable Animatable (not an infinite transition) so a still Tomi
    // runs no animation clock and Compose tests can always reach idle.
    val phase = remember { Animatable(0f) }
    // Pseudo-3D orientation: drag turns Tomi (yaw -1..1, pitch -1..1); on release
    // he springs back with a little overshoot. Read only in the draw phase.
    val yaw = remember { Animatable(0f) }
    val pitch = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(mood, animationsEnabled) {
        if (!animationsEnabled || mood == TomatoMood.Paused) {
            phase.snapTo(0f)
            return@LaunchedEffect
        }
        val cycleMillis = when (mood) {
            TomatoMood.Idle -> 3_600
            TomatoMood.Focusing -> 4_800
            TomatoMood.Break -> 4_200
            TomatoMood.Completed -> 1_400
            TomatoMood.Paused -> 0 // unreachable: handled above
        }
        while (true) {
            phase.animateTo(1f, tween(cycleMillis, easing = LinearEasing))
            phase.snapTo(0f)
            // The celebration hop rests between repeats instead of bouncing forever.
            if (mood == TomatoMood.Completed) delay(1_000)
        }
    }

    val description = stringResource(
        when (mood) {
            TomatoMood.Idle -> R.string.tomato_mascot_idle
            TomatoMood.Focusing -> R.string.tomato_mascot_focusing
            TomatoMood.Break -> R.string.tomato_mascot_break
            TomatoMood.Completed -> R.string.tomato_mascot_completed
            TomatoMood.Paused -> R.string.tomato_mascot_paused
        },
        stringResource(R.string.tomato_mascot_name),
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val timerReserve = if (timerText != null) 40.dp else 0.dp
        val widthBound = if (maxWidth == Dp.Infinity) DefaultSize else maxWidth
        val heightBound = if (maxHeight == Dp.Infinity) widthBound + timerReserve else maxHeight
        val side = minOf(widthBound, (heightBound - timerReserve).coerceAtLeast(48.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(side)
                    .semantics { contentDescription = description }
                    .pointerInput(animationsEnabled) {
                        if (!animationsEnabled) return@pointerInput
                        val tracker = VelocityTracker()
                        detectDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onDragEnd = {
                                val velocity = tracker.calculateVelocity()
                                scope.launch {
                                    // Inertia: fling a touch further, then spring home.
                                    val fling = (yaw.value + velocity.x / 4000f).coerceIn(-1f, 1f)
                                    yaw.animateTo(fling, tween(160))
                                    yaw.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 120f))
                                }
                                scope.launch {
                                    pitch.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 120f))
                                }
                            },
                            onDragCancel = {
                                scope.launch { yaw.animateTo(0f, spring(dampingRatio = 0.6f)) }
                                scope.launch { pitch.animateTo(0f, spring(dampingRatio = 0.6f)) }
                            },
                        ) { change, drag ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            scope.launch {
                                yaw.snapTo((yaw.value + drag.x / size.width * 1.6f).coerceIn(-1f, 1f))
                                pitch.snapTo((pitch.value + drag.y / size.height * 1.2f).coerceIn(-0.7f, 0.7f))
                            }
                        }
                    },
            ) {
                drawTomato(mood, phase.value, yaw.value, pitch.value, progress)
            }
            if (timerText != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

private val DefaultSize = 160.dp

// Tomi's own palette: soft pink-red body, leafy greens, warm brown face. Fixed on
// purpose (mascot identity), chosen to sit well on light and dark surfaces alike.
private val BodyLight = Color(0xFFFF9D8A)
private val BodyMid = Color(0xFFFF7A6B)
private val BodyDeep = Color(0xFFF2554F)
private val BodyShade = Color(0xFFD93B3B)
private val Cheek = Color(0xFFFF6B81)
private val LeafLight = Color(0xFF63B45E)
private val LeafMid = Color(0xFF4C9A52)
private val LeafDeep = Color(0xFF35713F)
private val FaceInk = Color(0xFF4A2C2A)
private val Sparkle = Color(0xFFFFC24B)
private val BubbleInk = Color(0xFF5B7A6F)

/**
 * Draws Tomi for [mood] at loop position [phase] (0..1). Every pose is complete at
 * phase 0, so the static (animations-off / paused) drawing is the same character,
 * just still; animation only adds offsets around that pose.
 */
private fun DrawScope.drawTomato(mood: TomatoMood, phase: Float, yaw: Float = 0f, pitch: Float = 0f, progress: Float? = null) {
    val u = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val wave = sin(2f * PI.toFloat() * phase) // -1..1, smooth across the loop seam
    val hop = if (mood == TomatoMood.Completed) sin(PI.toFloat() * phase) else 0f

    // Slow turntable sway per phase plus the user's drag yaw; pitch nods him.
    val autoYaw = when (mood) {
        TomatoMood.Idle -> 0.18f * wave
        TomatoMood.Focusing -> 0.30f * sin(2f * PI.toFloat() * phase - 0.6f)
        TomatoMood.Break -> 0.12f * wave
        TomatoMood.Completed -> 0.35f * wave
        TomatoMood.Paused -> 0f
    }
    val turn = (autoYaw + yaw).coerceIn(-1f, 1f)

    // Ground shadow: shrinks and fades as the celebration hop lifts him.
    // Layered contact shadow: wide soft penumbra + tight dark core.
    for ((w, a) in listOf(0.66f to 0.05f, 0.52f to 0.09f, 0.38f to 0.14f)) {
        val sw = w * u * (1f - 0.25f * hop)
        drawOval(
            color = Color.Black.copy(alpha = a * (1f - 0.45f * hop)),
            topLeft = Offset(cx - sw / 2f + turn * 0.02f * u, cy + 0.415f * u),
            size = Size(sw, 0.075f * u),
        )
    }

    val nod = pitch + when (mood) {
        TomatoMood.Focusing -> 0.06f * cos(2f * PI.toFloat() * phase)
        TomatoMood.Break -> 0.10f + 0.05f * wave
        else -> 0f
    }
    val swayDegrees = when (mood) {
        TomatoMood.Idle -> 0.7f * wave
        TomatoMood.Focusing -> 2.2f * wave
        TomatoMood.Break -> 1.1f * wave
        TomatoMood.Completed -> 2f * wave
        TomatoMood.Paused -> 3f // asleep head tilt, held still
    } + turn * 3f
    val breath = when (mood) {
        TomatoMood.Idle -> 0.015f * wave
        TomatoMood.Focusing -> 0.008f * wave
        TomatoMood.Break -> 0.02f * wave
        TomatoMood.Completed -> 0.04f * hop
        TomatoMood.Paused -> 0f
    }
    val ground = Offset(cx, cy + 0.44f * u)

    translate(top = -0.07f * u * hop) {
        rotate(degrees = swayDegrees, pivot = ground) {
            // Squash on landing, stretch at the top of the celebration hop.
            val squash = if (mood == TomatoMood.Completed) {
                val land = (1f - hop).let { it * it } * if (phase < 0.5f) 0f else 1f
                0.10f * land - 0.06f * hop
            } else 0f
            scale(
                scaleX = (1f - breath * 0.6f + squash) * (1f - 0.10f * abs(turn)),
                scaleY = 1f + breath - squash,
                pivot = ground,
            ) {
                drawFeetAndArms(mood, u, cx, cy, turn)
                drawBody(u, cx, cy, turn, nod)
                drawLeaves(mood, phase, u, cx, cy, turn, nod)
                drawFace(mood, phase, u, cx, cy, turn, nod, progress)
            }
        }
    }

    // Extras float outside the body transform so they stay upright while he sways.
    when (mood) {
        TomatoMood.Break -> {
            drawSleepBubble(cx + 0.38f * u, cy - (0.34f + 0.04f * sin(PI.toFloat() * phase)) * u, 0.085f * u)
            val second = (phase + 0.5f) % 1f
            drawSleepBubble(cx + 0.27f * u, cy - (0.43f + 0.03f * sin(PI.toFloat() * second)) * u, 0.05f * u)
        }
        TomatoMood.Paused -> drawSleepBubble(cx + 0.38f * u, cy - 0.34f * u, 0.075f * u)
        TomatoMood.Completed -> drawSparkles(phase, u, cx, cy)
        TomatoMood.Idle, TomatoMood.Focusing -> Unit
    }
}

private fun DrawScope.drawFeetAndArms(mood: TomatoMood, u: Float, cx: Float, cy: Float, turn: Float = 0f) {
    // Little feet peeking out under the body.
    for (sideSign in listOf(-1f, 1f)) {
        drawOval(
            color = BodyShade,
            topLeft = Offset(cx + sideSign * 0.17f * u - 0.085f * u, cy + 0.40f * u),
            size = Size(0.17f * u, 0.07f * u),
        )
    }
    // Stubby arms: up in celebration, drooping when resting or asleep.
    val handY = when (mood) {
        TomatoMood.Completed -> cy - 0.14f * u
        TomatoMood.Break, TomatoMood.Paused -> cy + 0.30f * u
        TomatoMood.Idle, TomatoMood.Focusing -> cy + 0.23f * u
    }
    for (sideSign in listOf(-1f, 1f)) {
        val shoulder = Offset(cx + sideSign * 0.34f * u, cy + 0.10f * u)
        val hand = Offset(cx + sideSign * 0.44f * u, handY)
        drawLine(
            color = BodyDeep,
            start = shoulder,
            end = hand,
            strokeWidth = 0.065f * u,
            cap = StrokeCap.Round,
        )
        drawCircle(color = BodyMid, radius = 0.045f * u, center = hand)
    }
}

private fun DrawScope.drawBody(u: Float, cx: Float, cy: Float, turn: Float = 0f, nod: Float = 0f) {
    val topLeft = Offset(cx - 0.38f * u, cy - 0.28f * u)
    val bodySize = Size(0.76f * u, 0.70f * u)
    // Sphere shading: highlight stays toward the light while Tomi turns under it.
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color(0xFFFFC4B2), 0.35f to BodyLight, 0.62f to BodyMid,
                0.85f to BodyDeep, 1f to BodyShade,
            ),
            center = Offset(cx - 0.16f * u - turn * 0.10f * u, cy - 0.14f * u - nod * 0.06f * u),
            radius = 0.66f * u,
        ),
        topLeft = topLeft,
        size = bodySize,
    )
    // Ambient occlusion pooling at the base + reflected bounce light above it.
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, BodyShade.copy(alpha = 0.38f)),
            startY = cy + 0.10f * u, endY = cy + 0.42f * u,
        ),
        topLeft = topLeft, size = bodySize,
    )
    drawOval(
        color = Color(0xFFFFD9C9).copy(alpha = 0.20f),
        topLeft = Offset(cx - 0.30f * u, cy + 0.28f * u),
        size = Size(0.60f * u, 0.10f * u),
    )
    // Rim light on the side away from the key light, stronger as he turns.
    drawArc(
        color = Color.White.copy(alpha = 0.28f + 0.25f * abs(turn)),
        startAngle = if (turn >= 0f) -55f else 125f, sweepAngle = 95f, useCenter = false,
        topLeft = Offset(topLeft.x + 0.012f * u, topLeft.y + 0.012f * u),
        size = Size(bodySize.width - 0.024f * u, bodySize.height - 0.024f * u),
        style = Stroke(width = 0.016f * u, cap = StrokeCap.Round),
    )
    // Faint tomato lobes.
    for (sideSign in listOf(-1f, 1f)) {
        val lobe = Path().apply {
            moveTo(cx + (sideSign * 0.16f + turn * 0.07f) * u, cy - 0.235f * u)
            quadraticBezierTo(
                cx + (sideSign * 0.305f + turn * 0.05f) * u, cy + 0.05f * u,
                cx + (sideSign * 0.15f + turn * 0.07f) * u, cy + 0.355f * u,
            )
        }
        drawPath(
            path = lobe,
            color = BodyShade.copy(alpha = 0.10f),
            style = Stroke(width = 0.014f * u, cap = StrokeCap.Round),
        )
    }
    // Soft outline and the dimple the leaves sit in.
    drawOval(
        color = BodyShade.copy(alpha = 0.18f),
        topLeft = topLeft,
        size = bodySize,
        style = Stroke(width = 0.012f * u),
    )
    drawOval(
        color = BodyShade.copy(alpha = 0.15f),
        topLeft = Offset(cx - 0.10f * u, cy - 0.30f * u),
        size = Size(0.20f * u, 0.06f * u),
    )
    // Shine.
    rotate(degrees = -25f - turn * 18f, pivot = Offset(cx - 0.19f * u - turn * 0.06f * u, cy - 0.13f * u - nod * 0.04f * u)) {
        drawOval(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(cx - 0.27f * u - turn * 0.06f * u, cy - 0.175f * u - nod * 0.04f * u),
            size = Size(0.16f * u, 0.09f * u),
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.7f),
        radius = 0.022f * u,
        center = Offset(cx - 0.245f * u - turn * 0.06f * u, cy - 0.185f * u - nod * 0.04f * u),
    )
}

private fun DrawScope.drawLeaves(mood: TomatoMood, phase: Float, u: Float, cx: Float, cy: Float, turn: Float = 0f, nod: Float = 0f) {
    val base = Offset(cx + turn * 0.045f * u, cy - 0.26f * u + nod * 0.03f * u)
    // Curved stem poking up between the leaves.
    val stem = Path().apply {
        moveTo(base.x, base.y)
        quadraticBezierTo(cx + 0.005f * u, cy - 0.37f * u, cx + 0.035f * u, cy - 0.435f * u)
    }
    drawPath(stem, LeafDeep, style = Stroke(width = 0.034f * u, cap = StrokeCap.Round))

    // The calyx wiggles a touch extra while celebrating.
    val wiggle = if (mood == TomatoMood.Completed) {
        4f * sin(2f * PI.toFloat() * phase)
    } else {
        0f
    }
    rotate(degrees = wiggle, pivot = base) {
        // Back layer: darker, larger, offset against the turn for depth.
        for (angle in listOf(-52f, 52f)) {
            rotate(degrees = angle + turn * 6f, pivot = base) {
                val back = Path().apply {
                    moveTo(base.x, base.y)
                    quadraticBezierTo(base.x - 0.06f * u, base.y - 0.11f * u, base.x, base.y - 0.20f * u)
                    quadraticBezierTo(base.x + 0.06f * u, base.y - 0.11f * u, base.x, base.y)
                    close()
                }
                drawPath(back, LeafDeep)
            }
        }
        // angle, length, colour: a fan of five leaves hugging the top.
        val leaves = listOf(
            Triple(-70f, 0.15f, LeafMid),
            Triple(-38f, 0.19f, LeafLight),
            Triple(38f, 0.19f, LeafLight),
            Triple(70f, 0.15f, LeafMid),
            Triple(0f, 0.16f, LeafMid),
        )
        for ((angle, length, color) in leaves) {
            rotate(degrees = angle, pivot = base) {
                val leaf = Path().apply {
                    moveTo(base.x, base.y)
                    quadraticBezierTo(
                        base.x - 0.055f * u, base.y - length * 0.55f * u,
                        base.x, base.y - length * u,
                    )
                    quadraticBezierTo(
                        base.x + 0.055f * u, base.y - length * 0.55f * u,
                        base.x, base.y,
                    )
                    close()
                }
                drawPath(leaf, color)
                drawLine(
                    color = Color.White.copy(alpha = 0.25f),
                    start = base, end = Offset(base.x, base.y - length * 0.85f * u),
                    strokeWidth = 0.008f * u, cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawFace(mood: TomatoMood, phase: Float, u: Float, cx: Float, cy: Float, turn: Float = 0f, nod: Float = 0f, progress: Float? = null) {
    // Cheeks, rosier when resting or celebrating.
    val fx = turn * 0.085f * u
    val fy = nod * 0.05f * u
    val cheekAlpha = when (mood) {
        TomatoMood.Break, TomatoMood.Completed -> 0.65f
        else -> 0.5f
    }
    for (sideSign in listOf(-1f, 1f)) {
        drawOval(
            color = Cheek.copy(alpha = cheekAlpha),
            topLeft = Offset(cx + fx + sideSign * (0.235f - 0.03f * abs(turn)) * u - 0.065f * u, cy + fy + 0.095f * u),
            size = Size(0.13f * u, 0.075f * u),
        )
    }

    val eyeY = cy + fy + 0.02f * u
    when (mood) {
        TomatoMood.Break, TomatoMood.Paused -> {
            // Closed, contented arcs (∪).
            for (sideSign in listOf(-1f, 1f)) {
                drawArc(
                    color = FaceInk,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + fx + sideSign * (0.135f - 0.025f * abs(turn)) * u - 0.05f * u, eyeY - 0.045f * u),
                    size = Size(0.10f * u, 0.09f * u),
                    style = Stroke(width = 0.018f * u, cap = StrokeCap.Round),
                )
            }
        }
        TomatoMood.Completed -> {
            // Happy arcs (∩).
            for (sideSign in listOf(-1f, 1f)) {
                drawArc(
                    color = FaceInk,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx + fx + sideSign * (0.135f - 0.025f * abs(turn)) * u - 0.05f * u, eyeY - 0.04f * u),
                    size = Size(0.10f * u, 0.09f * u),
                    style = Stroke(width = 0.018f * u, cap = StrokeCap.Round),
                )
            }
        }
        TomatoMood.Idle, TomatoMood.Focusing -> {
            val blink = blinkAmount(phase)
            val progAngle = (progress?.coerceIn(0f, 1f) ?: 0f) * 2f * PI.toFloat()
            val gazeX = turn * 0.018f * u + if (mood == TomatoMood.Focusing) {
                if (progress != null) 0.02f * u * sin(progAngle)
                else 0.02f * u * sin(2f * PI.toFloat() * phase)
            } else 0f
            val gazeY = nod * 0.012f * u + if (mood == TomatoMood.Focusing) {
                if (progress != null) -0.014f * u * cos(progAngle)
                else 0.008f * u * cos(2f * PI.toFloat() * phase)
            } else 0f
            for (sideSign in listOf(-1f, 1f)) {
                val eyeCenter = Offset(cx + fx + sideSign * (0.135f - 0.025f * abs(turn)) * u + gazeX, eyeY + gazeY)
                val eyeHeight = 0.075f * u * (1f - 0.88f * blink)
                drawOval(
                    color = FaceInk,
                    topLeft = Offset(eyeCenter.x - 0.028f * u, eyeCenter.y - eyeHeight / 2f),
                    size = Size(0.056f * u, eyeHeight),
                )
                if (blink < 0.5f) {
                    drawCircle(
                        color = Color.White,
                        radius = 0.011f * u,
                        center = Offset(eyeCenter.x + 0.01f * u, eyeCenter.y - 0.016f * u),
                    )
                }
            }
            if (mood == TomatoMood.Focusing) {
                // Determined brows, inner ends lowered.
                for (sideSign in listOf(-1f, 1f)) {
                    drawLine(
                        color = FaceInk.copy(alpha = 0.8f),
                        start = Offset(cx + fx + sideSign * 0.195f * u, cy + fy - 0.088f * u),
                        end = Offset(cx + fx + sideSign * 0.085f * u, cy + fy - 0.058f * u),
                        strokeWidth = 0.017f * u,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }

    // Mouth per mood.
    val mouthY = cy + fy + 0.14f * u
    when (mood) {
        TomatoMood.Idle, TomatoMood.Break -> drawArc(
            color = FaceInk,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx + fx - 0.055f * u, mouthY - 0.05f * u),
            size = Size(0.11f * u, 0.09f * u),
            style = Stroke(width = 0.016f * u, cap = StrokeCap.Round),
        )
        TomatoMood.Focusing -> drawOval(
            // Small concentrating "o".
            color = FaceInk.copy(alpha = 0.85f),
            topLeft = Offset(cx + fx - 0.018f * u, mouthY - 0.012f * u),
            size = Size(0.036f * u, 0.046f * u),
        )
        TomatoMood.Paused -> drawLine(
            color = FaceInk.copy(alpha = 0.8f),
            start = Offset(cx + fx - 0.03f * u, mouthY + 0.01f * u),
            end = Offset(cx + fx + 0.03f * u, mouthY + 0.01f * u),
            strokeWidth = 0.015f * u,
            cap = StrokeCap.Round,
        )
        TomatoMood.Completed -> {
            // Open smiling mouth with a tongue.
            drawArc(
                color = FaceInk,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx + fx - 0.065f * u, mouthY - 0.055f * u),
                size = Size(0.13f * u, 0.115f * u),
            )
            drawOval(
                color = Cheek,
                topLeft = Offset(cx + fx - 0.035f * u, mouthY + 0.012f * u),
                size = Size(0.07f * u, 0.04f * u),
            )
        }
    }
}

/** 0 = eyes open, 1 = mid-blink; a short triangular dip late in each loop. */
private fun blinkAmount(phase: Float): Float {
    val centre = 0.72f
    val halfWidth = 0.045f
    val distance = kotlin.math.abs(phase - centre)
    return if (distance >= halfWidth) 0f else 1f - distance / halfWidth
}

/** A round sleep bubble with a hand-drawn "Z" (no text APIs, scales with Tomi). */
private fun DrawScope.drawSleepBubble(bx: Float, by: Float, radius: Float) {
    drawCircle(color = Color.White.copy(alpha = 0.92f), radius = radius, center = Offset(bx, by))
    drawCircle(
        color = LeafMid.copy(alpha = 0.45f),
        radius = radius,
        center = Offset(bx, by),
        style = Stroke(width = radius * 0.09f),
    )
    val r = radius * 0.45f
    val zed = Path().apply {
        moveTo(bx - r, by - r)
        lineTo(bx + r, by - r)
        lineTo(bx - r, by + r)
        lineTo(bx + r, by + r)
    }
    drawPath(zed, BubbleInk, style = Stroke(width = radius * 0.17f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSparkles(phase: Float, u: Float, cx: Float, cy: Float) {
    val spots = listOf(
        Offset(cx - 0.42f * u, cy - 0.30f * u) to 0.045f,
        Offset(cx + 0.43f * u, cy - 0.16f * u) to 0.04f,
        Offset(cx - 0.45f * u, cy + 0.06f * u) to 0.034f,
        Offset(cx + 0.41f * u, cy + 0.27f * u) to 0.034f,
    )
    spots.forEachIndexed { index, (centre, radiusFraction) ->
        val pulse = 0.5f + 0.5f * sin(2f * PI.toFloat() * phase + index * 1.7f)
        val radius = radiusFraction * u * (0.8f + 0.4f * pulse)
        val star = Path()
        for (point in 0 until 8) {
            val angle = -PI.toFloat() / 2f + point * PI.toFloat() / 4f
            val r = if (point % 2 == 0) radius else radius * 0.28f
            val x = centre.x + r * cos(angle)
            val y = centre.y + r * sin(angle)
            if (point == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        drawPath(star, Sparkle.copy(alpha = 0.65f + 0.35f * pulse))
    }
    // Little leaves flutter down around him while he celebrates.
    for (i in 0 until 6) {
        val fall = (phase * 1.4f + i * 0.23f) % 1f
        val lx = cx + (-0.42f + i * 0.17f + 0.05f * sin(2f * PI.toFloat() * (phase + i * 0.31f))) * u
        val ly = cy + (-0.48f + fall * 0.95f) * u
        rotate(degrees = fall * 300f + i * 60f, pivot = Offset(lx, ly)) {
            drawOval(
                color = (if (i % 2 == 0) LeafLight else LeafMid).copy(alpha = 0.85f * (1f - fall * 0.5f)),
                topLeft = Offset(lx - 0.028f * u, ly - 0.014f * u),
                size = Size(0.056f * u, 0.028f * u),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun TomatoMascotMoodsPreview() {
    // Animations off: the preview shows the exact static pose of every mood.
    CompositionLocalProvider(LocalAnimationsEnabled provides false) {
        Row {
            TomatoMood.entries.forEach { mood ->
                TomatoMascot(mood = mood, modifier = Modifier.size(72.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TomatoMascotTimerPreview() {
    CompositionLocalProvider(LocalAnimationsEnabled provides false) {
        TomatoMascot(
            mood = TomatoMood.Focusing,
            modifier = Modifier.size(200.dp),
            timerText = "24:59",
        )
    }
}
