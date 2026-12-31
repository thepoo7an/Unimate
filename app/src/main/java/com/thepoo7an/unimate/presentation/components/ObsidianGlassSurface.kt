package com.thepoo7an.unimate.presentation.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Ambient atmospheric backdrop combining slowly breathing radial glows with an ultra-subtle
 * Persian 8-point geometric Girih lattice so glass surfaces feel alive and handcrafted.
 */
@Composable
fun PersianLatticeBackdrop(
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val latticeStroke = MaterialTheme.colorScheme.primary.copy(alpha = 0.048f)
    val accentStroke = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.032f)

    val ambient = rememberInfiniteTransition(label = "backdrop_ambient")
    val glowDrift by ambient.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_drift"
    )
    val starAngle by ambient.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_angle"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = maxOf(w, h)

            // Gently drifting upper ambient glow
            val upperCenter = Offset(
                x = w * (0.80f + 0.08f * glowDrift),
                y = h * (0.06f + 0.04f * glowDrift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.13f + 0.03f * glowDrift),
                        secondary.copy(alpha = 0.045f),
                        Color.Transparent
                    ),
                    center = upperCenter,
                    radius = maxDim * 0.54f
                ),
                radius = maxDim * 0.54f,
                center = upperCenter
            )

            // Gently drifting emerald lower-start counter-glow
            val lowerCenter = Offset(
                x = w * (0.16f - 0.06f * glowDrift),
                y = h * (0.84f - 0.05f * glowDrift)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = 0.09f + 0.025f * (1f - glowDrift)),
                        Color.Transparent
                    ),
                    center = lowerCenter,
                    radius = maxDim * 0.46f
                ),
                radius = maxDim * 0.46f,
                center = lowerCenter
            )

            // Subtle Persian 8-point star motif with barely-perceptible slow rotation
            val motifCenter = Offset(w * 0.18f, min(w, h) * 0.24f)
            val starSize = min(w, h) * 0.42f
            val strokePx = 1.dp.toPx()

            fun drawDiamond(cx: Float, cy: Float, r: Float, color: Color) {
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(path = path, color = color, style = Stroke(width = strokePx))
            }

            rotate(degrees = starAngle, pivot = motifCenter) {
                drawDiamond(motifCenter.x, motifCenter.y, starSize * 0.50f, latticeStroke)
                rotate(degrees = 45f, pivot = motifCenter) {
                    drawDiamond(motifCenter.x, motifCenter.y, starSize * 0.50f, latticeStroke)
                }
            }
            rotate(degrees = -starAngle * 0.8f, pivot = motifCenter) {
                drawDiamond(motifCenter.x, motifCenter.y, starSize * 0.34f, accentStroke)
                rotate(degrees = 45f, pivot = motifCenter) {
                    drawDiamond(motifCenter.x, motifCenter.y, starSize * 0.34f, accentStroke)
                }
            }

            // Delicate outer framing circles echoing classic geometric tiling
            drawCircle(
                color = latticeStroke.copy(alpha = latticeStroke.alpha * 0.7f),
                radius = starSize * 0.52f,
                center = motifCenter,
                style = Stroke(width = strokePx)
            )
            drawCircle(
                color = accentStroke.copy(alpha = accentStroke.alpha * 0.8f),
                radius = starSize * 0.72f,
                center = motifCenter,
                style = Stroke(width = strokePx * 0.8f)
            )
        }
    }
}

/**
 * Translucent Obsidian Glass card with subtle vertical sheen, a machined top specular rim,
 * and smooth spring compression when tapped.
 */
@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val topSurface = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.66f)
    val bottomSurface = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f)
    val rimColor = (accentBorder ?: MaterialTheme.colorScheme.onSurface).copy(
        alpha = if (accentBorder != null) 0.34f else 0.14f
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            (accentBorder ?: MaterialTheme.colorScheme.primary).copy(alpha = if (accentBorder != null) 0.42f else 0.24f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.34f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        )
    )
    val specularBrush = Brush.horizontalGradient(
        colors = listOf(Color.Transparent, rimColor, Color.Transparent)
    )

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        OutlinedCard(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, borderBrush),
            modifier = modifier.pressableScale(pressed = isPressed)
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(colors = listOf(topSurface, bottomSurface))
                )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(1.dp)
                        .background(specularBrush)
                )
                content()
            }
        }
    } else {
        OutlinedCard(
            shape = shape,
            colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, borderBrush),
            modifier = modifier
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.verticalGradient(colors = listOf(topSurface, bottomSurface))
                )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(1.dp)
                        .background(specularBrush)
                )
                content()
            }
        }
    }
}
