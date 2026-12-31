package com.thepoo7an.unimate.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Calibrated motion language for UniMate: responsive, tactile, and calm
 * (no exaggerated bounce or sluggish fades).
 */
object UniMateMotion {
    val DecelEasing = CubicBezierEasing(0.18f, 0.90f, 0.24f, 1.0f)

    val PressSpring = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow
    )

    val TabIconSpring = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * GPU-only staggered entrance animation (alpha + subtle upward settle) for top-level cards.
 * Uses graphicsLayer so layout passes and list scrolling stay completely unaffected.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    delayStepMs: Int = 55,
    durationMs: Int = 420
): Modifier = composed {
    val clampedIndex = index.coerceIn(0, 6)
    val progress = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { 16.dp.toPx() }

    LaunchedEffect(Unit) {
        if (clampedIndex > 0) {
            delay((clampedIndex * delayStepMs).toLong())
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = UniMateMotion.DecelEasing)
        )
    }

    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * offsetPx
    }
}

/**
 * Smooth physical compression on touch-down for clickable glass cards and controls.
 */
fun Modifier.pressableScale(
    pressed: Boolean,
    pressedScale: Float = 0.976f
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = UniMateMotion.PressSpring,
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Quiet, refined breathing status dot used for active exams/tasks or live indicators.
 */
@Composable
fun AnimatedPulseDot(
    color: Color,
    dotSize: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val ringScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_scale"
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(dotSize * 2f)
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = ringAlpha
                }
                .background(color = color, shape = CircleShape)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .background(color = color, shape = CircleShape)
        )
    }
}
