package com.finsche.app.ui.screens.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.PersonSplitPendingSummary
import com.finsche.app.domain.model.SplitExpenseShareItem
import com.finsche.app.domain.model.SplitInsightsDashboard
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.ui.components.CategoryIconBadge
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.EnhancedPaymentRecordDialog
import com.finsche.app.ui.components.ExpenseDonutChart
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.TrendLineChart
import com.finsche.app.ui.components.glass.GlassProgressIndicator
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.LocalDate
import kotlin.math.abs

@Composable
internal fun ExpenseInsightsView(
    state: ComprehensiveInsightsState,
    currencySymbol: String,
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    val deltaPct = if (state.prevExpenses > 0) {
        (((state.totalExpenses - state.prevExpenses) / state.prevExpenses) * 100.0).toInt()
    } else null

    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = "Expense Insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Total Expenses", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        Text(CurrencyFormatter.format(state.totalExpenses, currencySymbol), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheExpense)
                        if (deltaPct != null) {
                            Text(
                                text = if (deltaPct >= 0) "Up $deltaPct% vs previous period" else "Down ${abs(deltaPct)}% vs previous period",
                                color = if (deltaPct <= 0) FinscheTealDark else FinscheExpense,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Avg Daily", CurrencyFormatter.format(state.dailyAvgExpense, currencySymbol))
                            SmallStatCol("Est. Weekly", CurrencyFormatter.format(state.weeklyExpenseEstimate, currencySymbol))
                            SmallStatCol("Top Category", state.highestExpenseCategory ?: "—")
                        }
                    }
                }
            }

            item {
                FinscheCard {
                    Column {
                        Text("Where Your Money Went", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Spacer(Modifier.height(12.dp))
                        ExpenseDonutChart(
                            breakdowns = state.expenseBreakdowns,
                            totalExpense = state.totalExpenses,
                            currencySymbol = currencySymbol
                        )
                    }
                }
            }

            item {
                Text("Categories (Tap for transactions)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            if (state.expenseBreakdowns.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.ArrowDownward, title = "No expenses in this period", subtitle = "Try another date filter.") }
            } else {
                items(state.expenseBreakdowns, key = { it.categoryName }) { item ->
                    ClickableBreakdownRow(item = item, currencySymbol = currencySymbol, onClick = { onSelectCategory(item.categoryName) })
                }
            }
        }
    }
}

@Composable
internal fun IncomeInsightsView(
    state: ComprehensiveInsightsState,
    currencySymbol: String,
    onBack: () -> Unit,
    onSelectSource: (String) -> Unit
) {
    val deltaPct = if (state.prevIncome > 0) (((state.totalIncome - state.prevIncome) / state.prevIncome) * 100.0).toInt() else null

    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = "Income Insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Total Income", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        Text(CurrencyFormatter.format(state.totalIncome, currencySymbol), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheTealDark)
                        if (deltaPct != null) {
                            Text(
                                text = if (deltaPct >= 0) "Up $deltaPct% vs previous period" else "Down ${abs(deltaPct)}% vs previous period",
                                color = if (deltaPct >= 0) FinscheTealDark else FinscheExpense,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        SmallStatCol("Primary Income Source", state.primaryIncomeSource ?: "—")
                    }
                }
            }

            item {
                FinscheCard {
                    Column {
                        Text("Monthly Income Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Spacer(Modifier.height(8.dp))
                        TrendLineChart(points = state.trendPoints, valueSelector = { it.income }, lineColor = FinscheTeal)
                    }
                }
            }

            item {
                Text("Where Your Money Came From", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            if (state.incomeBreakdowns.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.ArrowUpward, title = "No income in this period", subtitle = "Try another date filter.") }
            } else {
                items(state.incomeBreakdowns, key = { it.categoryName }) { item ->
                    ClickableBreakdownRow(item = item, currencySymbol = currencySymbol, onClick = { onSelectSource(item.categoryName) })
                }
            }
        }
    }
}

@Composable
internal fun SavingsInsightsView(
    state: ComprehensiveInsightsState,
    currencySymbol: String,
    onBack: () -> Unit,
    onSelectDestination: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = "Savings Insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Total Savings (All Time)", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        Text(CurrencyFormatter.format(state.totalSavingsAllTime, currencySymbol), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheBlue)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Added in Period", CurrencyFormatter.format(state.totalSavingsPeriod, currencySymbol))
                            SmallStatCol("Savings Rate", "${state.savingsRatePercent}% of income")
                        }
                    }
                }
            }

            item {
                FinscheCard {
                    Column {
                        Text("Savings Growth Over Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Spacer(Modifier.height(8.dp))
                        TrendLineChart(points = state.trendPoints, valueSelector = { it.saving }, lineColor = FinscheBlue)
                    }
                }
            }

            item {
                Text("Savings Destinations (Tap for history)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            if (state.savingsBreakdowns.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.Savings, title = "No savings recorded in this period", subtitle = "Savings allocations are tracked separately from ordinary expenses.") }
            } else {
                items(state.savingsBreakdowns, key = { it.categoryName }) { item ->
                    ClickableBreakdownRow(item = item, currencySymbol = currencySymbol, onClick = { onSelectDestination(item.categoryName) })
                }
            }
        }
    }
}

@Composable
internal fun LendOweInsightsView(
    state: ComprehensiveInsightsState,
    currencySymbol: String,
    viewModel: InsightsViewModel,
    onBack: () -> Unit,
    onSelectPerson: (PersonLedgerAggregate) -> Unit
) {
    // 0 = Lent (Money I Lent), 1 = Borrowed (Money I Borrowed)
    var selectedTab by remember { mutableIntStateOf(0) }
    var recordTarget by remember { mutableStateOf<LendOweItem?>(null) }

    val isLentTab = selectedTab == 0
    val filteredItems = remember(state.lendOweDashboard.items, selectedTab) {
        state.lendOweDashboard.items.filter { item ->
            if (isLentTab) item.kind == LendOweKind.DIRECT_LENT else item.kind == LendOweKind.DIRECT_OWE
        }.sortedWith(compareByDescending<LendOweItem> { it.outstandingAmount >= 0.01 }.thenByDescending { it.date })
    }

    val totalAmount = if (isLentTab) state.totalOriginalLent else state.totalOriginalBorrowed
    val repaidAmount = if (isLentTab) state.totalRepaidToMe else state.totalRepaidByMe
    val pendingAmount = if (isLentTab) state.lendOweDashboard.willReceiveTotal else state.lendOweDashboard.needToPayTotal
    val peopleCount = if (isLentTab) state.lendOweDashboard.willReceivePeopleCount else state.lendOweDashboard.needToPayPeopleCount
    val accent = if (isLentTab) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.orangeText
    val progress = if (totalAmount > 0.004) (repaidAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f

    Column(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
        FinscheSubTopBar(title = "Lent / Borrowed", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // A. Two-option toggle: Lent | Borrowed
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FinscheAdaptiveColors.lavenderChip,
                    border = BorderStroke(0.7.dp, FinscheAdaptiveColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("Lent", "Borrowed").forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            val tabBrush = if (idx == 0) {
                                Brush.horizontalGradient(listOf(FinscheTeal, FinscheTealDark))
                            } else {
                                Brush.horizontalGradient(listOf(FinscheExpense, Color(0xFFE11D48)))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .then(if (selected) Modifier.background(tabBrush) else Modifier)
                                    .clickable { selectedTab = idx }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) FinscheWhite else FinscheAdaptiveColors.subText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // B. Cumulative Summary Card for the selected tab
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isLentTab) "Pending to Receive" else "Pending to Repay",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FinscheAdaptiveColors.subText
                                )
                                Text(
                                    text = CurrencyFormatter.format(pendingAmount, currencySymbol),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (peopleCount == 0) "All settled"
                                    else if (isLentTab) "$peopleCount ${if (peopleCount == 1) "person owes" else "people owe"} you"
                                    else "$peopleCount ${if (peopleCount == 1) "person" else "people"} you owe",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        GlassProgressIndicator(
                            progress = progress,
                            height = 7.dp,
                            startColor = accent.copy(alpha = 0.72f),
                            endColor = accent
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol(
                                if (isLentTab) "Total Lent" else "Total Borrowed",
                                CurrencyFormatter.format(totalAmount, currencySymbol)
                            )
                            SmallStatCol(
                                if (isLentTab) "Already Received" else "Already Repaid",
                                CurrencyFormatter.format(repaidAmount, currencySymbol),
                                FinscheAdaptiveColors.tealText
                            )
                            SmallStatCol(
                                if (isLentTab) "Still Pending" else "Pending to Repay",
                                CurrencyFormatter.format(pendingAmount, currencySymbol),
                                accent
                            )
                        }
                    }
                }
            }

            // C. People & Transaction Details
            item {
                Text(
                    text = if (isLentTab) "People & Lent Transactions" else "People & Borrowed Transactions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
            }

            if (filteredItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = if (isLentTab) "No lent transactions" else "No borrowed transactions",
                        subtitle = if (isLentTab) "Use Add Transaction → Lent / Borrowed → I Lent Money to track personal lending."
                        else "Use Add Transaction → Lent / Borrowed → I Borrowed Money to track personal borrowing."
                    )
                }
            } else {
                items(filteredItems, key = { it.groupExpenseId }) { item ->
                    val statusColor = when (item.status) {
                        LendOweStatus.SETTLED -> FinscheAdaptiveColors.tealText
                        LendOweStatus.PARTIALLY_PAID -> FinscheAdaptiveColors.warningText
                        LendOweStatus.PENDING -> accent
                    }
                    val matchingAgg = state.personAggregates.firstOrNull {
                        it.personName.equals(item.primaryPersonName, ignoreCase = true)
                    }
                    FinscheCard(
                        onClick = { matchingAgg?.let(onSelectPerson) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item.primaryPersonName.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.primaryPersonName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FinscheAdaptiveColors.heading
                                    )
                                    Text(
                                        text = "${item.title} · ${DateUtils.formatDisplay(item.date)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FinscheAdaptiveColors.subText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    item.dueDate?.let { due ->
                                        Text(
                                            text = "Due ${DateUtils.formatDisplay(due)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FinscheAdaptiveColors.mutedText
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = CurrencyFormatter.format(item.outstandingAmount, currencySymbol),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                    LendStatusBadge(item.status.label, statusColor)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Original: ${CurrencyFormatter.format(item.totalAmount, currencySymbol)} · Paid: ${CurrencyFormatter.format(item.totalRepaid, currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FinscheAdaptiveColors.mutedText
                                )
                                if (item.outstandingAmount >= 0.01) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { recordTarget = item }
                                    ) {
                                        Text(
                                            text = "Record Payment",
                                            color = accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

    recordTarget?.let { item ->
        val pMember = if (item.kind == LendOweKind.DIRECT_OWE) item.counterpartyMember
        else item.participants.firstOrNull { !it.isCurrentUser }?.member ?: item.counterpartyMember
        if (pMember != null) {
            EnhancedPaymentRecordDialog(
                title = if (item.kind == LendOweKind.DIRECT_OWE) "Record Repayment" else "Record Payment Received",
                personName = item.primaryPersonName,
                subtitle = item.title,
                originalAmount = item.totalAmount,
                alreadyPaidAmount = item.totalRepaid,
                remainingAmount = item.outstandingAmount,
                currencySymbol = currencySymbol,
                isReceiving = item.kind != LendOweKind.DIRECT_OWE,
                onDismiss = { recordTarget = null },
                onConfirm = { amount, paymentDate, note, onError ->
                    viewModel.recordRepaymentOrSettle(
                        item = item,
                        participant = pMember,
                        amount = amount,
                        maxAllowed = item.outstandingAmount,
                        notes = note,
                        paymentDate = paymentDate,
                        onDone = { recordTarget = null },
                        onFailure = onError
                    )
                }
            )
        }
    }
}

@Composable
private fun LendStatusBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
internal fun PersonSettlementDetailView(
    person: PersonLedgerAggregate,
    currencySymbol: String,
    viewModel: InsightsViewModel,
    onBack: () -> Unit
) {
    var settleTarget by remember { mutableStateOf<LendOweItem?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = person.personName, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(person.status.label, color = if (person.status == LendOweStatus.SETTLED) FinscheTealDark else FinschePurplePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(CurrencyFormatter.format(person.outstandingAmount, currencySymbol), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Original", CurrencyFormatter.format(person.originalAmount, currencySymbol))
                            SmallStatCol("Repaid", CurrencyFormatter.format(person.repaidAmount, currencySymbol))
                            SmallStatCol("Remaining", CurrencyFormatter.format(person.outstandingAmount, currencySymbol))
                        }
                    }
                }
            }

            item {
                Text("Transaction & Settlement History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            items(person.items, key = { it.groupExpenseId }) { item ->
                val pRow = item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }
                val due = pRow?.outstanding ?: item.outstandingAmount
                FinscheCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                Text("${DateUtils.formatDisplay(item.date)} · ${item.status.label}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                            }
                            Text(CurrencyFormatter.format(due, currencySymbol), fontWeight = FontWeight.Bold, color = if (due < 0.01) FinscheTealDark else FinscheExpense)
                        }
                        if (due >= 0.01) {
                            TextButton(onClick = { settleTarget = item }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = FinscheTealDark)
                                Spacer(Modifier.width(6.dp))
                                Text("Mark as Settled / Record Repayment", color = FinscheAdaptiveColors.tealText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    settleTarget?.let { item ->
        val pMember = if (item.kind == LendOweKind.DIRECT_OWE) item.counterpartyMember
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.member ?: item.counterpartyMember
        val maxDue = if (item.kind == LendOweKind.DIRECT_OWE) item.outstandingAmount
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.outstanding ?: item.outstandingAmount
        val paidAlready = if (item.kind == LendOweKind.DIRECT_OWE) item.totalRepaid
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.repaid ?: item.totalRepaid
        val origAmt = if (item.kind == LendOweKind.DIRECT_OWE) item.totalAmount
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.share ?: item.totalAmount

        if (pMember != null) {
            EnhancedPaymentRecordDialog(
                title = if (item.kind == LendOweKind.DIRECT_OWE) "Record Repayment" else "Record Payment Received",
                personName = person.personName,
                subtitle = item.title,
                originalAmount = origAmt,
                alreadyPaidAmount = paidAlready,
                remainingAmount = maxDue,
                currencySymbol = currencySymbol,
                isReceiving = item.kind != LendOweKind.DIRECT_OWE,
                onDismiss = { settleTarget = null },
                onConfirm = { amt, paymentDate, note, onError ->
                    viewModel.recordRepaymentOrSettle(
                        item = item,
                        participant = pMember,
                        amount = amt,
                        maxAllowed = maxDue,
                        notes = note,
                        paymentDate = paymentDate,
                        onDone = { settleTarget = null },
                        onFailure = onError
                    )
                }
            )
        }
    }
}

/**
 * Standalone entry screen when opening Split Payments directly from the Home screen shortcut.
 */
@Composable
fun SplitPaymentsStandaloneScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val splitDashboard by viewModel.splitInsights.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        SplitPaymentsInsightsView(
            splitDashboard = splitDashboard,
            currencySymbol = prefs.currencySymbol,
            onBack = onBack,
            onRecordExpensePayment = { item, amount, date, note, onDone, onError ->
                viewModel.recordSplitExpensePayment(
                    item = item,
                    amount = amount,
                    notes = note,
                    paymentDate = date,
                    onSuccess = onDone,
                    onFailure = onError
                )
            },
            onRecordPersonPayment = { person, amount, date, note, onDone, onError ->
                viewModel.recordPersonSplitPayment(
                    person = person,
                    amount = amount,
                    notes = note,
                    paymentDate = date,
                    onSuccess = onDone,
                    onFailure = onError
                )
            }
        )
    }
}

/**
 * Dedicated Split Payments & Person-wise Pending Breakdown view.
 * Shared between Insights -> Split Amounts and Home -> Pending Split Payments shortcut.
 */
@Composable
fun SplitPaymentsInsightsView(
    splitDashboard: SplitInsightsDashboard,
    currencySymbol: String,
    onBack: () -> Unit,
    onRecordExpensePayment: (
        item: SplitExpenseShareItem,
        amount: Double,
        date: LocalDate,
        note: String,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onRecordPersonPayment: (
        person: PersonSplitPendingSummary,
        amount: Double,
        date: LocalDate,
        note: String,
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    var expandedPeople by remember { mutableStateOf(setOf<String>()) }
    var selectedExpensePayment by remember { mutableStateOf<SplitExpenseShareItem?>(null) }
    var selectedPersonPayment by remember { mutableStateOf<PersonSplitPendingSummary?>(null) }

    // Default-expand first person with pending amount for instant clarity
    val defaultExpanded = remember(splitDashboard.people) {
        splitDashboard.people.firstOrNull { it.totalPending >= 0.01 }?.personName
    }
    var initializedExpand by remember { mutableStateOf(false) }
    if (!initializedExpand && defaultExpanded != null) {
        expandedPeople = setOf(defaultExpanded)
        initializedExpand = true
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
        FinscheSubTopBar(title = "Split Payments", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // A. Pending Split Summary Card
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Pending Split Amount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FinscheAdaptiveColors.subText
                                )
                                Text(
                                    text = CurrencyFormatter.format(splitDashboard.totalPending, currencySymbol),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (splitDashboard.hasPending) FinscheAdaptiveColors.violetAccent else FinscheAdaptiveColors.tealText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = (if (splitDashboard.hasPending) FinschePurplePrimary else FinscheTealDark).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (splitDashboard.hasPending) {
                                        "${splitDashboard.pendingPeopleCount} ${if (splitDashboard.pendingPeopleCount == 1) "person" else "people"} · ${splitDashboard.pendingExpensesCount} split${if (splitDashboard.pendingExpensesCount == 1) "" else "s"}"
                                    } else {
                                        "All settled"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (splitDashboard.hasPending) FinscheAdaptiveColors.violetAccent else FinscheAdaptiveColors.tealText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        GlassProgressIndicator(
                            progress = splitDashboard.collectionProgress,
                            height = 7.dp,
                            startColor = FinscheTeal.copy(alpha = 0.8f),
                            endColor = FinscheTealDark
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Total Split", CurrencyFormatter.format(splitDashboard.totalFriendsShare, currencySymbol))
                            SmallStatCol("Received", CurrencyFormatter.format(splitDashboard.totalReceived, currencySymbol), FinscheTealDark)
                            SmallStatCol(
                                "Pending",
                                CurrencyFormatter.format(splitDashboard.totalPending, currencySymbol),
                                if (splitDashboard.hasPending) FinscheAdaptiveColors.violetAccent else FinscheAdaptiveColors.tealText
                            )
                        }

                        if (splitDashboard.totalUserShare >= 0.01) {
                            Text(
                                text = "Your own share (${CurrencyFormatter.format(splitDashboard.totalUserShare, currencySymbol)} of ${CurrencyFormatter.format(splitDashboard.totalGrossExpense, currencySymbol)} total) is excluded from pending totals.",
                                style = MaterialTheme.typography.labelSmall,
                                color = FinscheAdaptiveColors.mutedText
                            )
                        }
                    }
                }
            }

            // B. Person-wise Pending Payments (expandable)
            item {
                Text(
                    text = "Person-Wise Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
            }

            if (splitDashboard.people.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = "No split expenses yet",
                        subtitle = "Split an expense through Add Transaction or a group budget and friends' unpaid shares will appear here automatically."
                    )
                }
            } else {
                items(splitDashboard.people, key = { it.personName.lowercase() }) { person ->
                    val isExpanded = person.personName in expandedPeople
                    val accent = when (person.status) {
                        LendOweStatus.SETTLED -> FinscheAdaptiveColors.tealText
                        LendOweStatus.PARTIALLY_PAID -> FinscheAdaptiveColors.warningText
                        LendOweStatus.PENDING -> FinscheAdaptiveColors.violetAccent
                    }
                    val chevronRot by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = tween(220),
                        label = "split_chevron"
                    )

                    FinscheCard(contentPadding = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedPeople = if (isExpanded) expandedPeople - person.personName
                                        else expandedPeople + person.personName
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = person.personName.take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.personName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FinscheAdaptiveColors.heading
                                    )
                                    Text(
                                        text = if (person.pendingExpenseCount > 0) {
                                            "${person.pendingExpenseCount} pending split ${if (person.pendingExpenseCount == 1) "expense" else "expenses"}"
                                        } else {
                                            "All ${person.expenses.size} settled"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FinscheAdaptiveColors.subText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = CurrencyFormatter.format(person.totalPending, currencySymbol),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    LendStatusBadge(person.status.label, accent)
                                }
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = FinscheAdaptiveColors.subText,
                                    modifier = Modifier.size(20.dp).rotate(chevronRot)
                                )
                            }

                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = FinscheAdaptiveColors.cardBorder)

                                    person.expenses.forEach { exp ->
                                        val expAccent = when (exp.status) {
                                            LendOweStatus.SETTLED -> FinscheAdaptiveColors.tealText
                                            LendOweStatus.PARTIALLY_PAID -> FinscheAdaptiveColors.warningText
                                            LendOweStatus.PENDING -> FinscheAdaptiveColors.violetAccent
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = FinscheAdaptiveColors.lavenderChip.copy(alpha = 0.55f),
                                            border = BorderStroke(0.6.dp, FinscheAdaptiveColors.cardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 11.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = exp.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = FinscheAdaptiveColors.heading,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${DateUtils.formatDisplay(exp.date)} · ${exp.budgetName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = FinscheAdaptiveColors.mutedText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Share: ${CurrencyFormatter.format(exp.personShare, currencySymbol)} · Paid: ${CurrencyFormatter.format(exp.amountReceived, currencySymbol)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = FinscheAdaptiveColors.subText
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        text = if (exp.remainingAmount >= 0.01) CurrencyFormatter.format(exp.remainingAmount, currencySymbol) else "Settled",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = expAccent
                                                    )
                                                    if (exp.remainingAmount >= 0.01) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = FinscheTeal.copy(alpha = 0.16f),
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable { selectedExpensePayment = exp }
                                                        ) {
                                                            Text(
                                                                text = "Record",
                                                                color = FinscheAdaptiveColors.tealText,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    } else {
                                                        LendStatusBadge("Settled", FinscheTealDark)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Person-level Record Payment button when they owe money
                                    if (person.totalPending >= 0.01) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = FinscheTeal.copy(alpha = 0.16f),
                                            border = BorderStroke(0.8.dp, FinscheTeal.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedPersonPayment = person }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = FinscheAdaptiveColors.tealText, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "Record Payment from ${person.personName}",
                                                    color = FinscheAdaptiveColors.tealText,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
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
        }
    }

    selectedExpensePayment?.let { exp ->
        EnhancedPaymentRecordDialog(
            title = "Record Split Payment",
            personName = exp.friendMember.displayName,
            subtitle = exp.title,
            originalAmount = exp.personShare,
            alreadyPaidAmount = exp.amountReceived,
            remainingAmount = exp.remainingAmount,
            currencySymbol = currencySymbol,
            isReceiving = true,
            helperNote = "Reduces this friend's pending split balance without counting as personal income or lending.",
            onDismiss = { selectedExpensePayment = null },
            onConfirm = { amt, date, note, onError ->
                onRecordExpensePayment(exp, amt, date, note, { selectedExpensePayment = null }, onError)
            }
        )
    }

    selectedPersonPayment?.let { person ->
        EnhancedPaymentRecordDialog(
            title = "Record Split Payment",
            personName = person.personName,
            subtitle = "${person.pendingExpenseCount} pending split ${if (person.pendingExpenseCount == 1) "expense" else "expenses"}",
            originalAmount = person.totalShare,
            alreadyPaidAmount = person.totalReceived,
            remainingAmount = person.totalPending,
            currencySymbol = currencySymbol,
            isReceiving = true,
            helperNote = "Applied oldest-first across pending split expenses without affecting Lent / Borrowed.",
            onDismiss = { selectedPersonPayment = null },
            onConfirm = { amt, date, note, onError ->
                onRecordPersonPayment(person, amt, date, note, { selectedPersonPayment = null }, onError)
            }
        )
    }
}

@Composable
internal fun PersonalBudgetInsightsView(
    state: ComprehensiveInsightsState,
    currencySymbol: String,
    onBack: () -> Unit,
    onOpenBudget: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = "Personal Budget Insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Allocated vs Actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Allocated", CurrencyFormatter.format(state.personalBudgetAllocated, currencySymbol))
                            SmallStatCol("Actual", CurrencyFormatter.format(state.personalBudgetActual, currencySymbol))
                            SmallStatCol("Overspent", CurrencyFormatter.format(state.personalBudgetOverspent, currencySymbol), FinscheExpense)
                            SmallStatCol("Budget Saved", CurrencyFormatter.format(state.personalBudgetSaved, currencySymbol), FinscheTealDark)
                        }
                        Text(
                            "\"Budget saved\" is unspent allocation, not money transferred into savings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinscheAdaptiveColors.mutedText
                        )
                    }
                }
            }

            if (state.personalBudgetRows.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.Savings, title = "No personal budgets yet", subtitle = "Create monthly category budgets in the Budget tab to compare allocated vs actual spend.") }
            } else {
                items(state.personalBudgetRows, key = { it.budget.id }) { row ->
                    val statusColor = when {
                        row.difference > 0.01 -> FinscheExpense
                        row.statusLabel == "Approaching limit" -> Color(0xFFF59E0B)
                        else -> FinscheTealDark
                    }
                    FinscheCard(onClick = { onOpenBudget(row.budget.id) }, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.budget.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                Text(row.statusLabel, color = statusColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Budget: ${CurrencyFormatter.format(row.allocated, currencySymbol)}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                                Text("Actual: ${CurrencyFormatter.format(row.actual, currencySymbol)}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (row.difference > 0.01) "+${CurrencyFormatter.format(row.difference, currencySymbol)}"
                                    else "-${CurrencyFormatter.format(-row.difference, currencySymbol)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                            GlassProgressIndicator(
                                progress = row.budget.utilizationFraction.coerceIn(0f, 1f),
                                height = 6.dp,
                                startColor = statusColor.copy(alpha = 0.85f),
                                endColor = statusColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventFinancialReportView(
    budgetId: String,
    viewModel: InsightsViewModel,
    currencySymbol: String,
    onBack: () -> Unit,
    onSelectEventCategory: (String, List<GroupExpense>) -> Unit
) {
    val budget by remember(budgetId) { viewModel.observeEventBudget(budgetId) }.collectAsState(initial = null)
    val expenses by remember(budgetId) { viewModel.observeEventExpenses(budgetId) }.collectAsState(initial = emptyList())
    val breakdowns = remember(expenses) { BudgetCalculator.calculateEventCategoryBreakdown(expenses) }

    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = budget?.name ?: "Event Report", onBack = onBack)
        val b = budget
        if (b == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading report...", color = FinscheAdaptiveColors.subText)
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Group vs Personal Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("Planned Group", CurrencyFormatter.format(b.totalAllocated, currencySymbol))
                            SmallStatCol("Actual Group", CurrencyFormatter.format(b.totalSpent, currencySymbol), FinschePurplePrimary)
                            SmallStatCol(
                                if (b.remaining >= 0) "Remaining" else "Overspent",
                                CurrencyFormatter.format(abs(b.remaining), currencySymbol),
                                if (b.remaining >= 0) FinscheTealDark else FinscheExpense
                            )
                        }
                        HorizontalDivider(color = FinscheAdaptiveColors.cardBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SmallStatCol("My Allocation", CurrencyFormatter.format(b.personalAllocated, currencySymbol))
                            SmallStatCol("My Actual", CurrencyFormatter.format(b.myPersonalSpent, currencySymbol), FinscheTealDark)
                            SmallStatCol("Shared Total", CurrencyFormatter.format(b.sharedGroupSpent, currencySymbol))
                            SmallStatCol("Members", "${b.memberCount}")
                        }
                    }
                }
            }

            item {
                Text("Category Spending (Tap to inspect)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            if (breakdowns.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.Groups, title = "No event expenses recorded yet", subtitle = "Add personal or shared expenses inside this event.") }
            } else {
                items(breakdowns, key = { it.categoryName }) { item ->
                    val matching = expenses.filter { it.categoryName.equals(item.categoryName, true) }
                    ClickableBreakdownRow(item = item, currencySymbol = currencySymbol, onClick = { onSelectEventCategory(item.categoryName, matching) })
                }
            }
        }
    }
}

@Composable
internal fun TransactionListDrillDownView(
    title: String,
    transactions: List<FinscheTransaction>,
    currencySymbol: String,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = title, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (transactions.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.ArrowDownward, title = "No transactions found", subtitle = "Nothing recorded under $title for this period.") }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    FinscheCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIconBadge(tx.categoryName, categoryColorForName(tx.categoryName))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${DateUtils.formatDisplay(tx.date)}${if (tx.notes.isNotBlank()) " · ${tx.notes}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FinscheAdaptiveColors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                CurrencyFormatter.format(tx.amount, currencySymbol),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = FinscheAdaptiveColors.heading
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventCategoryDrillDownView(
    title: String,
    expenses: List<GroupExpense>,
    currencySymbol: String,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Transparent)) {
        FinscheSubTopBar(title = title, onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(expenses, key = { it.id }) { exp ->
                FinscheCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(exp.categoryName, categoryColorForName(exp.categoryName))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                            Text(
                                "${if (exp.scope == ExpenseScope.PERSONAL) "Personal" else "Shared (${exp.splits.size})"} · Paid by ${exp.paidByName} · ${DateUtils.formatDisplay(exp.date)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FinscheAdaptiveColors.subText
                            )
                        }
                        Text(CurrencyFormatter.format(exp.amount, currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClickableBreakdownRow(
    item: CategoryBreakdown,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val c = categoryColorForName(item.categoryName)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, FinscheAdaptiveColors.cardBorder),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryIconBadge(item.categoryName, c)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.categoryName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                Spacer(Modifier.height(4.dp))
                GlassProgressIndicator(
                    progress = (item.percentage / 100f).coerceIn(0f, 1f),
                    height = 5.dp,
                    startColor = c.copy(alpha = 0.82f),
                    endColor = c
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(CurrencyFormatter.format(item.amount, currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                Text("${item.percentage.toInt()}%", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
        }
    }
}

@Composable
private fun SmallStatCol(label: String, value: String, color: Color = FinscheAdaptiveColors.heading) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}
