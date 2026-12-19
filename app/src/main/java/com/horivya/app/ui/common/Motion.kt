package com.horivya.app.ui.common

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Motion for the whole app (1.0.1): one place for durations, entrances and press feedback so
 * every screen moves the same quiet way. Durations stay in the 150-350 ms band and nothing
 * travels far: a short fade with a few dp of rise, never a bounce or a spin.
 *
 * Two switches can turn it all off, and both are honoured everywhere through
 * [rememberAnimationsEnabled]:
 *  - the user's own preference ([LocalAnimationsEnabled], fed from
 *    `Settings.animationsEnabled` by the app root; the toggle lives in Appearance), and
 *  - the system "remove animations" setting (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`),
 *    which is checked even where no provider is installed (onboarding, quick add), so the
 *    accessibility choice always wins.
 * When either is off, animations resolve instantly (snap / no transition) instead of being
 * skipped structurally, so layout, semantics and tests see exactly the same tree.
 */
object Motion {
    /** Press feedback, colour and small state changes. */
    const val FastMillis = 150

    /** Screen/tab transitions, expansions, entrances. */
    const val MediumMillis = 220

    /** Progress rings/bars and the "+1" reward: long enough to read, never slow. */
    const val SlowMillis = 320

    /** Extra delay per step of a staggered entrance; capped so late cards never lag. */
    const val StaggerStepMillis = 45
    const val StaggerMaxSteps = 8

    /** How far an entering card rises, in dp. */
    const val EntranceRiseDp = 14

    /** Scale of a pressed chip/button. Subtle: felt, not seen from across the room. */
    const val PressedScale = 0.97f
}

/**
 * The user's animations preference. Provided once by the app root from
 * `Settings.animationsEnabled`; defaults to true where nothing provides it.
 * Read it through [rememberAnimationsEnabled], which also applies the system setting.
 */
val LocalAnimationsEnabled = staticCompositionLocalOf { true }

/**
 * True only when animations may actually run: the user preference is on AND the system has
 * not removed animations. Re-read on every composition entry (remembered per context), so
 * turning the system setting on and coming back to the app takes effect.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val preference = LocalAnimationsEnabled.current
    val context = LocalContext.current
    val systemAllows = remember(context) {
        // ANIMATOR_DURATION_SCALE is 0 exactly when "Remove animations" is on in
        // Accessibility settings (or animations are off in developer options).
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        scale != 0f
    }
    return preference && systemAllows
}

/** A tween of [durationMillis], or an instant snap when animations are off. */
fun <T> motionTween(enabled: Boolean, durationMillis: Int = Motion.MediumMillis, delayMillis: Int = 0): FiniteAnimationSpec<T> =
    if (enabled) tween(durationMillis = durationMillis, delayMillis = delayMillis) else snap()

/**
 * Staggered entrance for cards and sections: fade in while rising a few dp, delayed by
 * [index] steps (capped). Reusable on any screen — Hoy uses it for its top cards; Más and
 * Ajustes can adopt it item by item later with the same indices. No-op (plain modifier,
 * no graphics layer) when animations are off, so nothing is ever left invisible.
 */
@Composable
fun Modifier.staggeredEntrance(index: Int = 0, rise: Dp = Motion.EntranceRiseDp.dp): Modifier {
    if (!rememberAnimationsEnabled()) return this
    // Saveable so scrolling a card away and back (or switching tabs) does not replay it.
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val delay = index.coerceIn(0, Motion.StaggerMaxSteps) * Motion.StaggerStepMillis
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = Motion.MediumMillis, delayMillis = delay),
        label = "staggeredEntrance",
    )
    val risePx = with(LocalDensity.current) { rise.toPx() }
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * risePx
    }
}

/**
 * Tactile press feedback for chips and buttons: a small scale-down while pressed, on top of
 * the Material ripple the component already draws. Pass the same [interactionSource] the
 * component receives so both react to the same press. Instant when animations are off.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = Motion.PressedScale,
): Modifier {
    val enabled = rememberAnimationsEnabled()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = motionTween(enabled, Motion.FastMillis),
        label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * Smooth expand/collapse for accordion-like sections (subtasks, completed tasks, AI options):
 * fade plus vertical expand, or an instant toggle when animations are off. Content keeps its
 * semantics either way; nothing is announced differently.
 */
@Composable
fun AnimatedExpand(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val enabled = rememberAnimationsEnabled()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (enabled) {
            fadeIn(tween(Motion.MediumMillis)) + expandVertically(tween(Motion.MediumMillis))
        } else EnterTransition.None,
        exit = if (enabled) {
            fadeOut(tween(Motion.FastMillis)) + shrinkVertically(tween(Motion.FastMillis))
        } else ExitTransition.None,
    ) { content() }
}

/** [animateContentSize] with the shared duration, or no size animation when off. */
@Composable
fun Modifier.motionContentSize(): Modifier =
    if (rememberAnimationsEnabled()) {
        this.animateContentSize(animationSpec = tween(Motion.MediumMillis))
    } else this

/**
 * A 0..1 fraction (progress ring, weekly-goal bar) animated to [target] over
 * [Motion.SlowMillis]; jumps straight there when animations are off.
 */
@Composable
fun rememberAnimatedFraction(target: Float, label: String = "fraction"): Float {
    val enabled = rememberAnimationsEnabled()
    val value by animateFloatAsState(
        targetValue = target.coerceIn(0f, 1f),
        animationSpec = motionTween(enabled, Motion.SlowMillis),
        label = label,
    )
    return value
}

/**
 * Gentle breathing scale for the AI orb while it thinks or listens: between [minScale] and
 * [maxScale], eased back to exactly 1f when it stops. Driven by a cancellable [Animatable]
 * rather than an infinite transition, so an idle orb runs no animation clock at all (and
 * Compose tests can always reach idle). Exactly 1f when animations are off; the orb still
 * shows its state by colour and label.
 */
@Composable
fun rememberPulseScale(
    active: Boolean,
    minScale: Float = 0.96f,
    maxScale: Float = 1.06f,
    periodMillis: Int = 900,
): Float {
    val enabled = rememberAnimationsEnabled()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(active, enabled) {
        if (active && enabled) {
            while (true) {
                scale.animateTo(maxScale, tween(periodMillis, easing = LinearEasing))
                scale.animateTo(minScale, tween(periodMillis, easing = LinearEasing))
            }
        } else {
            scale.animateTo(1f, motionTween(enabled, Motion.MediumMillis))
        }
    }
    return scale.value
}
