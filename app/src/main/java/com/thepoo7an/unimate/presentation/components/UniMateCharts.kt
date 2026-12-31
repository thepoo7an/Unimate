package com.thepoo7an.unimate.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.presentation.util.PersianDigits

data class GpaTrendPoint(
    val semesterId: String,
    val label: String,
    val gpa: Double
)

@Composable
fun CircularProgressRing(
    progress: Float,
    centerValue: String,
    centerLabel: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ringSize: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val clampedTarget = progress.coerceIn(0f, 1f)
    var launchTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(clampedTarget) {
        launchTarget = clampedTarget
    }
    val animatedProgress by animateFloatAsState(
        targetValue = launchTarget,
        animationSpec = tween(durationMillis = 780, easing = UniMateMotion.DecelEasing),
        label = "ring_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(ringSize)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val radius = (size.width - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                val sweep = animatedProgress * 360f
                // Refined architectural outer sheen instead of heavy neon glow
                drawArc(
                    color = accentColor.copy(alpha = 0.11f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.45f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.72f),
                            accentColor,
                            accentColor.copy(alpha = 0.96f)
                        )
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Crisp tip highlight anchoring the arc head
                val tipRad = (-90f + sweep) * (PI / 180.0)
                val tip = Offset(
                    x = center.x + (radius * cos(tipRad)).toFloat(),
                    y = center.y + (radius * sin(tipRad)).toFloat()
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = strokePx * 0.28f,
                    center = tip
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (!centerLabel.isNullOrBlank()) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SemesterGpaTrendChart(
    points: List<GpaTrendPoint>,
    maxGrade: Double,
    probationThreshold: Double,
    language: AppLanguage,
    lineColor: Color = MaterialTheme.colorScheme.tertiary,
    warningColor: Color = MaterialTheme.colorScheme.error,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    gridColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val minDomain = (points.minOf { it.gpa }.coerceAtMost(probationThreshold) - 2.0).coerceAtLeast(0.0)
    val maxDomain = maxGrade.coerceAtLeast(points.maxOf { it.gpa } + 0.5)
    val domainSpan = (maxDomain - minDomain).coerceAtLeast(1.0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val topPad = 14.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val chartH = (h - topPad - bottomPad).coerceAtLeast(1f)

            fun yFor(gpa: Double): Float {
                val norm = ((gpa - minDomain) / domainSpan).toFloat().coerceIn(0f, 1f)
                return topPad + chartH * (1f - norm)
            }

            // Horizontal reference lines
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val gy = topPad + chartH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Probation threshold dashed guideline
            if (probationThreshold in minDomain..maxDomain) {
                val py = yFor(probationThreshold)
                drawLine(
                    color = warningColor.copy(alpha = 0.55f),
                    start = Offset(0f, py),
                    end = Offset(w, py),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            val coords = if (points.size == 1) {
                listOf(Offset(w / 2f, yFor(points.first().gpa)))
            } else {
                points.mapIndexed { idx, pt ->
                    val x = (idx.toFloat() / (points.size - 1).toFloat()) * w
                    Offset(x, yFor(pt.gpa))
                }
            }

            if (coords.size > 1) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, topPad + chartH)
                    lineTo(coords.first().x, topPad + chartH)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.30f),
                            lineColor.copy(alpha = 0.02f)
                        ),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )

                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = lineColor.copy(alpha = 0.25f),
                    radius = 8.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = surfaceColor,
                    radius = 5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = lineColor,
                    radius = 3.2.dp.toPx(),
                    center = pt
                )
            }
        }

        // Bottom semester labels + numeric GPA pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f, fill = points.size > 1)
                ) {
                    Text(
                        text = PersianDigits.formatDecimal(pt.gpa, 2, language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = lineColor,
                        maxLines = 1
                    )
                    Text(
                        text = PersianDigits.format(pt.label, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
