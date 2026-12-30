package com.finsche.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.ChartColors
import com.finsche.app.core.theme.DarkChartColors
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheDarkCyan
import com.finsche.app.core.theme.FinscheDarkMint
import com.finsche.app.core.theme.FinscheDarkOrange
import com.finsche.app.core.theme.FinscheDarkPink
import com.finsche.app.core.theme.FinscheDarkPurple
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.core.theme.LocalReducedMotion
import com.finsche.app.core.theme.SpendingChartColors
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.TrendPoint
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ExpenseDonutChart(
    breakdowns: List<CategoryBreakdown>,
    totalExpense: Double,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    var play by remember { mutableStateOf(false) }
    LaunchedEffect(breakdowns) { play = true }
    val reducedMotion = LocalReducedMotion.current
    val sweepFactor by animateFloatAsState(
        targetValue = if (play || reducedMotion) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 750),
        label = "donut_sweep"
    )
    val trackColor = FinscheAdaptiveColors.chartTrack
    val headingColor = FinscheAdaptiveColors.heading
    val mutedColor = FinscheAdaptiveColors.mutedText
    val activePalette = if (LocalFinscheDarkTheme.current) DarkChartColors else ChartColors

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 24.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                if (breakdowns.isEmpty() || totalExpense <= 0.0) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                } else {
                    var start = -90f
                    breakdowns.forEachIndexed { idx, item ->
                        val sweep = (item.percentage / 100f) * 360f * sweepFactor
                        val color = activePalette[idx % activePalette.size]
                        drawArc(
                            color = color,
                            startAngle = start,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = CurrencyFormatter.formatCompact(totalExpense, currencySymbol),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
                Text(
                    text = "Total Spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            breakdowns.take(6).forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activePalette[idx % activePalette.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.categoryName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.percentage.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = headingColor
                    )
                }
            }
        }
    }
}

/**
 * Percentage-only spending breakdown donut chart for the Home fallback layout.
 * Deliberately displays ONLY category names and percentage shares — never monetary amounts.
 */
@Composable
fun PercentageOnlyDonutChart(
    breakdowns: List<CategoryBreakdown>,
    modifier: Modifier = Modifier
) {
    var play by remember { mutableStateOf(false) }
    LaunchedEffect(breakdowns) { play = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (play) 1f else 0f,
        animationSpec = tween(750),
        label = "pct_donut_sweep"
    )
    val trackColor = FinscheAdaptiveColors.chartTrack
    val headingColor = FinscheAdaptiveColors.heading
    val mutedColor = FinscheAdaptiveColors.mutedText
    val activePalette = if (LocalFinscheDarkTheme.current) DarkChartColors else ChartColors

    val displayed = remember(breakdowns) {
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
            breakdowns.mapIndexed { idx, item -> item.categoryName to adjusted[idx] }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 22.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                if (breakdowns.isEmpty()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                } else {
                    var start = -90f
                    breakdowns.forEachIndexed { idx, item ->
                        val sweep = (item.percentage / 100f) * 360f * sweepFactor
                        val color = activePalette[idx % activePalette.size]
                        drawArc(
                            color = color,
                            startAngle = start,
                            sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (breakdowns.isEmpty()) "0%" else "100%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
                Text(
                    text = "${breakdowns.size} ${if (breakdowns.size == 1) "category" else "categories"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displayed.forEachIndexed { idx, (name, pct) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activePalette[idx % activePalette.size])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = headingColor
                    )
                }
            }
        }
    }
}

/**
 * Large, interactive, privacy-first spending donut chart for the Home Screen.
 * Shows ONLY category names and percentage shares — never monetary amounts.
 * Tapping a chart segment or legend row highlights that segment and displays its name + percentage in the center.
 */
@Composable
fun InteractiveSpendingDonutChart(
    breakdowns: List<CategoryBreakdown>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var play by remember { mutableStateOf(false) }
    LaunchedEffect(breakdowns) {
        play = false
        play = true
    }
    val sweepFactor by animateFloatAsState(
        targetValue = if (play) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "interactive_donut_sweep"
    )
    val trackColor = FinscheAdaptiveColors.chartTrack
    val headingColor = FinscheAdaptiveColors.heading
    val mutedColor = FinscheAdaptiveColors.mutedText
    val indigoSoft = FinscheAdaptiveColors.indigoSoft
    val indigoAccent = FinscheAdaptiveColors.indigoAccent
    val activePalette = if (LocalFinscheDarkTheme.current) DarkChartColors else SpendingChartColors

    // Largest-remainder rounding ensures displayed integer percentages always sum to 100%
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

    // Precompute segment start/end angles (0..360 clockwise from 12 o'clock)
    val segmentRanges = remember(breakdowns) {
        val ranges = mutableListOf<Pair<Float, Float>>()
        var cursor = 0f
        breakdowns.forEach { item ->
            val sweep = (item.percentage / 100f) * 360f
            ranges.add(cursor to (cursor + sweep))
            cursor += sweep
        }
        ranges
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(214.dp)
                .pointerInput(segmentRanges, selectedIndex) {
                    if (segmentRanges.isEmpty()) return@pointerInput
                    detectTapGestures { tap ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tap.x - cx
                        val dy = tap.y - cy
                        val dist = hypot(dx, dy)
                        val innerRadius = size.width * 0.24f
                        val outerRadius = size.width * 0.52f
                        if (dist in innerRadius..outerRadius) {
                            var angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                            if (angleDeg < 0f) angleDeg += 360f
                            val hit = segmentRanges.indexOfFirst { (s, e) -> angleDeg >= s && angleDeg < e }
                            if (hit >= 0) {
                                onSelectIndex(if (selectedIndex == hit) null else hit)
                            }
                        } else if (dist < innerRadius && selectedIndex != null) {
                            onSelectIndex(null)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseStroke = 28.dp.toPx()
                val selectedExtra = 8.dp.toPx()
                val maxStroke = baseStroke + selectedExtra
                val baseInset = maxStroke / 2f
                val arcSize = Size(size.width - maxStroke, size.height - maxStroke)

                if (breakdowns.isEmpty()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(baseInset, baseInset),
                        size = arcSize,
                        style = Stroke(width = baseStroke, cap = StrokeCap.Round)
                    )
                } else {
                    var start = -90f
                    val gapDeg = if (breakdowns.size > 1) 2.2f else 0f
                    breakdowns.forEachIndexed { idx, item ->
                        val sweep = (item.percentage / 100f) * 360f * sweepFactor
                        val isSelected = selectedIndex == idx
                        val alpha = when {
                            selectedIndex == null -> 1f
                            isSelected -> 1f
                            else -> 0.32f
                        }
                        val strokeWidth = if (isSelected) baseStroke + selectedExtra else baseStroke
                        val baseColor = activePalette[idx % activePalette.size]
                        drawArc(
                            color = baseColor.copy(alpha = alpha),
                            startAngle = start + gapDeg / 2f,
                            sweepAngle = (sweep - gapDeg).coerceAtLeast(0.6f),
                            useCenter = false,
                            topLeft = Offset(baseInset, baseInset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
            }

            // Center Content: Minimal Wallet Icon by default, or Selected Category + Percentage
            val safeIndex = selectedIndex?.takeIf { it in breakdowns.indices }
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "donut_center_content"
            ) { idx ->
                if (idx == null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(indigoSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "Spending Overview",
                                tint = indigoAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (breakdowns.isEmpty()) "No spend" else "Tap a slice",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor
                        )
                    }
                } else {
                    val color = activePalette[idx % activePalette.size]
                    val name = breakdowns[idx].categoryName
                    val pct = roundedPercentages.getOrElse(idx) { breakdowns[idx].percentage.roundToInt() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$pct%",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = headingColor
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = FinscheAdaptiveColors.subText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (breakdowns.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                breakdowns.take(6).forEachIndexed { idx, item ->
                    val color = activePalette[idx % activePalette.size]
                    val pct = roundedPercentages.getOrElse(idx) { item.percentage.roundToInt() }
                    val isSelected = selectedIndex == idx
                    val rowBg = if (isSelected) color.copy(alpha = 0.12f) else Color.Transparent

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(rowBg)
                            .clickable { onSelectIndex(if (isSelected) null else idx) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) headingColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(10.dp))
                        // Subtle percentage proportion track
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(trackColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((item.percentage / 100f).coerceIn(0.04f, 1f) * sweepFactor)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = headingColor,
                            modifier = Modifier.width(40.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrendLineChart(
    points: List<TrendPoint>,
    valueSelector: (TrendPoint) -> Double,
    lineColor: Color = FinscheIndigo,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val values = points.map { valueSelector(it) }
    val maxVal = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
    val guideColor = FinscheAdaptiveColors.chartTrack
    val mutedColor = FinscheAdaptiveColors.mutedText
    val isDark = LocalFinscheDarkTheme.current
    val resolvedStartColor = if (isDark) FinscheDarkPurple else lineColor
    val resolvedEndColor = if (isDark) FinscheDarkPink else lineColor

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = if (values.size > 1) w / (values.size - 1) else w

            // Horizontal subtle guide lines
            for (g in 0..2) {
                val y = h * (g / 2f)
                drawLine(
                    color = guideColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = values.mapIndexed { i, v ->
                Offset(
                    x = if (values.size > 1) i * stepX else w / 2f,
                    y = h - ((v / maxVal).toFloat() * (h - 10.dp.toPx()))
                )
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(FinscheDarkPurple.copy(alpha = 0.34f), FinscheDarkPink.copy(alpha = 0.14f), Color.Transparent)
                    } else {
                        listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                    }
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(resolvedStartColor, resolvedEndColor)),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            coords.forEach { pt ->
                if (isDark) {
                    drawCircle(color = FinscheDarkPink.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = pt)
                }
                drawCircle(color = if (isDark) Color(0xFFF5F5F7) else Color.White, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = resolvedEndColor, radius = 2.8.dp.toPx(), center = pt)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    fontSize = 10.sp,
                    color = mutedColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseBarChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxVal = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1.0)
    val mutedColor = FinscheAdaptiveColors.mutedText
    val isDark = LocalFinscheDarkTheme.current
    val incBrush = if (isDark) {
        Brush.verticalGradient(listOf(FinscheDarkMint, FinscheDarkCyan))
    } else {
        Brush.verticalGradient(listOf(FinscheTeal, FinscheTeal))
    }
    val expBrush = if (isDark) {
        Brush.verticalGradient(listOf(FinscheDarkPink, FinscheDarkOrange))
    } else {
        Brush.verticalGradient(listOf(FinscheExpense, FinscheExpense))
    }
    val trackColor = FinscheAdaptiveColors.chartTrack

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            LegendDot("Income", if (isDark) FinscheDarkMint else FinscheTeal)
            Spacer(Modifier.width(12.dp))
            LegendDot("Expense", if (isDark) FinscheDarkPink else FinscheExpense)
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 6.dp)
        ) {
            val h = size.height
            val slotW = size.width / points.size
            val barW = (slotW * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
            val trackFill = if (isDark) Color(0xFF252730) else trackColor.copy(alpha = 0.5f)
            // Subtle horizontal guide lines
            for (g in 0..2) {
                val y = h * (g / 2f)
                drawLine(
                    color = trackColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            points.forEachIndexed { idx, pt ->
                val centerX = idx * slotW + slotW / 2f
                val incH = ((pt.income / maxVal).toFloat() * h)
                val expH = ((pt.expense / maxVal).toFloat() * h)
                if (isDark) {
                    drawRoundRect(
                        color = trackFill,
                        topLeft = Offset(centerX - barW - 2.dp.toPx(), 0f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = trackFill,
                        topLeft = Offset(centerX + 2.dp.toPx(), 0f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (pt.income > 0.0) {
                    val drawH = incH.coerceAtLeast(barW * 0.6f)
                    drawRoundRect(
                        brush = incBrush,
                        topLeft = Offset(centerX - barW - 2.dp.toPx(), h - drawH),
                        size = Size(barW, drawH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (pt.expense > 0.0) {
                    val drawH = expH.coerceAtLeast(barW * 0.6f)
                    drawRoundRect(
                        brush = expBrush,
                        topLeft = Offset(centerX + 2.dp.toPx(), h - drawH),
                        size = Size(barW, drawH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(pt.label, fontSize = 10.sp, color = mutedColor, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
    }
}
