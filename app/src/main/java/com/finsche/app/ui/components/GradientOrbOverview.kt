package com.finsche.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.finsche.app.core.theme.LocalReducedMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.domain.model.CategoryBreakdown
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class OrbPalette(
    val coreColors: List<Color>,
    val arcColors: List<Color>
) {
    SPENDING(
        coreColors = listOf(
            Color(0xFF4F46E5), // Deep electric blue-indigo
            Color(0xFF7C3AED), // Vibrant violet
            Color(0xFFEC4899), // Magenta rose
            Color(0xFFFF6B35)  // Warm coral-orange
        ),
        arcColors = listOf(
            Color(0xFF5B21B6), // Royal purple
            Color(0xFFEF4444), // Coral red
            Color(0xFFF59E0B), // Warm amber
            Color(0xFFD946EF), // Fuchsia
            Color(0xFF3B82F6)  // Bright blue
        )
    ),
    INCOME(
        coreColors = listOf(
            Color(0xFF1D4ED8), // Deep blue
            Color(0xFF4F46E5), // Indigo
            Color(0xFF0D9488), // Teal
            Color(0xFF34D399)  // Emerald
        ),
        arcColors = listOf(
            Color(0xFF10B981), // Emerald
            Color(0xFF06B6D4), // Cyan
            Color(0xFF6366F1), // Indigo
            Color(0xFF2DD4BF), // Mint teal
            Color(0xFF8B5CF6)  // Violet
        )
    ),
    SAVINGS(
        coreColors = listOf(
            Color(0xFF4338CA), // Indigo
            Color(0xFF7C3AED), // Violet
            Color(0xFF2563EB), // Blue
            Color(0xFF2DD4BF)  // Teal
        ),
        arcColors = listOf(
            Color(0xFF7C3AED), // Violet
            Color(0xFF2DD4BF), // Teal
            Color(0xFF3B82F6), // Blue
            Color(0xFF10B981), // Emerald
            Color(0xFFA855F7)  // Purple
        )
    )
}

/**
 * Colorful gradient orb surrounded by curved percentage indicator arcs and radial percentage labels.
 * Strictly privacy-first: displays percentages ONLY — never monetary amounts.
 */
@Composable
fun GradientOrbChart(
    breakdowns: List<CategoryBreakdown>,
    palette: OrbPalette,
    modifier: Modifier = Modifier
) {
    var play by remember { mutableStateOf(false) }
    LaunchedEffect(breakdowns, palette) {
        play = false
        play = true
    }
    val reducedMotion = LocalReducedMotion.current
    val sweepFactor by animateFloatAsState(
        targetValue = if (play || reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 850, easing = FastOutSlowInEasing),
        label = "orb_arc_sweep"
    )
    val infinite = rememberInfiniteTransition(label = "orb_breathe")
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_shimmer"
    )

    val headingColor = FinscheAdaptiveColors.heading
    val trackColor = FinscheAdaptiveColors.chartTrack
    val isDark = LocalFinscheDarkTheme.current

    // Largest-remainder rounding ensures displayed percentages sum cleanly to 100%
    val roundedPercentages = remember(breakdowns) {
        if (breakdowns.isEmpty()) emptyList()
        else {
            val rawInts = breakdowns.map { it.percentage.toInt() }
            val remainders = breakdowns.mapIndexed { idx, item ->
                idx to (item.percentage - rawInts[idx])
            }.sortedByDescending { it.second }
            val adjusted = rawInts.toMutableList()
            var diff = (100 - adjusted.sum()).coerceAtLeast(0)
            var rIdx = 0
            while (diff > 0 && remainders.isNotEmpty()) {
                val target = remainders[rIdx % remainders.size].first
                adjusted[target]++
                diff--
                rIdx++
            }
            adjusted
        }
    }

    // Compute arc start & mid angles matching reference (starting upper-left/bottom-left so labels spread nicely)
    val segments = remember(breakdowns) {
        val list = mutableListOf<Triple<Float, Float, Int>>() // startDeg, sweepDeg, idx
        var cursor = 135f
        breakdowns.forEachIndexed { idx, item ->
            val sweep = (item.percentage / 100f) * 360f
            list.add(Triple(cursor, sweep, idx))
            cursor += sweep
        }
        list
    }

    val containerWidth = 286.dp
    val containerHeight = 228.dp
    val orbDiameter = 152.dp
    val arcDiameter = 178.dp
    val labelRadius = 110.dp
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(containerWidth)
                .height(containerHeight),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier.size(arcDiameter)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val orbR = (orbDiameter / 2f).toPx()
                val arcStroke = 4.5.dp.toPx()
                val arcInset = arcStroke / 2f
                val arcSize = Size(size.width - arcStroke, size.height - arcStroke)

                // Subtle outer halo ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.coreColors[1].copy(alpha = if (isDark) 0.22f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = size.width * 0.52f
                    ),
                    radius = size.width * 0.52f,
                    center = Offset(cx, cy)
                )

                // Soft track behind curved arcs
                drawArc(
                    color = trackColor.copy(alpha = if (isDark) 0.45f else 0.65f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Thin colourful curved percentage arcs surrounding the orb
                if (segments.isNotEmpty()) {
                    val gap = if (segments.size > 1) 7f else 0f
                    segments.forEach { (start, sweep, idx) ->
                        val animSweep = (sweep * sweepFactor - gap).coerceAtLeast(1.5f)
                        val arcColor = palette.arcColors[idx % palette.arcColors.size]
                        drawArc(
                            color = arcColor,
                            startAngle = start + gap / 2f,
                            sweepAngle = animSweep,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )
                    }
                }

                // White/surface separator ring around orb
                drawCircle(
                    color = if (isDark) Color(0xFF151933) else Color.White,
                    radius = orbR + 3.dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Multicolour gradient orb core (diagonal sweep + subtle breathing highlight)
                val shift = (shimmer - 0.5f) * 26f
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = palette.coreColors,
                        start = Offset(cx - orbR + shift, cy + orbR * 0.55f),
                        end = Offset(cx + orbR + shift, cy - orbR * 0.65f)
                    ),
                    radius = orbR,
                    center = Offset(cx, cy)
                )

                // Inner glossy radial highlight for depth matching reference orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(cx + orbR * 0.28f, cy - orbR * 0.30f),
                        radius = orbR * 0.92f
                    ),
                    radius = orbR,
                    center = Offset(cx, cy)
                )
            }

            // Curved percentage labels placed around the orb (percentages ONLY, never amounts)
            val labelRpx = with(density) { labelRadius.toPx() }
            if (breakdowns.isEmpty()) {
                Text(
                    text = "0%",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                segments.forEach { (start, sweep, idx) ->
                    val pct = roundedPercentages.getOrElse(idx) { breakdowns[idx].percentage.roundToInt() }
                    if (pct >= 4 || segments.size <= 3) {
                        val midRad = ((start + sweep / 2f) * PI / 180.0)
                        val offsetX = (cos(midRad) * labelRpx).roundToInt()
                        val offsetY = (sin(midRad) * labelRpx * 0.88).roundToInt()
                        Text(
                            text = "$pct%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = headingColor,
                            modifier = Modifier.offset { IntOffset(offsetX, offsetY) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact icon-based category chip showing category icon + name ONLY (never monetary amounts).
 */
@Composable
fun PrivacyCategoryChip(
    categoryName: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalFinscheDarkTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accentColor.copy(alpha = if (isDark) 0.18f else 0.11f),
        border = BorderStroke(0.6.dp, accentColor.copy(alpha = if (isDark) 0.34f else 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = categoryIconForName(categoryName),
                contentDescription = categoryName,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = categoryName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = FinscheAdaptiveColors.heading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
