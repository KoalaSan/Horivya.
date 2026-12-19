package com.horivya.app.ui.focus

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.horivya.app.R
import com.horivya.app.data.prefs.FocusCharacter
import com.horivya.app.ui.common.LocalAnimationsEnabled
import com.horivya.app.ui.common.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Pomodoro companions (1.0.3): Tomi the tomato plus four friends, all drawn from
 * scratch in Compose Canvas as pseudo-3D characters in Tomi's style — radial sphere
 * shading, specular shine, rim light, layered ground shadow and parallax layers
 * (face moves most, ears/accessories less, body least) so dragging turns each one
 * with inertia and a spring back home, exactly like [TomatoMascot].
 *
 * Personalities: Nubi the dreamy cloud (droplet hat, floats), Búho the wise owl
 * (huge amber eyes, scalloped belly), Koala the slow, cosy one (giant fluffy ears,
 * eucalyptus sprig) and Gato the playful tabby (stripes, whiskers, bell collar,
 * flicking tail). [FocusCharacter] itself lives in `data.prefs` so settings and
 * backups never depend on the UI layer; this file only draws it.
 *
 * Motion honours [rememberAnimationsEnabled]: with animations off — and always in
 * [TomatoMood.Paused] — no animation clock runs, no drag gesture is installed and
 * each mood is a static, finished pose. Selector thumbnails pass
 * `interactive = false` inside `LocalAnimationsEnabled provides false`, so they are
 * real drawings of each character yet completely still.
 */

/** Stable string id for a character, safe to persist or put in a backup. */
val FocusCharacter.stableId: String
    get() = when (this) {
        FocusCharacter.TOMI -> "tomi"
        FocusCharacter.NUBI -> "nubi"
        FocusCharacter.BUHO -> "buho"
        FocusCharacter.KOALA -> "koala"
        FocusCharacter.GATO -> "gato"
    }

/** Inverse of [stableId]; unknown or missing ids fall back to Tomi. */
fun focusCharacterFromStableId(id: String?): FocusCharacter = when (id?.lowercase()) {
    "nubi" -> FocusCharacter.NUBI
    "buho" -> FocusCharacter.BUHO
    "koala" -> FocusCharacter.KOALA
    "gato" -> FocusCharacter.GATO
    else -> FocusCharacter.TOMI
}

@get:StringRes
val FocusCharacter.nameRes: Int
    get() = when (this) {
        FocusCharacter.TOMI -> R.string.masc103_name_tomi
        FocusCharacter.NUBI -> R.string.masc103_name_nubi
        FocusCharacter.BUHO -> R.string.masc103_name_buho
        FocusCharacter.KOALA -> R.string.masc103_name_koala
        FocusCharacter.GATO -> R.string.masc103_name_gato
    }

/** One-line personality shown under the selector. */
@get:StringRes
val FocusCharacter.traitRes: Int
    get() = when (this) {
        FocusCharacter.TOMI -> R.string.masc103_trait_tomi
        FocusCharacter.NUBI -> R.string.masc103_trait_nubi
        FocusCharacter.BUHO -> R.string.masc103_trait_buho
        FocusCharacter.KOALA -> R.string.masc103_trait_koala
        FocusCharacter.GATO -> R.string.masc103_trait_gato
    }

/**
 * Draws [character] in [mood]. [progress] is the elapsed fraction of the phase
 * (0..1) and steers the gaze while focusing, like Tomi. Give it a square
 * [modifier] (`Modifier.size(180.dp)` is a good Pomodoro size).
 */
@Composable
fun FocusMascot(
    character: FocusCharacter,
    mood: TomatoMood,
    progress: Float? = null,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    if (character == FocusCharacter.TOMI) {
        // Tomi already is the reference implementation; thumbnails still get a
        // static pose because the caller disables animations around them.
        TomatoMascot(mood = mood, modifier = modifier, progress = progress)
        return
    }
    val animationsEnabled = rememberAnimationsEnabled()
    val phase = remember { Animatable(0f) }
    val yaw = remember { Animatable(0f) }
    val pitch = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(mood, animationsEnabled, character) {
        if (!animationsEnabled || mood == TomatoMood.Paused) {
            phase.snapTo(0f)
            yaw.snapTo(0f)
            pitch.snapTo(0f)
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
            if (mood == TomatoMood.Completed) delay(1_000)
        }
    }

    val description = stringResource(
        when (mood) {
            TomatoMood.Idle -> R.string.masc103_desc_idle
            TomatoMood.Focusing -> R.string.masc103_desc_focusing
            TomatoMood.Break -> R.string.masc103_desc_break
            TomatoMood.Completed -> R.string.masc103_desc_completed
            TomatoMood.Paused -> R.string.masc103_desc_paused
        },
        stringResource(character.nameRes),
    )

    Canvas(
        modifier
            .semantics { contentDescription = description }
            .pointerInput(animationsEnabled, interactive, character) {
                if (!animationsEnabled || !interactive) return@pointerInput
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
        drawMascot(character, mood, phase.value, yaw.value, pitch.value, progress)
    }
}

// ---------------------------------------------------------------------------
// Shared pose engine: one phase value in, every character's pose out.
// ---------------------------------------------------------------------------

private data class Palette(
    val highlight: Color,
    val light: Color,
    val mid: Color,
    val deep: Color,
    val shade: Color,
    val cheek: Color,
    val ink: Color,
    val accent: Color,
)

private data class Pose(
    val phase: Float,
    val wave: Float,
    val turn: Float,
    val nod: Float,
    val blink: Float,
    val gazeX: Float,
    val gazeY: Float,
)

private fun DrawScope.drawMascot(
    character: FocusCharacter,
    mood: TomatoMood,
    phase: Float,
    yaw: Float,
    pitch: Float,
    progress: Float?,
) {
    val u = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val wave = sin(2f * PI.toFloat() * phase)
    val hop = if (mood == TomatoMood.Completed) sin(PI.toFloat() * phase) else 0f

    // Each friend turns, breathes and sways at their own tempo.
    val turnFactor = when (character) {
        FocusCharacter.NUBI -> 0.8f
        FocusCharacter.BUHO -> 0.65f
        FocusCharacter.KOALA -> 0.5f
        FocusCharacter.GATO -> 1.1f
        FocusCharacter.TOMI -> 1f
    }
    val autoYaw = turnFactor * when (mood) {
        TomatoMood.Idle -> 0.18f * wave
        TomatoMood.Focusing -> 0.30f * sin(2f * PI.toFloat() * phase - 0.6f)
        TomatoMood.Break -> 0.12f * wave
        TomatoMood.Completed -> 0.35f * wave
        TomatoMood.Paused -> 0f
    }
    val turn = (autoYaw + yaw).coerceIn(-1f, 1f)
    val nod = pitch + when (mood) {
        TomatoMood.Focusing -> 0.06f * cos(2f * PI.toFloat() * phase)
        TomatoMood.Break -> 0.10f + 0.05f * wave
        else -> 0f
    }

    // Gaze follows the phase progress in a slow circle while focusing (Tomi's
    // trick), wanders gently when idle, rests otherwise.
    val progAngle = (progress?.coerceIn(0f, 1f) ?: 0f) * 2f * PI.toFloat()
    val gazeX = turn * 0.018f * u + when (mood) {
        TomatoMood.Focusing ->
            if (progress != null) 0.02f * u * sin(progAngle)
            else 0.02f * u * sin(2f * PI.toFloat() * phase)
        TomatoMood.Idle -> 0.010f * u * sin(2f * PI.toFloat() * phase + 1.2f)
        else -> 0f
    }
    val gazeY = nod * 0.012f * u + when (mood) {
        TomatoMood.Focusing ->
            if (progress != null) -0.014f * u * cos(progAngle)
            else 0.008f * u * cos(2f * PI.toFloat() * phase)
        else -> 0f
    }
    val pose = Pose(
        phase = phase,
        wave = wave,
        turn = turn,
        nod = nod,
        blink = if (mood == TomatoMood.Idle || mood == TomatoMood.Focusing) blinkAmount(phase) else 0f,
        gazeX = gazeX,
        gazeY = gazeY,
    )

    // Ground shadow: layered penumbra + core, shrinks as the hop lifts them.
    // Nubi floats, so hers is smaller, higher and fainter.
    val shadowScale = if (character == FocusCharacter.NUBI) 0.72f else 1f
    val shadowY = cy + (if (character == FocusCharacter.NUBI) 0.435f else 0.415f) * u
    for ((w, a) in listOf(0.66f to 0.05f, 0.52f to 0.09f, 0.38f to 0.14f)) {
        val sw = w * shadowScale * u * (1f - 0.25f * hop)
        drawOval(
            color = Color.Black.copy(alpha = a * shadowScale * (1f - 0.45f * hop)),
            topLeft = Offset(cx - sw / 2f + turn * 0.02f * u, shadowY),
            size = Size(sw, 0.075f * u),
        )
    }

    val breathFactor = when (character) {
        FocusCharacter.NUBI -> 1.4f // a cloud is mostly breath
        FocusCharacter.BUHO -> 0.8f
        FocusCharacter.KOALA -> 0.7f
        FocusCharacter.GATO -> 1f
        FocusCharacter.TOMI -> 1f
    }
    val breath = breathFactor * when (mood) {
        TomatoMood.Idle -> 0.015f * wave
        TomatoMood.Focusing -> 0.008f * wave
        TomatoMood.Break -> 0.02f * wave
        TomatoMood.Completed -> 0.04f * hop
        TomatoMood.Paused -> 0f
    }
    val swayDegrees = when (mood) {
        TomatoMood.Idle -> 0.7f * wave
        TomatoMood.Focusing -> 2.2f * wave
        TomatoMood.Break -> 1.1f * wave
        TomatoMood.Completed -> 2f * wave
        TomatoMood.Paused -> when (character) { // asleep head tilt, held still
            FocusCharacter.NUBI -> 2f
            FocusCharacter.BUHO -> 4f
            FocusCharacter.KOALA -> 5f
            FocusCharacter.GATO -> 3f
            FocusCharacter.TOMI -> 3f
        }
    } + turn * 3f
    // Nubi bobs on the air even when she is not celebrating.
    val floatBob = if (character == FocusCharacter.NUBI && mood != TomatoMood.Paused) {
        0.016f * u * (0.5f + 0.5f * wave)
    } else {
        0f
    }
    val ground = Offset(cx, cy + 0.44f * u)

    translate(top = -0.07f * u * hop - floatBob) {
        rotate(degrees = swayDegrees, pivot = ground) {
            // Squash on landing, stretch at the top of the celebration hop.
            val squash = if (mood == TomatoMood.Completed) {
                val land = (1f - hop).let { it * it } * if (phase < 0.5f) 0f else 1f
                0.10f * land - 0.06f * hop
            } else {
                0f
            }
            scale(
                scaleX = (1f - breath * 0.6f + squash) * (1f - 0.10f * abs(turn)),
                scaleY = 1f + breath - squash,
                pivot = ground,
            ) {
                when (character) {
                    FocusCharacter.NUBI -> drawNubi(mood, pose, u, cx, cy)
                    FocusCharacter.BUHO -> drawBuho(mood, pose, u, cx, cy)
                    FocusCharacter.KOALA -> drawKoala(mood, pose, u, cx, cy)
                    FocusCharacter.GATO -> drawGato(mood, pose, u, cx, cy)
                    FocusCharacter.TOMI -> Unit // delegated to TomatoMascot above
                }
            }
        }
    }

    // Extras float outside the body transform so they stay upright while swaying.
    when (mood) {
        TomatoMood.Break -> {
            drawSleepBubble(cx + 0.38f * u, cy - (0.34f + 0.04f * sin(PI.toFloat() * phase)) * u, 0.085f * u, sleepInk(character))
            val second = (phase + 0.5f) % 1f
            drawSleepBubble(cx + 0.27f * u, cy - (0.43f + 0.03f * sin(PI.toFloat() * second)) * u, 0.05f * u, sleepInk(character))
        }
        TomatoMood.Paused -> drawSleepBubble(cx + 0.38f * u, cy - 0.34f * u, 0.075f * u, sleepInk(character))
        TomatoMood.Completed -> drawSparkles(phase, u, cx, cy, sparkleColor(character))
        TomatoMood.Idle, TomatoMood.Focusing -> Unit
    }
}

private fun sleepInk(character: FocusCharacter): Color = when (character) {
    FocusCharacter.NUBI -> Color(0xFF5B84B8)
    FocusCharacter.BUHO -> Color(0xFF2F6B66)
    FocusCharacter.KOALA -> Color(0xFF5E6B7A)
    FocusCharacter.GATO -> Color(0xFFB86A3B)
    FocusCharacter.TOMI -> Color(0xFF5B7A6F)
}

private fun sparkleColor(character: FocusCharacter): Color = when (character) {
    FocusCharacter.NUBI -> Color(0xFF7FC4E8)
    FocusCharacter.BUHO -> Color(0xFFFFC24B)
    FocusCharacter.KOALA -> Color(0xFF8FCB9B)
    FocusCharacter.GATO -> Color(0xFFFFC24B)
    FocusCharacter.TOMI -> Color(0xFFFFC24B)
}

/** 0 = eyes open, 1 = mid-blink; a short triangular dip late in each loop. */
private fun blinkAmount(phase: Float): Float {
    val centre = 0.72f
    val halfWidth = 0.045f
    val distance = abs(phase - centre)
    return if (distance >= halfWidth) 0f else 1f - distance / halfWidth
}

// ---------------------------------------------------------------------------
// Pseudo-3D primitives shared by the four friends (Tomi's recipe).
// ---------------------------------------------------------------------------

/**
 * A sphere-shaded oval: radial gradient whose highlight stays toward the light
 * while the character turns under it, ambient occlusion pooling at the base,
 * reflected bounce light, rim light on the far side, specular shine.
 */
private fun DrawScope.drawSphereOval(
    topLeft: Offset,
    size: Size,
    palette: Palette,
    pose: Pose,
    u: Float,
    specularAlpha: Float = 0.45f,
    outlineAlpha: Float = 0.18f,
    rim: Boolean = true,
) {
    val centre = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to palette.highlight, 0.35f to palette.light, 0.62f to palette.mid,
                0.85f to palette.deep, 1f to palette.shade,
            ),
            center = Offset(
                centre.x - 0.22f * size.width - pose.turn * 0.13f * size.width,
                centre.y - 0.20f * size.height - pose.nod * 0.08f * size.height,
            ),
            radius = maxOf(size.width, size.height) * 0.88f,
        ),
        topLeft = topLeft,
        size = size,
    )
    // Ambient occlusion at the base + a soft bounce of reflected light above it.
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, palette.shade.copy(alpha = 0.38f)),
            startY = centre.y + 0.05f * size.height,
            endY = topLeft.y + size.height,
        ),
        topLeft = topLeft,
        size = size,
    )
    drawOval(
        color = palette.highlight.copy(alpha = 0.20f),
        topLeft = Offset(centre.x - 0.40f * size.width, topLeft.y + 0.80f * size.height),
        size = Size(0.80f * size.width, 0.14f * size.height),
    )
    if (rim) {
        drawArc(
            color = Color.White.copy(alpha = 0.28f + 0.25f * abs(pose.turn)),
            startAngle = if (pose.turn >= 0f) -55f else 125f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(topLeft.x + 0.012f * u, topLeft.y + 0.012f * u),
            size = Size(size.width - 0.024f * u, size.height - 0.024f * u),
            style = Stroke(width = 0.016f * u, cap = StrokeCap.Round),
        )
    }
    if (outlineAlpha > 0f) {
        drawOval(
            color = palette.shade.copy(alpha = outlineAlpha),
            topLeft = topLeft,
            size = size,
            style = Stroke(width = 0.012f * u),
        )
    }
    if (specularAlpha > 0f) {
        val shineCentre = Offset(
            centre.x - 0.25f * size.width - pose.turn * 0.08f * size.width,
            centre.y - 0.26f * size.height - pose.nod * 0.05f * size.height,
        )
        rotate(degrees = -25f - pose.turn * 18f, pivot = shineCentre) {
            drawOval(
                color = Color.White.copy(alpha = specularAlpha),
                topLeft = Offset(shineCentre.x - 0.11f * size.width, shineCentre.y - 0.06f * size.height),
                size = Size(0.22f * size.width, 0.12f * size.height),
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = specularAlpha + 0.25f),
            radius = 0.022f * u,
            center = Offset(shineCentre.x - 0.03f * size.width, shineCentre.y - 0.03f * size.height),
        )
    }
}

private fun DrawScope.drawCheeks(
    faceX: Float,
    cheekY: Float,
    spacing: Float,
    u: Float,
    color: Color,
    alpha: Float,
    width: Float = 0.13f,
) {
    for (sideSign in listOf(-1f, 1f)) {
        drawOval(
            color = color.copy(alpha = alpha),
            topLeft = Offset(faceX + sideSign * spacing * u - width * u / 2f, cheekY),
            size = Size(width * u, width * 0.58f * u),
        )
    }
}

private enum class EyeStyle { DOT, ROUND, OWL, SLIT }

/**
 * Eyes for every mood: closed contented arcs on break/paused, happy arcs when
 * completed, open eyes (blinking, gaze following progress) otherwise. [faceX]
 * already carries the face parallax; the gaze adds a little more on top.
 */
private fun DrawScope.drawEyes(
    mood: TomatoMood,
    pose: Pose,
    faceX: Float,
    eyeY: Float,
    spacing: Float,
    u: Float,
    ink: Color,
    style: EyeStyle,
    iris: Color = ink,
    brows: Boolean = false,
) {
    val spacingPx = (spacing - 0.025f * abs(pose.turn)) * u
    when (mood) {
        TomatoMood.Break, TomatoMood.Paused, TomatoMood.Completed -> {
            val happy = mood == TomatoMood.Completed
            val arcW = when (style) {
                EyeStyle.OWL -> 0.13f
                EyeStyle.SLIT -> 0.11f
                else -> 0.10f
            } * u
            for (sideSign in listOf(-1f, 1f)) {
                drawArc(
                    color = ink,
                    startAngle = if (happy) 180f else 15f,
                    sweepAngle = if (happy) 180f else 150f,
                    useCenter = false,
                    topLeft = Offset(faceX + sideSign * spacingPx - arcW / 2f, eyeY - arcW * 0.42f),
                    size = Size(arcW, arcW * 0.9f),
                    style = Stroke(width = 0.018f * u, cap = StrokeCap.Round),
                )
            }
        }
        TomatoMood.Idle, TomatoMood.Focusing -> {
            val open = 1f - 0.88f * pose.blink
            for (sideSign in listOf(-1f, 1f)) {
                val eyeCentre = Offset(faceX + sideSign * spacingPx, eyeY)
                when (style) {
                    EyeStyle.DOT, EyeStyle.ROUND -> {
                        val w = (if (style == EyeStyle.DOT) 0.056f else 0.062f) * u
                        val h = (if (style == EyeStyle.DOT) 0.075f else 0.068f) * u * open
                        drawOval(
                            color = ink,
                            topLeft = Offset(eyeCentre.x + pose.gazeX - w / 2f, eyeCentre.y + pose.gazeY - h / 2f),
                            size = Size(w, h),
                        )
                        if (pose.blink < 0.5f) {
                            drawCircle(
                                color = Color.White,
                                radius = 0.011f * u,
                                center = Offset(eyeCentre.x + pose.gazeX + 0.01f * u, eyeCentre.y + pose.gazeY - 0.016f * u),
                            )
                        }
                    }
                    EyeStyle.OWL -> {
                        // Sclera, amber iris and pupil; the gaze moves iris+pupil
                        // inside the fixed sclera, which sells the wise stare.
                        val w = 0.135f * u
                        val h = 0.145f * u * open
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(eyeCentre.x - w / 2f, eyeCentre.y - h / 2f),
                            size = Size(w, h),
                        )
                        if (pose.blink < 0.7f) {
                            val irisCentre = Offset(eyeCentre.x + pose.gazeX * 1.4f, eyeCentre.y + pose.gazeY * 1.4f)
                            drawCircle(color = iris, radius = 0.044f * u, center = irisCentre)
                            drawCircle(color = ink, radius = 0.024f * u, center = irisCentre)
                            drawCircle(
                                color = Color.White,
                                radius = 0.010f * u,
                                center = Offset(irisCentre.x + 0.013f * u, irisCentre.y - 0.015f * u),
                            )
                        }
                    }
                    EyeStyle.SLIT -> {
                        val w = 0.078f * u
                        val h = 0.098f * u * open
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(iris, iris.copy(alpha = 0.75f)),
                                center = Offset(eyeCentre.x - 0.015f * u, eyeCentre.y - 0.02f * u),
                                radius = 0.07f * u,
                            ),
                            topLeft = Offset(eyeCentre.x - w / 2f, eyeCentre.y - h / 2f),
                            size = Size(w, h),
                        )
                        drawOval(
                            color = ink.copy(alpha = 0.35f),
                            topLeft = Offset(eyeCentre.x - w / 2f, eyeCentre.y - h / 2f),
                            size = Size(w, h),
                            style = Stroke(width = 0.008f * u),
                        )
                        if (pose.blink < 0.7f) {
                            // Vertical slit pupil, wider while focusing.
                            val pupilW = (if (mood == TomatoMood.Focusing) 0.020f else 0.013f) * u
                            drawOval(
                                color = ink,
                                topLeft = Offset(eyeCentre.x + pose.gazeX - pupilW / 2f, eyeCentre.y + pose.gazeY - 0.032f * u),
                                size = Size(pupilW, 0.064f * u),
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 0.009f * u,
                                center = Offset(eyeCentre.x + 0.016f * u, eyeCentre.y - 0.024f * u),
                            )
                        }
                    }
                }
            }
            if (brows && mood == TomatoMood.Focusing) {
                for (sideSign in listOf(-1f, 1f)) {
                    drawLine(
                        color = ink.copy(alpha = 0.8f),
                        start = Offset(faceX + sideSign * (spacing + 0.06f) * u, eyeY - 0.108f * u),
                        end = Offset(faceX + sideSign * (spacing - 0.05f) * u, eyeY - 0.078f * u),
                        strokeWidth = 0.017f * u,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private enum class MouthStyle { SMILE, CAT }

/** Mouth per mood; Búho's beak is drawn by his own code instead. */
private fun DrawScope.drawMouth(
    mood: TomatoMood,
    faceX: Float,
    mouthY: Float,
    u: Float,
    ink: Color,
    tongue: Color,
    style: MouthStyle = MouthStyle.SMILE,
) {
    when (mood) {
        TomatoMood.Idle, TomatoMood.Break -> {
            if (style == MouthStyle.CAT) {
                // The classic cat "w": two small arcs under the nose.
                for (sideSign in listOf(-1f, 1f)) {
                    drawArc(
                        color = ink,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(faceX + sideSign * 0.026f * u - 0.026f * u, mouthY - 0.02f * u),
                        size = Size(0.052f * u, 0.042f * u),
                        style = Stroke(width = 0.013f * u, cap = StrokeCap.Round),
                    )
                }
            } else {
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(faceX - 0.055f * u, mouthY - 0.05f * u),
                    size = Size(0.11f * u, 0.09f * u),
                    style = Stroke(width = 0.016f * u, cap = StrokeCap.Round),
                )
            }
        }
        TomatoMood.Focusing -> drawOval(
            // Small concentrating "o" (Gato flattens his w into it too).
            color = ink.copy(alpha = 0.85f),
            topLeft = Offset(faceX - 0.018f * u, mouthY - 0.012f * u),
            size = Size(0.036f * u, 0.046f * u),
        )
        TomatoMood.Paused -> drawLine(
            color = ink.copy(alpha = 0.8f),
            start = Offset(faceX - 0.03f * u, mouthY + 0.01f * u),
            end = Offset(faceX + 0.03f * u, mouthY + 0.01f * u),
            strokeWidth = 0.015f * u,
            cap = StrokeCap.Round,
        )
        TomatoMood.Completed -> {
            drawArc(
                color = ink,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(faceX - 0.065f * u, mouthY - 0.055f * u),
                size = Size(0.13f * u, 0.115f * u),
            )
            drawOval(
                color = tongue,
                topLeft = Offset(faceX - 0.035f * u, mouthY + 0.012f * u),
                size = Size(0.07f * u, 0.04f * u),
            )
        }
    }
}

/** Stubby arm from shoulder to hand; hands rise in celebration, droop at rest. */
private fun DrawScope.drawArm(
    shoulder: Offset,
    hand: Offset,
    u: Float,
    armColor: Color,
    handColor: Color,
) {
    drawLine(color = armColor, start = shoulder, end = hand, strokeWidth = 0.065f * u, cap = StrokeCap.Round)
    drawCircle(color = handColor, radius = 0.045f * u, center = hand)
}

private fun handYFor(mood: TomatoMood, cy: Float, u: Float): Float = when (mood) {
    TomatoMood.Completed -> cy - 0.14f * u
    TomatoMood.Break, TomatoMood.Paused -> cy + 0.30f * u
    TomatoMood.Idle, TomatoMood.Focusing -> cy + 0.23f * u
}

/** A round sleep bubble with a hand-drawn "Z" (no text APIs, scales with them). */
private fun DrawScope.drawSleepBubble(bx: Float, by: Float, radius: Float, ink: Color) {
    drawCircle(color = Color.White.copy(alpha = 0.92f), radius = radius, center = Offset(bx, by))
    drawCircle(
        color = ink.copy(alpha = 0.45f),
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
    drawPath(zed, ink, style = Stroke(width = radius * 0.17f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSparkles(phase: Float, u: Float, cx: Float, cy: Float, color: Color) {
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
        drawPath(star, color.copy(alpha = 0.65f + 0.35f * pulse))
    }
}

// ---------------------------------------------------------------------------
// Nubi, the dreamy cloud: puffy lobes, a droplet hat, floats above her shadow.
// ---------------------------------------------------------------------------

private val NubiPalette = Palette(
    highlight = Color(0xFFFFFFFF),
    light = Color(0xFFF2F7FF),
    mid = Color(0xFFDCE9FA),
    deep = Color(0xFFB9D2F2),
    shade = Color(0xFF8FB4E2),
    cheek = Color(0xFFFF9FB2),
    ink = Color(0xFF33506E),
    accent = Color(0xFF5FA8DD),
)

private fun DrawScope.drawNubi(mood: TomatoMood, pose: Pose, u: Float, cx: Float, cy: Float) {
    val p = NubiPalette
    val bodyX = cx + pose.turn * 0.015f * u // body layer: least parallax
    // Puffy silhouette: overlapping lobes over a wide, flat-bottomed oval.
    val lobes = listOf(
        Triple(-0.245f, -0.10f, 0.165f),
        Triple(-0.085f, -0.215f, 0.20f),
        Triple(0.125f, -0.225f, 0.19f),
        Triple(0.27f, -0.09f, 0.155f),
        Triple(-0.30f, 0.06f, 0.14f),
        Triple(0.315f, 0.07f, 0.135f),
    )
    // Depth pass: the whole silhouette in shade, dropped a touch, so the lit
    // lobes sit on a soft blue underside instead of a hard edge.
    drawOval(
        color = p.shade.copy(alpha = 0.55f),
        topLeft = Offset(bodyX - 0.37f * u, cy - 0.16f * u),
        size = Size(0.74f * u, 0.52f * u),
    )
    for ((dx, dy, r) in lobes) {
        drawCircle(color = p.shade.copy(alpha = 0.55f), radius = r * u, center = Offset(bodyX + dx * u, cy + (dy + 0.018f) * u))
    }
    // Lit pass: each lobe sphere-shaded, no internal outlines.
    drawSphereOval(
        topLeft = Offset(bodyX - 0.37f * u, cy - 0.19f * u),
        size = Size(0.74f * u, 0.52f * u),
        palette = p, pose = pose, u = u, specularAlpha = 0.35f, outlineAlpha = 0f,
    )
    for ((dx, dy, r) in lobes) {
        drawSphereOval(
            topLeft = Offset(bodyX + (dx - r) * u, cy + (dy - r) * u),
            size = Size(2f * r * u, 2f * r * u),
            palette = p, pose = pose, u = u, specularAlpha = 0.30f, outlineAlpha = 0f, rim = false,
        )
    }
    // Rain-soft shading pooling along the flat bottom.
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, p.deep.copy(alpha = 0.55f)),
            startY = cy + 0.14f * u, endY = cy + 0.34f * u,
        ),
        topLeft = Offset(bodyX - 0.34f * u, cy - 0.05f * u),
        size = Size(0.68f * u, 0.39f * u),
    )

    // Droplet hat: wobbles while she works, droops when she rests. It rides a
    // middle parallax layer, between body and face.
    val hatX = cx + pose.turn * 0.05f * u
    val hatY = cy - 0.40f * u + pose.nod * 0.03f * u
    val droop = when (mood) {
        TomatoMood.Break, TomatoMood.Paused -> 14f
        TomatoMood.Completed -> 6f * pose.wave
        else -> 3f * pose.wave
    }
    rotate(degrees = droop, pivot = Offset(hatX, hatY + 0.05f * u)) {
        val drop = Path().apply {
            moveTo(hatX, hatY - 0.075f * u)
            quadraticBezierTo(hatX + 0.055f * u, hatY + 0.01f * u, hatX + 0.045f * u, hatY + 0.045f * u)
            quadraticBezierTo(hatX + 0.03f * u, hatY + 0.085f * u, hatX, hatY + 0.085f * u)
            quadraticBezierTo(hatX - 0.03f * u, hatY + 0.085f * u, hatX - 0.045f * u, hatY + 0.045f * u)
            quadraticBezierTo(hatX - 0.055f * u, hatY + 0.01f * u, hatX, hatY - 0.075f * u)
            close()
        }
        drawPath(
            drop,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFBFE6FA), p.accent, Color(0xFF3E83BE)),
                center = Offset(hatX - 0.02f * u, hatY + 0.01f * u),
                radius = 0.11f * u,
            ),
        )
        drawCircle(color = Color.White.copy(alpha = 0.75f), radius = 0.013f * u, center = Offset(hatX - 0.018f * u, hatY + 0.03f * u))
    }

    // Little puff arms and droplet feet dangling under the cloud.
    val handY = handYFor(mood, cy, u)
    for (sideSign in listOf(-1f, 1f)) {
        drawArm(
            shoulder = Offset(cx + pose.turn * 0.03f * u + sideSign * 0.33f * u, cy + 0.08f * u),
            hand = Offset(cx + pose.turn * 0.03f * u + sideSign * 0.43f * u, handY),
            u = u, armColor = p.deep, handColor = p.light,
        )
        val footX = cx + sideSign * 0.15f * u
        val footY = cy + 0.37f * u
        val foot = Path().apply {
            moveTo(footX, footY - 0.045f * u)
            quadraticBezierTo(footX + 0.04f * u, footY + 0.01f * u, footX + 0.032f * u, footY + 0.035f * u)
            quadraticBezierTo(footX, footY + 0.06f * u, footX - 0.032f * u, footY + 0.035f * u)
            quadraticBezierTo(footX - 0.04f * u, footY + 0.01f * u, footX, footY - 0.045f * u)
            close()
        }
        drawPath(foot, p.accent.copy(alpha = 0.85f))
    }

    // Face: the layer that moves most with the turn.
    val faceX = cx + pose.turn * 0.085f * u
    val faceY = pose.nod * 0.05f * u
    val cheekAlpha = when (mood) {
        TomatoMood.Break, TomatoMood.Completed -> 0.8f
        else -> 0.62f
    }
    drawCheeks(faceX, cy + faceY + 0.085f * u, 0.225f, u, p.cheek, cheekAlpha, width = 0.15f)
    drawEyes(mood, pose, faceX, cy + faceY + 0.01f * u, 0.125f, u, p.ink, EyeStyle.DOT, brows = true)
    drawMouth(mood, faceX, cy + faceY + 0.125f * u, u, p.ink, p.cheek)

    // Faint daydream sparkles while she is awake and calm.
    if (mood == TomatoMood.Idle || mood == TomatoMood.Focusing) {
        for ((dx, dy) in listOf(-0.43f to -0.24f, 0.44f to -0.30f, 0.40f to 0.16f)) {
            val twinkle = 0.35f + 0.3f * sin(2f * PI.toFloat() * pose.phase + dx * 9f)
            drawCircle(
                color = p.accent.copy(alpha = twinkle.coerceIn(0.1f, 0.65f)),
                radius = 0.012f * u,
                center = Offset(cx + dx * u, cy + dy * u),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Búho, the wise owl: teal body, cream face discs, huge amber eyes, wings.
// ---------------------------------------------------------------------------

private val BuhoPalette = Palette(
    highlight = Color(0xFF9AD6C9),
    light = Color(0xFF5FB3A6),
    mid = Color(0xFF3E9187),
    deep = Color(0xFF2C7269),
    shade = Color(0xFF1F554E),
    cheek = Color(0xFFF2A65A),
    ink = Color(0xFF22332F),
    accent = Color(0xFFF0A840),
)

private val BuhoCream = Palette(
    highlight = Color(0xFFFFFBF0),
    light = Color(0xFFFFF3DC),
    mid = Color(0xFFF7E3BE),
    deep = Color(0xFFEBCB97),
    shade = Color(0xFFD9B478),
    cheek = Color(0xFFF2A65A),
    ink = Color(0xFF22332F),
    accent = Color(0xFFF0A840),
)

private fun DrawScope.drawBuho(mood: TomatoMood, pose: Pose, u: Float, cx: Float, cy: Float) {
    val p = BuhoPalette
    val bodyX = cx + pose.turn * 0.015f * u
    // Ear tufts behind the body, on a middle parallax layer.
    for (sideSign in listOf(-1f, 1f)) {
        val baseX = cx + pose.turn * 0.045f * u + sideSign * 0.24f * u
        val baseY = cy - 0.27f * u + pose.nod * 0.03f * u
        rotate(degrees = sideSign * (8f + 4f * abs(pose.turn)), pivot = Offset(baseX, baseY)) {
            val tuft = Path().apply {
                moveTo(baseX - 0.07f * u, baseY + 0.04f * u)
                quadraticBezierTo(baseX + sideSign * 0.02f * u, baseY - 0.10f * u, baseX + sideSign * 0.075f * u, baseY - 0.16f * u)
                quadraticBezierTo(baseX + 0.06f * u, baseY - 0.04f * u, baseX + 0.07f * u, baseY + 0.05f * u)
                close()
            }
            drawPath(tuft, p.shade)
            val inner = Path().apply {
                moveTo(baseX - 0.03f * u, baseY + 0.02f * u)
                quadraticBezierTo(baseX + sideSign * 0.02f * u, baseY - 0.06f * u, baseX + sideSign * 0.05f * u, baseY - 0.11f * u)
                quadraticBezierTo(baseX + 0.035f * u, baseY - 0.02f * u, baseX + 0.04f * u, baseY + 0.03f * u)
                close()
            }
            drawPath(inner, p.deep)
        }
    }

    // Wings: folded at his sides, thrown up in celebration.
    val wingLift = when (mood) {
        TomatoMood.Completed -> -0.30f
        TomatoMood.Break, TomatoMood.Paused -> 0.05f
        else -> 0f
    }
    for (sideSign in listOf(-1f, 1f)) {
        val shoulder = Offset(bodyX + sideSign * 0.30f * u, cy - 0.02f * u)
        rotate(degrees = sideSign * (18f + wingLift * 90f), pivot = shoulder) {
            drawSphereOval(
                topLeft = Offset(shoulder.x - 0.085f * u, shoulder.y - 0.05f * u),
                size = Size(0.17f * u, 0.42f * u),
                palette = p.copy(light = p.mid, mid = p.deep, deep = p.shade),
                pose = pose, u = u, specularAlpha = 0.25f,
            )
            // Feather grooves.
            for (i in 0 until 3) {
                drawArc(
                    color = p.shade.copy(alpha = 0.35f),
                    startAngle = 20f, sweepAngle = 140f, useCenter = false,
                    topLeft = Offset(shoulder.x - 0.055f * u, shoulder.y + (0.10f + i * 0.09f) * u),
                    size = Size(0.11f * u, 0.07f * u),
                    style = Stroke(width = 0.010f * u, cap = StrokeCap.Round),
                )
            }
        }
    }

    // Tall round body.
    drawSphereOval(
        topLeft = Offset(bodyX - 0.34f * u, cy - 0.33f * u),
        size = Size(0.68f * u, 0.75f * u),
        palette = p, pose = pose, u = u,
    )
    // Cream belly with scalloped feather rows.
    val bellyX = cx + pose.turn * 0.04f * u
    drawSphereOval(
        topLeft = Offset(bellyX - 0.205f * u, cy + 0.02f * u),
        size = Size(0.41f * u, 0.38f * u),
        palette = BuhoCream, pose = pose, u = u, specularAlpha = 0.20f, outlineAlpha = 0.10f, rim = false,
    )
    for (row in 0 until 3) {
        for (col in -1..1) {
            drawArc(
                color = BuhoCream.shade.copy(alpha = 0.55f),
                startAngle = 15f, sweepAngle = 150f, useCenter = false,
                topLeft = Offset(
                    bellyX + col * 0.115f * u - 0.05f * u + if (row % 2 == 0) 0f else 0.028f * u,
                    cy + (0.10f + row * 0.095f) * u,
                ),
                size = Size(0.10f * u, 0.07f * u),
                style = Stroke(width = 0.011f * u, cap = StrokeCap.Round),
            )
        }
    }
    // Amber feet with three toes each.
    for (sideSign in listOf(-1f, 1f)) {
        val footX = cx + sideSign * 0.15f * u
        drawOval(
            color = p.accent,
            topLeft = Offset(footX - 0.07f * u, cy + 0.40f * u),
            size = Size(0.14f * u, 0.055f * u),
        )
        for (toe in -1..1) {
            drawLine(
                color = Color(0xFFC97E1F),
                start = Offset(footX + toe * 0.035f * u, cy + 0.425f * u),
                end = Offset(footX + toe * 0.045f * u, cy + 0.455f * u),
                strokeWidth = 0.011f * u, cap = StrokeCap.Round,
            )
        }
    }

    // Face discs and the wise stare: the layer that moves most.
    val faceX = cx + pose.turn * 0.085f * u
    val faceY = pose.nod * 0.05f * u
    for (sideSign in listOf(-1f, 1f)) {
        drawSphereOval(
            topLeft = Offset(faceX + sideSign * 0.135f * u - 0.145f * u, cy + faceY - 0.225f * u),
            size = Size(0.29f * u, 0.29f * u),
            palette = BuhoCream, pose = pose, u = u, specularAlpha = 0.25f, outlineAlpha = 0.08f, rim = false,
        )
    }
    // Forehead speckles between the discs.
    for ((dx, dy) in listOf(-0.045f to -0.26f, 0f to -0.285f, 0.045f to -0.26f)) {
        drawCircle(color = p.shade.copy(alpha = 0.5f), radius = 0.011f * u, center = Offset(faceX + dx * u, cy + faceY + dy * u))
    }
    drawCheeks(faceX, cy + faceY + 0.045f * u, 0.245f, u, p.cheek, 0.45f, width = 0.10f)
    drawEyes(
        mood, pose, faceX, cy + faceY - 0.08f * u, 0.135f, u, p.ink,
        EyeStyle.OWL, iris = p.accent, brows = true,
    )
    // Beak: a small amber diamond; opens into a happy chirp when completed.
    val beakY = cy + faceY + 0.045f * u
    if (mood == TomatoMood.Completed) {
        drawOval(
            color = p.ink,
            topLeft = Offset(faceX - 0.035f * u, beakY - 0.01f * u),
            size = Size(0.07f * u, 0.075f * u),
        )
        drawOval(
            color = Color(0xFFFF8FA3),
            topLeft = Offset(faceX - 0.022f * u, beakY + 0.028f * u),
            size = Size(0.044f * u, 0.032f * u),
        )
    }
    val beak = Path().apply {
        moveTo(faceX - 0.045f * u, beakY - 0.035f * u)
        quadraticBezierTo(faceX, beakY - 0.055f * u, faceX + 0.045f * u, beakY - 0.035f * u)
        quadraticBezierTo(faceX + 0.02f * u, beakY + 0.03f * u, faceX, beakY + 0.055f * u)
        quadraticBezierTo(faceX - 0.02f * u, beakY + 0.03f * u, faceX - 0.045f * u, beakY - 0.035f * u)
        close()
    }
    drawPath(
        beak,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFCF7A), p.accent, Color(0xFFD98A1F)),
            center = Offset(faceX - 0.015f * u, beakY - 0.02f * u),
            radius = 0.09f * u,
        ),
    )
    drawCircle(color = Color.White.copy(alpha = 0.6f), radius = 0.009f * u, center = Offset(faceX - 0.016f * u, beakY - 0.022f * u))
}

// ---------------------------------------------------------------------------
// Koala, the slow and cosy one: giant fluffy ears, big nose, eucalyptus sprig.
// ---------------------------------------------------------------------------

private val KoalaPalette = Palette(
    highlight = Color(0xFFE8EDF2),
    light = Color(0xFFC3CEDA),
    mid = Color(0xFF9FB0C2),
    deep = Color(0xFF7C90A8),
    shade = Color(0xFF5E7189),
    cheek = Color(0xFFFFB3C1),
    ink = Color(0xFF33404F),
    accent = Color(0xFF6FA287),
)

private fun DrawScope.drawKoala(mood: TomatoMood, pose: Pose, u: Float, cx: Float, cy: Float) {
    val p = KoalaPalette
    val bodyX = cx + pose.turn * 0.015f * u
    // Giant fluffy ears behind the body; the far ear narrows as he turns.
    for (sideSign in listOf(-1f, 1f)) {
        val earX = cx + pose.turn * 0.04f * u + sideSign * 0.295f * u
        val earY = cy - 0.17f * u + pose.nod * 0.03f * u
        val farSide = (sideSign * pose.turn) < 0f
        val earR = (if (farSide) 0.155f else 0.175f) * u
        drawSphereOval(
            topLeft = Offset(earX - earR, earY - earR),
            size = Size(2f * earR, 2f * earR),
            palette = p, pose = pose, u = u, specularAlpha = 0.30f,
        )
        // Cream fluff: a ring of small puffs around a soft inner ear.
        val innerR = earR * 0.62f
        for (i in 0 until 9) {
            val angle = i * 2f * PI.toFloat() / 9f
            drawCircle(
                color = Color(0xFFF6F1E7),
                radius = earR * 0.30f,
                center = Offset(earX + innerR * 0.82f * cos(angle), earY + innerR * 0.82f * sin(angle)),
            )
        }
        drawSphereOval(
            topLeft = Offset(earX - innerR, earY - innerR),
            size = Size(2f * innerR, 2f * innerR),
            palette = BuhoCream, pose = pose, u = u, specularAlpha = 0.15f, outlineAlpha = 0f, rim = false,
        )
        drawOval(
            color = p.cheek.copy(alpha = 0.35f),
            topLeft = Offset(earX - innerR * 0.45f, earY - innerR * 0.3f),
            size = Size(innerR * 0.9f, innerR * 0.75f),
        )
    }

    // Arms: one always cradles his eucalyptus sprig, both rise to celebrate.
    val handY = handYFor(mood, cy, u)
    for (sideSign in listOf(-1f, 1f)) {
        drawArm(
            shoulder = Offset(bodyX + sideSign * 0.32f * u, cy + 0.10f * u),
            hand = Offset(bodyX + sideSign * 0.43f * u, handY),
            u = u, armColor = p.deep, handColor = p.mid,
        )
    }
    // The sprig rides in his left paw, on a middle parallax layer.
    val sprigX = bodyX - 0.43f * u + pose.turn * 0.03f * u
    val sprigY = handY
    rotate(degrees = -18f + 5f * pose.wave, pivot = Offset(sprigX, sprigY)) {
        drawLine(
            color = Color(0xFF4E7A5F),
            start = Offset(sprigX, sprigY + 0.05f * u),
            end = Offset(sprigX, sprigY - 0.16f * u),
            strokeWidth = 0.014f * u, cap = StrokeCap.Round,
        )
        for ((dy, sideSign) in listOf(-0.05f to -1f, -0.10f to 1f, -0.15f to -1f)) {
            rotate(degrees = sideSign * 38f, pivot = Offset(sprigX, sprigY + dy * u)) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFA8D5B5), p.accent, Color(0xFF4E7A5F)),
                        center = Offset(sprigX - 0.01f * u, sprigY + dy * u - 0.02f * u),
                        radius = 0.07f * u,
                    ),
                    topLeft = Offset(sprigX - 0.028f * u, sprigY + dy * u - 0.085f * u),
                    size = Size(0.056f * u, 0.095f * u),
                )
            }
        }
    }

    // Round grey body with a cream belly.
    drawSphereOval(
        topLeft = Offset(bodyX - 0.36f * u, cy - 0.30f * u),
        size = Size(0.72f * u, 0.72f * u),
        palette = p, pose = pose, u = u,
    )
    val bellyX = cx + pose.turn * 0.04f * u
    drawSphereOval(
        topLeft = Offset(bellyX - 0.19f * u, cy + 0.10f * u),
        size = Size(0.38f * u, 0.32f * u),
        palette = BuhoCream, pose = pose, u = u, specularAlpha = 0.18f, outlineAlpha = 0.08f, rim = false,
    )
    // Feet with toe lines.
    for (sideSign in listOf(-1f, 1f)) {
        val footX = cx + sideSign * 0.17f * u
        drawOval(
            color = p.shade,
            topLeft = Offset(footX - 0.085f * u, cy + 0.40f * u),
            size = Size(0.17f * u, 0.07f * u),
        )
        for (toe in -1..1) {
            drawLine(
                color = p.ink.copy(alpha = 0.35f),
                start = Offset(footX + toe * 0.04f * u, cy + 0.42f * u),
                end = Offset(footX + toe * 0.04f * u, cy + 0.455f * u),
                strokeWidth = 0.010f * u, cap = StrokeCap.Round,
            )
        }
    }

    // Face: small sleepy eyes either side of the famous big nose.
    val faceX = cx + pose.turn * 0.085f * u
    val faceY = pose.nod * 0.05f * u
    val cheekAlpha = when (mood) {
        TomatoMood.Break, TomatoMood.Completed -> 0.7f
        else -> 0.5f
    }
    drawCheeks(faceX, cy + faceY + 0.10f * u, 0.24f, u, p.cheek, cheekAlpha, width = 0.12f)
    drawEyes(mood, pose, faceX, cy + faceY - 0.04f * u, 0.205f, u, p.ink, EyeStyle.ROUND)
    // The nose: a tall dark oval with its own shine, front and centre.
    val noseTop = Offset(faceX - 0.082f * u, cy + faceY - 0.135f * u)
    val noseSize = Size(0.164f * u, 0.235f * u)
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color(0xFF6B7C8F), 0.4f to Color(0xFF46566A),
                0.8f to Color(0xFF33404F), 1f to Color(0xFF27313F),
            ),
            center = Offset(faceX - 0.035f * u - pose.turn * 0.02f * u, cy + faceY - 0.07f * u),
            radius = 0.20f * u,
        ),
        topLeft = noseTop,
        size = noseSize,
    )
    drawArc(
        color = Color.White.copy(alpha = 0.30f + 0.2f * abs(pose.turn)),
        startAngle = if (pose.turn >= 0f) -55f else 125f, sweepAngle = 95f, useCenter = false,
        topLeft = Offset(noseTop.x + 0.008f * u, noseTop.y + 0.008f * u),
        size = Size(noseSize.width - 0.016f * u, noseSize.height - 0.016f * u),
        style = Stroke(width = 0.012f * u, cap = StrokeCap.Round),
    )
    rotate(degrees = -20f, pivot = Offset(faceX - 0.035f * u, cy + faceY - 0.075f * u)) {
        drawOval(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(faceX - 0.065f * u, cy + faceY - 0.10f * u),
            size = Size(0.06f * u, 0.035f * u),
        )
    }
    drawCircle(color = Color.White.copy(alpha = 0.75f), radius = 0.011f * u, center = Offset(faceX - 0.045f * u, cy + faceY - 0.095f * u))
    drawMouth(mood, faceX, cy + faceY + 0.155f * u, u, p.ink, p.cheek)
}

// ---------------------------------------------------------------------------
// Gato, the playful tabby: stripes, whiskers, bell collar, flicking tail.
// ---------------------------------------------------------------------------

private val GatoPalette = Palette(
    highlight = Color(0xFFFFD9A8),
    light = Color(0xFFFFBE78),
    mid = Color(0xFFF79D4E),
    deep = Color(0xFFE87F2E),
    shade = Color(0xFFC9641F),
    cheek = Color(0xFFFF8FA3),
    ink = Color(0xFF4A2E1B),
    accent = Color(0xFF3E9187),
)

private fun DrawScope.drawGato(mood: TomatoMood, pose: Pose, u: Float, cx: Float, cy: Float) {
    val p = GatoPalette
    val bodyX = cx + pose.turn * 0.015f * u
    // Tail curls out behind him and flicks: fast when hunting a phase, still
    // when asleep. It counter-moves against the turn for depth.
    val flick = when (mood) {
        TomatoMood.Focusing -> 9f * pose.wave
        TomatoMood.Completed -> 12f * pose.wave
        TomatoMood.Idle -> 5f * pose.wave
        TomatoMood.Break -> 2f * pose.wave
        TomatoMood.Paused -> 0f
    }
    val tailBase = Offset(bodyX + 0.30f * u - pose.turn * 0.02f * u, cy + 0.30f * u)
    rotate(degrees = flick, pivot = tailBase) {
        val tail = Path().apply {
            moveTo(tailBase.x, tailBase.y)
            quadraticBezierTo(cx + 0.485f * u, cy + 0.28f * u, cx + 0.46f * u, cy + 0.02f * u)
            quadraticBezierTo(cx + 0.44f * u, cy - 0.12f * u, cx + 0.38f * u, cy - 0.18f * u)
        }
        drawPath(tail, p.deep, style = Stroke(width = 0.075f * u, cap = StrokeCap.Round))
        drawPath(
            tail,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.25f), Color.Transparent),
                startY = cy - 0.18f * u, endY = cy + 0.30f * u,
            ),
            style = Stroke(width = 0.030f * u, cap = StrokeCap.Round),
        )
        // Tail stripes and a cream tip.
        for ((dx, dy, angle) in listOf(
            Triple(0.465f, 0.16f, -18f),
            Triple(0.455f, 0.02f, -8f),
            Triple(0.42f, -0.10f, 12f),
        )) {
            rotate(degrees = angle, pivot = Offset(cx + dx * u, cy + dy * u)) {
                drawLine(
                    color = p.shade,
                    start = Offset(cx + (dx - 0.038f) * u, cy + dy * u),
                    end = Offset(cx + (dx + 0.038f) * u, cy + dy * u),
                    strokeWidth = 0.020f * u, cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(color = Color(0xFFFFF3DC), radius = 0.040f * u, center = Offset(cx + 0.38f * u, cy - 0.18f * u))
    }

    // Pointy ears with pink inners, middle parallax layer.
    for (sideSign in listOf(-1f, 1f)) {
        val earX = cx + pose.turn * 0.045f * u + sideSign * 0.235f * u
        val earY = cy - 0.24f * u + pose.nod * 0.03f * u
        rotate(degrees = sideSign * (10f + 3f * pose.wave), pivot = Offset(earX, earY)) {
            val ear = Path().apply {
                moveTo(earX - 0.10f * u, earY + 0.06f * u)
                quadraticBezierTo(earX - 0.06f * u, earY - 0.10f * u, earX + sideSign * 0.015f * u, earY - 0.19f * u)
                quadraticBezierTo(earX + 0.07f * u, earY - 0.08f * u, earX + 0.105f * u, earY + 0.06f * u)
                quadraticBezierTo(earX, earY + 0.10f * u, earX - 0.10f * u, earY + 0.06f * u)
                close()
            }
            drawPath(
                ear,
                brush = Brush.radialGradient(
                    colors = listOf(p.light, p.mid, p.shade),
                    center = Offset(earX - 0.03f * u, earY - 0.06f * u),
                    radius = 0.20f * u,
                ),
            )
            val inner = Path().apply {
                moveTo(earX - 0.05f * u, earY + 0.03f * u)
                quadraticBezierTo(earX - 0.03f * u, earY - 0.06f * u, earX + sideSign * 0.01f * u, earY - 0.12f * u)
                quadraticBezierTo(earX + 0.04f * u, earY - 0.04f * u, earX + 0.055f * u, earY + 0.03f * u)
                quadraticBezierTo(earX, earY + 0.055f * u, earX - 0.05f * u, earY + 0.03f * u)
                close()
            }
            drawPath(inner, Color(0xFFFFB3C1))
        }
    }

    // Arms and cream paws.
    val handY = handYFor(mood, cy, u)
    for (sideSign in listOf(-1f, 1f)) {
        drawArm(
            shoulder = Offset(bodyX + sideSign * 0.33f * u, cy + 0.10f * u),
            hand = Offset(bodyX + sideSign * 0.44f * u, handY),
            u = u, armColor = p.deep, handColor = Color(0xFFFFF3DC),
        )
    }

    // Round tabby body, cream belly and muzzle.
    drawSphereOval(
        topLeft = Offset(bodyX - 0.37f * u, cy - 0.29f * u),
        size = Size(0.74f * u, 0.71f * u),
        palette = p, pose = pose, u = u,
    )
    val bellyX = cx + pose.turn * 0.04f * u
    drawSphereOval(
        topLeft = Offset(bellyX - 0.185f * u, cy + 0.13f * u),
        size = Size(0.37f * u, 0.29f * u),
        palette = BuhoCream, pose = pose, u = u, specularAlpha = 0.18f, outlineAlpha = 0.08f, rim = false,
    )
    // Side stripes hugging the body, shifting a little with the turn.
    for (sideSign in listOf(-1f, 1f)) {
        for (i in 0 until 3) {
            val stripeY = cy + (-0.02f + i * 0.11f) * u
            drawArc(
                color = p.shade.copy(alpha = 0.55f),
                startAngle = if (sideSign < 0) 130f else -50f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(bodyX + sideSign * 0.24f * u - 0.09f * u + pose.turn * 0.03f * u, stripeY - 0.07f * u),
                size = Size(0.18f * u, 0.14f * u),
                style = Stroke(width = 0.020f * u, cap = StrokeCap.Round),
            )
        }
    }
    // Feet with toe lines.
    for (sideSign in listOf(-1f, 1f)) {
        val footX = cx + sideSign * 0.17f * u
        drawOval(
            color = Color(0xFFFFF3DC),
            topLeft = Offset(footX - 0.085f * u, cy + 0.40f * u),
            size = Size(0.17f * u, 0.07f * u),
        )
        drawOval(
            color = p.shade.copy(alpha = 0.25f),
            topLeft = Offset(footX - 0.085f * u, cy + 0.40f * u),
            size = Size(0.17f * u, 0.07f * u),
            style = Stroke(width = 0.010f * u),
        )
        for (toe in -1..1) {
            drawLine(
                color = p.shade.copy(alpha = 0.6f),
                start = Offset(footX + toe * 0.04f * u, cy + 0.42f * u),
                end = Offset(footX + toe * 0.04f * u, cy + 0.455f * u),
                strokeWidth = 0.010f * u, cap = StrokeCap.Round,
            )
        }
    }

    // Face: forehead stripes, slit-pupil eyes, whiskers, bell collar.
    val faceX = cx + pose.turn * 0.085f * u
    val faceY = pose.nod * 0.05f * u
    for (dx in listOf(-0.07f, 0f, 0.07f)) {
        drawLine(
            color = p.shade.copy(alpha = 0.65f),
            start = Offset(faceX + dx * u, cy + faceY - 0.255f * u),
            end = Offset(faceX + dx * 0.8f * u, cy + faceY - 0.185f * u),
            strokeWidth = 0.020f * u, cap = StrokeCap.Round,
        )
    }
    val cheekAlpha = when (mood) {
        TomatoMood.Break, TomatoMood.Completed -> 0.65f
        else -> 0.45f
    }
    drawCheeks(faceX, cy + faceY + 0.095f * u, 0.245f, u, p.cheek, cheekAlpha, width = 0.11f)
    // Cream muzzle puffs under the nose.
    for (sideSign in listOf(-1f, 1f)) {
        drawOval(
            color = Color(0xFFFFF3DC).copy(alpha = 0.9f),
            topLeft = Offset(faceX + sideSign * 0.055f * u - 0.065f * u, cy + faceY + 0.045f * u),
            size = Size(0.13f * u, 0.095f * u),
        )
    }
    drawEyes(
        mood, pose, faceX, cy + faceY - 0.03f * u, 0.14f, u, p.ink,
        EyeStyle.SLIT, iris = Color(0xFF58B368),
    )
    // Pink nose.
    val nose = Path().apply {
        moveTo(faceX - 0.032f * u, cy + faceY + 0.055f * u)
        quadraticBezierTo(faceX, cy + faceY + 0.042f * u, faceX + 0.032f * u, cy + faceY + 0.055f * u)
        quadraticBezierTo(faceX + 0.015f * u, cy + faceY + 0.09f * u, faceX, cy + faceY + 0.095f * u)
        quadraticBezierTo(faceX - 0.015f * u, cy + faceY + 0.09f * u, faceX - 0.032f * u, cy + faceY + 0.055f * u)
        close()
    }
    drawPath(nose, Color(0xFFF2789F))
    drawCircle(color = Color.White.copy(alpha = 0.65f), radius = 0.008f * u, center = Offset(faceX - 0.012f * u, cy + faceY + 0.06f * u))
    drawMouth(mood, faceX, cy + faceY + 0.135f * u, u, p.ink, p.cheek, style = MouthStyle.CAT)
    // Whiskers fan out with the face layer.
    for (sideSign in listOf(-1f, 1f)) {
        for ((dy, tilt) in listOf(-0.015f to -0.035f, 0.02f to 0f, 0.055f to 0.035f)) {
            drawLine(
                color = Color.White.copy(alpha = 0.75f),
                start = Offset(faceX + sideSign * 0.10f * u, cy + faceY + (0.075f + dy) * u),
                end = Offset(faceX + sideSign * 0.30f * u, cy + faceY + (0.075f + dy + tilt) * u),
                strokeWidth = 0.009f * u, cap = StrokeCap.Round,
            )
        }
    }
    // Teal collar with a gold bell that swings as he moves.
    drawArc(
        color = p.accent,
        startAngle = 25f, sweepAngle = 130f, useCenter = false,
        topLeft = Offset(faceX - 0.17f * u, cy + faceY + 0.10f * u),
        size = Size(0.34f * u, 0.24f * u),
        style = Stroke(width = 0.032f * u, cap = StrokeCap.Round),
    )
    val bellX = faceX + 0.02f * u * pose.wave
    val bellY = cy + faceY + 0.245f * u
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE29A), Color(0xFFF0B93E), Color(0xFFC98A1B)),
            center = Offset(bellX - 0.012f * u, bellY - 0.014f * u),
            radius = 0.05f * u,
        ),
        radius = 0.038f * u,
        center = Offset(bellX, bellY),
    )
    drawLine(
        color = Color(0xFF8A5E10),
        start = Offset(bellX - 0.028f * u, bellY + 0.012f * u),
        end = Offset(bellX + 0.028f * u, bellY + 0.012f * u),
        strokeWidth = 0.009f * u, cap = StrokeCap.Round,
    )
    drawCircle(color = Color.White.copy(alpha = 0.8f), radius = 0.009f * u, center = Offset(bellX - 0.014f * u, bellY - 0.016f * u))
}

@Preview(showBackground = true, widthDp = 400)
@Composable
private fun FocusMascotsPreview() {
    // Animations off: the preview shows the exact static pose of each friend.
    CompositionLocalProvider(LocalAnimationsEnabled provides false) {
        Row {
            FocusCharacter.entries.forEach { character ->
                FocusMascot(
                    character = character,
                    mood = TomatoMood.Idle,
                    modifier = Modifier.size(76.dp),
                    interactive = false,
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 400)
@Composable
private fun FocusMascotsMoodsPreview() {
    CompositionLocalProvider(LocalAnimationsEnabled provides false) {
        Row {
            TomatoMood.entries.forEach { mood ->
                FocusMascot(
                    character = FocusCharacter.GATO,
                    mood = mood,
                    modifier = Modifier.size(76.dp),
                    interactive = false,
                )
            }
        }
    }
}
