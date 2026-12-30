package com.finsche.app.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.R
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheDarkBg
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheNumberStyles
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheRoyalIndigo
import com.finsche.app.core.theme.FinscheViolet
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.LendCreditSummary
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.CategoryIconBadge
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.GradientOrbChart
import com.finsche.app.ui.components.OrbPalette
import com.finsche.app.ui.components.PrivacyCategoryChip
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.GlassEntrance
import com.finsche.app.ui.components.glass.GlassIconButton
import com.finsche.app.ui.components.glass.GlassSectionHeader
import com.finsche.app.ui.components.glass.GlassSurface
import com.finsche.app.ui.components.glass.LiquidGlassLevel
import com.finsche.app.ui.components.glass.liquidGlassSurface
import kotlinx.coroutines.launch

private enum class OverviewTab(val label: String, val icon: ImageVector) {
    SPENDING("Spending", Icons.Rounded.PieChart),
    INCOME("Income", Icons.Rounded.Download),
    SAVINGS("Savings", Icons.Rounded.Savings),
    LEND_CREDIT("Lent/Borrowed/Split", Icons.Rounded.SwapHoriz)
}

@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    bottomPadding: Dp = 96.dp,
    onSeeAllTransactions: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAddTransaction: () -> Unit,
    onOpenLent: () -> Unit = onSeeAllTransactions,
    onOpenBorrowed: () -> Unit = onSeeAllTransactions,
    onOpenSplitPayments: () -> Unit = onOpenInsights
) {
    val state by viewModel.dashboardState.collectAsState()
    val isDark = LocalFinscheDarkTheme.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { OverviewTab.entries.size })
    val scope = rememberCoroutineScope()

    val headingColor = FinscheAdaptiveColors.heading
    val subTextColor = FinscheAdaptiveColors.subText
    val mutedColor = FinscheAdaptiveColors.mutedText
    val purpleAccent = FinscheAdaptiveColors.indigoAccent
    val positiveText = FinscheAdaptiveColors.positiveText
    val expenseText = FinscheAdaptiveColors.expenseText
    val warningText = FinscheAdaptiveColors.warningText

    val bgColor = if (isDark) FinscheDarkBg else FinscheBackground

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPadding + 30.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header: Finsche logo + brand name | Dark/light toggle + profile avatar
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (isDark) R.drawable.finsche_logo_dark
                                else R.drawable.finsche_logo_light
                            ),
                            contentDescription = "Finsche logo",
                            modifier = Modifier.height(40.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    GlassIconButton(
                        icon = if (state.darkThemeEnabled) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (state.darkThemeEnabled) "Switch to Light Mode" else "Switch to Dark Mode",
                        onClick = { viewModel.toggleDarkTheme() },
                        size = 40.dp,
                        tint = if (state.darkThemeEnabled) Color(0xFFFBBF24) else FinscheNavy
                    )

                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(
                                elevation = if (isDark) 0.dp else 6.dp,
                                shape = CircleShape,
                                ambientColor = FinschePurpleVibrant.copy(alpha = 0.30f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheViolet)
                                )
                            )
                            .clickable(onClick = onOpenProfile),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.userName.take(1).uppercase(),
                            color = FinscheWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "${DateUtils.greetingForCurrentHour().trimEnd(',')} 👋",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = headingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Your money at a glance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = subTextColor
                )
            }
        }

        // 2. Interactive Financial Overview Card (4 swipeable tabs + Gradient Orb inside Liquid Glass)
        item {
            GlassEntrance(delayMillis = 40) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = LiquidGlassLevel.Medium,
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    // 4-Segment Overview Tab Bar
                    OverviewSegmentedTabs(
                        selectedIndex = pagerState.currentPage,
                        onSelectTab = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                    )

                    Spacer(Modifier.height(8.dp))

                    // Horizontally swipeable 4-page content
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) { page ->
                        when (OverviewTab.entries[page]) {
                            OverviewTab.SPENDING -> OrbTabPage(
                                breakdowns = state.selectedMonthExpenseBreakdowns,
                                palette = OrbPalette.SPENDING,
                                heading = "Where your money went",
                                emptyLabel = "No expenses recorded this month",
                                onEmptyTap = onOpenAddTransaction
                            )
                            OverviewTab.INCOME -> OrbTabPage(
                                breakdowns = state.selectedMonthIncomeBreakdowns,
                                palette = OrbPalette.INCOME,
                                heading = "Where your money came from",
                                emptyLabel = "No income recorded this month",
                                onEmptyTap = onOpenAddTransaction
                            )
                            OverviewTab.SAVINGS -> OrbTabPage(
                                breakdowns = state.selectedMonthSavingsBreakdowns,
                                palette = OrbPalette.SAVINGS,
                                heading = "Where your savings grow",
                                emptyLabel = "No savings recorded this month",
                                onEmptyTap = onOpenAddTransaction
                            )
                            OverviewTab.LEND_CREDIT -> LendCreditTabPage(
                                summary = state.lendCreditSummary,
                                splitSummary = state.splitInsightsSummary,
                                currencySymbol = state.currencySymbol,
                                onOpenLent = onOpenLent,
                                onOpenBorrowed = onOpenBorrowed,
                                onOpenSplitPayments = onOpenSplitPayments
                            )
                        }
                    }

                    // Animated 4-dot page indicator below orb/pager
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OverviewTab.entries.indices.forEach { idx ->
                            val isSelected = pagerState.currentPage == idx
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 18.dp else 6.dp,
                                animationSpec = tween(220),
                                label = "pager_dot"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) FinschePurpleVibrant
                                        else FinscheAdaptiveColors.chartTrack
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }

        // 3. Four Quick Financial Summary Cards (Equal size on standard screens, scrollable on compact)
        item {
            val budgetTone = when (state.budgetStatusLabel) {
                "Over Budget" -> expenseText
                "Near Limit" -> warningText
                else -> positiveText
            }
            val savingsTone = when (state.savingsStatusLabel) {
                "Growing" -> positiveText
                "Declining" -> expenseText
                else -> purpleAccent
            }
            val cashFlowTone = when (state.cashFlowStatusLabel) {
                "Positive" -> positiveText
                "Negative" -> expenseText
                else -> purpleAccent
            }
            val lendOweTone = if (state.hasActiveLentBorrowedOrSplit) FinschePurpleVibrant else positiveText

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useScrollableRow = maxWidth < 360.dp

                val card1: @Composable (Modifier) -> Unit = { mod ->
                    QuickSummaryCard(
                        title = "Budget",
                        status = state.budgetStatusLabel,
                        statusColor = budgetTone,
                        icon = Icons.Rounded.TrackChanges,
                        iconBg = if (isDark) Color(0x29A855F7) else Color(0xFFECE8FF),
                        iconTint = if (isDark) Color(0xFFC084FC) else FinschePurplePrimary,
                        onClick = onOpenBudgets,
                        modifier = mod
                    ) {
                        DotProgressIndicator(
                            progress = if (state.activeBudgetCount > 0) state.budgetUtilizationFraction.coerceIn(0.12f, 1f) else 0.16f,
                            color = budgetTone
                        )
                    }
                }
                val card2: @Composable (Modifier) -> Unit = { mod ->
                    QuickSummaryCard(
                        title = "Savings",
                        status = state.savingsStatusLabel,
                        statusColor = savingsTone,
                        icon = Icons.Rounded.Savings,
                        iconBg = if (isDark) Color(0x2938D9D6) else Color(0xFFF0E9FF),
                        iconTint = if (isDark) Color(0xFF38D9D6) else FinschePurpleVibrant,
                        onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                        modifier = mod
                    ) {
                        MiniTrendSparkline(
                            color = savingsTone,
                            direction = when (state.savingsStatusLabel) {
                                "Growing" -> 1
                                "Declining" -> -1
                                else -> 0
                            }
                        )
                    }
                }
                val card3: @Composable (Modifier) -> Unit = { mod ->
                    QuickSummaryCard(
                        title = "Cash Flow",
                        status = state.cashFlowStatusLabel,
                        statusColor = cashFlowTone,
                        icon = Icons.Rounded.BarChart,
                        iconBg = if (isDark) Color(0x2462E6B5) else Color(0xFFE4F8F0),
                        iconTint = positiveText,
                        onClick = onOpenInsights,
                        modifier = mod
                    ) {
                        MiniFlowBars(
                            color = cashFlowTone,
                            positive = state.cashFlowStatusLabel != "Negative",
                            hasData = state.hasAnyCashFlowActivity
                        )
                    }
                }
                val card4: @Composable (Modifier) -> Unit = { mod ->
                    val combinedTotal = state.lendCreditSummary.totalLent +
                        state.lendCreditSummary.totalOwe +
                        state.splitInsightsSummary.totalPending
                    val activeBarProgress = if (state.hasActiveLentBorrowedOrSplit && combinedTotal > 0.0) {
                        ((state.lendCreditSummary.totalLent + state.splitInsightsSummary.totalPending) / combinedTotal)
                            .toFloat()
                            .coerceIn(0.25f, 1f)
                    } else {
                        1f
                    }
                    QuickSummaryCard(
                        title = "Lent/Borrowed/Split",
                        status = state.lendOweStatusLabel,
                        statusColor = lendOweTone,
                        icon = Icons.Rounded.SwapHoriz,
                        iconBg = if (isDark) Color(0x26FFAD42) else Color(0xFFEEEAFE),
                        iconTint = if (isDark) Color(0xFFFFAD42) else FinschePurplePrimary,
                        onClick = { scope.launch { pagerState.animateScrollToPage(3) } },
                        modifier = mod
                    ) {
                        MiniSplitProgress(
                            progress = activeBarProgress,
                            color = lendOweTone
                        )
                    }
                }

                if (useScrollableRow) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { card1(Modifier.width(96.dp)) }
                        item { card2(Modifier.width(96.dp)) }
                        item { card3(Modifier.width(96.dp)) }
                        item { card4(Modifier.width(96.dp)) }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        card1(Modifier.weight(1f))
                        card2(Modifier.weight(1f))
                        card3(Modifier.weight(1f))
                        card4(Modifier.weight(1f))
                    }
                }
            }
        }

        // 3b. Dedicated Pending Split Payments Overview Shortcut
        item {
            PendingSplitPaymentsShortcutCard(
                splitSummary = state.splitInsightsSummary,
                currencySymbol = state.currencySymbol,
                onClick = onOpenSplitPayments
            )
        }

        // 4. Recent Spending Card (Expenses ONLY, NO monetary amounts!)
        item {
            GlassEntrance(delayMillis = 120) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = LiquidGlassLevel.Medium,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recent Spending",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = headingColor
                            )
                            Text(
                                text = "Your latest expenses",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTextColor
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSeeAllTransactions)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "View All Transactions",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = purpleAccent
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "View all transactions",
                                tint = purpleAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (state.recentExpenses.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No recent spending recorded",
                                style = MaterialTheme.typography.bodyMedium,
                                color = subTextColor
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Tap + below to log your first expense.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedColor
                            )
                        }
                    } else {
                        state.recentExpenses.forEachIndexed { idx, tx ->
                            RecentSpendingRow(
                                categoryName = tx.categoryName,
                                dateLabel = DateUtils.formatRelative(tx.date),
                                onClick = onSeeAllTransactions
                            )
                            if (idx < state.recentExpenses.lastIndex) {
                                HorizontalDivider(
                                    color = FinscheAdaptiveColors.cardBorder,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewSegmentedTabs(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val containerBg = if (tokens.isDark) Color(0xFF22242A) else Color(0x88E9EEF9)

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        level = LiquidGlassLevel.Subtle,
        tintOverride = containerBg,
        elevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OverviewTab.entries.forEachIndexed { index, tab ->
                val isSelected = selectedIndex == index
                val modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .then(
                        if (isSelected) {
                            Modifier.background(
                                if (tokens.isDark) {
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFA855F7), Color(0xFFEC4899))
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(FinschePurplePrimary, FinschePurpleVibrant, FinscheRoyalIndigo)
                                    )
                                }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelectTab(index) }
                    .padding(vertical = 8.dp, horizontal = 2.dp)

                Column(
                    modifier = modifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (isSelected) FinscheWhite else FinscheAdaptiveColors.subText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontSize = if (tab == OverviewTab.LEND_CREDIT) 8.sp else 9.5.sp,
                        lineHeight = 9.5.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) FinscheWhite else FinscheAdaptiveColors.subText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Subtle vertical divider between adjacent inactive tabs
                if (index < OverviewTab.entries.lastIndex && !isSelected && selectedIndex != index + 1) {
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(26.dp)
                            .background(FinscheAdaptiveColors.cardBorder)
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbTabPage(
    breakdowns: List<CategoryBreakdown>,
    palette: OrbPalette,
    heading: String,
    emptyLabel: String,
    onEmptyTap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GradientOrbChart(
            breakdowns = breakdowns,
            palette = palette
        )

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = FinscheAdaptiveColors.subText
            )
        }

        Spacer(Modifier.height(10.dp))

        if (breakdowns.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FinscheAdaptiveColors.lavenderChip,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onEmptyTap)
            ) {
                Text(
                    text = "$emptyLabel · Tap to add",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                breakdowns.forEachIndexed { idx, item ->
                    val chipColor = palette.arcColors[idx % palette.arcColors.size]
                    PrivacyCategoryChip(
                        categoryName = item.categoryName,
                        accentColor = chipColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingSplitPaymentsShortcutCard(
    splitSummary: SplitInsightsDashboard,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val isDark = LocalFinscheDarkTheme.current
    val accent = if (splitSummary.hasPending) FinschePurpleVibrant else FinscheAdaptiveColors.positiveText
    val iconBg = if (splitSummary.hasPending) {
        if (isDark) Color(0x26A855F7) else Color(0xFFECE8FF)
    } else {
        FinscheAdaptiveColors.positiveSoft
    }

    GlassEntrance(delayMillis = 80) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onClick,
            level = LiquidGlassLevel.Subtle,
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Pending Split Payments",
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pending Split Payments",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            splitSummary.hasPending -> "${splitSummary.pendingPeopleCount} ${if (splitSummary.pendingPeopleCount == 1) "friend" else "friends"} · ${splitSummary.pendingExpensesCount} split${if (splitSummary.pendingExpensesCount == 1) "" else "s"}"
                            splitSummary.hasAnySplits -> "All split expenses settled"
                            else -> "Track unpaid friend shares"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(splitSummary.totalPending, currencySymbol),
                        style = FinscheNumberStyles.rowAmount,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "Split",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinscheAdaptiveColors.mutedText,
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open split payments",
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LendCreditTabPage(
    summary: LendCreditSummary,
    splitSummary: SplitInsightsDashboard,
    currencySymbol: String,
    onOpenLent: () -> Unit,
    onOpenBorrowed: () -> Unit,
    onOpenSplitPayments: () -> Unit
) {
    val isDark = LocalFinscheDarkTheme.current
    val headingColor = FinscheAdaptiveColors.heading
    val subTextColor = FinscheAdaptiveColors.subText
    val positiveText = FinscheAdaptiveColors.positiveText
    val expenseText = FinscheAdaptiveColors.expenseText
    val purpleAccent = FinscheAdaptiveColors.indigoAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Two primary monetary cards: Total Lent vs Total I Owe
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LendMetricTile(
                label = "Total Lent",
                value = CurrencyFormatter.format(summary.totalLent, currencySymbol),
                icon = Icons.Rounded.ArrowUpward,
                accent = positiveText,
                bg = FinscheAdaptiveColors.positiveSoft,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpenLent)
            )
            LendMetricTile(
                label = "Total Borrowed",
                value = CurrencyFormatter.format(summary.totalOwe, currencySymbol),
                icon = Icons.Rounded.ArrowDownward,
                accent = expenseText,
                bg = FinscheAdaptiveColors.expenseSoft,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpenBorrowed)
            )
        }

        // Third prominent metric card: Total Split Amount (friends owe from split expenses)
        val splitAccent = if (splitSummary.hasPending) purpleAccent else positiveText
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenSplitPayments),
            shape = RoundedCornerShape(18.dp),
            level = LiquidGlassLevel.Subtle,
            tintOverride = if (isDark) Color(0xFF22242A) else FinscheAdaptiveColors.indigoSoft,
            borderOverride = BorderStroke(0.9.dp, splitAccent.copy(alpha = if (isDark) 0.32f else 0.22f)),
            elevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(splitAccent.copy(alpha = if (isDark) 0.18f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Total Split Amount",
                        tint = splitAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Split Amount",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = headingColor
                    )
                    Text(
                        text = if (splitSummary.hasPending) {
                            "${splitSummary.pendingPeopleCount} ${if (splitSummary.pendingPeopleCount == 1) "friend" else "friends"} pending"
                        } else {
                            "All split expenses settled"
                        },
                        fontSize = 11.sp,
                        color = subTextColor
                    )
                }
                Text(
                    text = CurrencyFormatter.format(splitSummary.totalPending, currencySymbol),
                    style = FinscheNumberStyles.cardAmount.copy(fontSize = 17.sp),
                    color = splitAccent
                )
            }
        }

        // Visual comparison bar between money lent and money borrowed
        val total = summary.totalLent + summary.totalOwe
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (total > 0) expenseText.copy(alpha = 0.72f) else FinscheAdaptiveColors.chartTrack)
            ) {
                if (total > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(summary.lentRatio)
                            .height(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(positiveText)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Receivable", fontSize = 10.sp, color = positiveText, fontWeight = FontWeight.SemiBold)
                Text("Payable", fontSize = 10.sp, color = expenseText, fontWeight = FontWeight.SemiBold)
            }
        }

        // Total Lent Amount & Total Borrowed Amount summary rows (each navigates to its filtered Lent / Borrowed tab)
        GlassSurface(
            shape = RoundedCornerShape(18.dp),
            level = LiquidGlassLevel.Subtle,
            elevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLent)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FinscheAdaptiveColors.positiveSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = positiveText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Total Lent Amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = headingColor
                        )
                        Text(
                            "Money others owe you",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(summary.totalLent, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = positiveText
                    )
                }

                HorizontalDivider(
                    color = FinscheAdaptiveColors.cardBorder,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBorrowed)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FinscheAdaptiveColors.expenseSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = expenseText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Total Borrowed Amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = headingColor
                        )
                        Text(
                            "Money you owe others",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(summary.totalOwe, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = expenseText
                    )
                }

                HorizontalDivider(
                    color = FinscheAdaptiveColors.cardBorder,
                    modifier = Modifier.padding(horizontal = 14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSplitPayments)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FinscheAdaptiveColors.indigoSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = purpleAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Total Split Amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = headingColor
                        )
                        Text(
                            if (splitSummary.hasPending) {
                                "${splitSummary.pendingPeopleCount} ${if (splitSummary.pendingPeopleCount == 1) "friend owes" else "friends owe"} from splits"
                            } else {
                                "Pending split payments"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(splitSummary.totalPending, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (splitSummary.hasPending) purpleAccent else positiveText
                    )
                }
            }
        }
    }
}

@Composable
private fun LendMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalFinscheDarkTheme.current
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        level = LiquidGlassLevel.Subtle,
        tintOverride = if (isDark) Color(0xFF22242A) else bg,
        borderOverride = BorderStroke(0.9.dp, accent.copy(alpha = if (isDark) 0.32f else 0.22f)),
        elevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDark) 0.18f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = FinscheAdaptiveColors.subText
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = FinscheNumberStyles.cardAmount.copy(fontSize = 17.5.sp),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSummaryCard(
    title: String,
    status: String,
    statusColor: Color,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indicator: @Composable () -> Unit
) {
    GlassCard(
        modifier = modifier.height(126.dp),
        onClick = onClick,
        level = LiquidGlassLevel.Subtle,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = FinscheAdaptiveColors.subText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = status,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                indicator()
            }
        }
    }
}

@Composable
private fun DotProgressIndicator(progress: Float, color: Color) {
    val track = FinscheAdaptiveColors.chartTrack
    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
        val cy = size.height / 2f
        val barH = 4.5.dp.toPx()
        drawRoundRect(
            color = track,
            topLeft = Offset(0f, cy - barH / 2f),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        val fillW = (size.width * progress.coerceIn(0.08f, 1f))
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, cy - barH / 2f),
            size = Size(fillW, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        drawCircle(
            color = color,
            radius = 3.dp.toPx(),
            center = Offset(size.width - 3.dp.toPx(), cy)
        )
    }
}

@Composable
private fun MiniSplitProgress(progress: Float, color: Color) {
    val track = FinscheAdaptiveColors.chartTrack
    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
        val cy = size.height / 2f
        val barH = 5.dp.toPx()
        drawRoundRect(
            color = track,
            topLeft = Offset(0f, cy - barH / 2f),
            size = Size(size.width, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, cy - barH / 2f),
            size = Size(size.width * progress.coerceIn(0.15f, 1f), barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
    }
}

@Composable
private fun MiniTrendSparkline(color: Color, direction: Int) {
    Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            when {
                direction > 0 -> {
                    moveTo(0f, h * 0.85f)
                    cubicTo(w * 0.30f, h * 0.72f, w * 0.50f, h * 0.45f, w * 0.75f, h * 0.38f)
                    lineTo(w, h * 0.14f)
                }
                direction < 0 -> {
                    moveTo(0f, h * 0.18f)
                    cubicTo(w * 0.35f, h * 0.35f, w * 0.60f, h * 0.62f, w, h * 0.82f)
                }
                else -> {
                    moveTo(0f, h * 0.55f)
                    lineTo(w, h * 0.55f)
                }
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val endY = when {
            direction > 0 -> h * 0.14f
            direction < 0 -> h * 0.82f
            else -> h * 0.55f
        }
        drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(w - 2.dp.toPx(), endY))
    }
}

@Composable
private fun MiniFlowBars(color: Color, positive: Boolean, hasData: Boolean) {
    val track = FinscheAdaptiveColors.chartTrack
    Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
        val heights = when {
            !hasData -> listOf(0.32f, 0.32f, 0.32f, 0.32f)
            positive -> listOf(0.36f, 0.52f, 0.72f, 0.96f)
            else -> listOf(0.90f, 0.66f, 0.48f, 0.32f)
        }
        val gap = 3.5.dp.toPx()
        val barW = (size.width - gap * 3) / 4f
        heights.forEachIndexed { i, frac ->
            val bh = size.height * frac
            drawRoundRect(
                color = if (hasData) color.copy(alpha = 0.42f + i * 0.19f) else track,
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun RecentSpendingRow(
    categoryName: String,
    dateLabel: String,
    onClick: () -> Unit
) {
    val isDark = LocalFinscheDarkTheme.current
    val badgeBg = if (isDark) Color(0x26EC4899) else Color(0xFFF0ECFF)
    val badgeText = if (isDark) Color(0xFFF9A8D4) else FinschePurplePrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(
            categoryName = categoryName,
            color = categoryColorForName(categoryName),
            sizeDp = 40
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = categoryName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = FinscheAdaptiveColors.heading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = FinscheAdaptiveColors.mutedText,
                maxLines = 1
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = badgeBg
        ) {
            Text(
                text = "Spent",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badgeText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: FinscheTransaction,
    currencySymbol: String,
    onClick: () -> Unit = {}
) {
    val isPositive = tx.type == TransactionType.INCOME || tx.type == TransactionType.TRANSFER_IN || tx.type == TransactionType.SETTLEMENT_IN
    val amountColor = when (tx.type) {
        TransactionType.INCOME, TransactionType.SETTLEMENT_IN -> FinscheAdaptiveColors.tealText
        TransactionType.SAVING -> FinscheBlue
        TransactionType.TRANSFER_IN, TransactionType.TRANSFER_OUT -> FinscheAdaptiveColors.subText
        else -> FinscheAdaptiveColors.expenseText
    }
    val prefix = if (isPositive) "+" else "-"

    FinscheCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                categoryName = tx.categoryName,
                color = categoryColorForName(tx.categoryName)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = FinscheAdaptiveColors.heading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatRelative(tx.date)} · ${tx.bankAccountName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefix${CurrencyFormatter.format(tx.amount, currencySymbol)}",
                    style = FinscheNumberStyles.rowAmount,
                    color = amountColor
                )
                Text(
                    text = tx.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = FinscheAdaptiveColors.mutedText,
                    fontSize = 10.sp
                )
            }
        }
    }
}
