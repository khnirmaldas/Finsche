package com.finsche.app.ui.screens.insights

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.ExpenseDonutChart
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.IncomeExpenseBarChart
import com.finsche.app.ui.components.TrendLineChart
import com.finsche.app.ui.components.glass.GlassProgressIndicator
import com.finsche.app.ui.screens.transactions.DatePickerField

private sealed interface InsightsDestination {
    data object Home : InsightsDestination
    data object Expenses : InsightsDestination
    data object Income : InsightsDestination
    data object Savings : InsightsDestination
    data object LendOwe : InsightsDestination
    data object SplitPayments : InsightsDestination
    data object PersonalBudgets : InsightsDestination
    data class PersonDetail(val personName: String) : InsightsDestination
    data class EventReport(val budgetId: String) : InsightsDestination
    data class TxList(val title: String, val txs: List<FinscheTransaction>) : InsightsDestination
    data class EventCategoryTxs(val title: String, val expenses: List<GroupExpense>) : InsightsDestination
}

@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onOpenBudgetDetail: (String) -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val dateRange by viewModel.dateRange.collectAsState()
    val customStart by viewModel.customStart.collectAsState()
    val customEnd by viewModel.customEnd.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    val backStack = remember { mutableStateListOf<InsightsDestination>(InsightsDestination.Home) }
    val current = backStack.lastOrNull() ?: InsightsDestination.Home

    fun push(dest: InsightsDestination) { backStack.add(dest) }
    fun pop() { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    BackHandler(enabled = backStack.size > 1) { pop() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .statusBarsPadding()
    ) {
        when (val dest = current) {
            is InsightsDestination.Expenses -> ExpenseInsightsView(
                state = state,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onSelectCategory = { cat ->
                    val list = state.expenseTransactions.filter { it.categoryName.equals(cat, true) }
                    push(InsightsDestination.TxList(cat, list))
                }
            )
            is InsightsDestination.Income -> IncomeInsightsView(
                state = state,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onSelectSource = { src ->
                    val list = state.incomeTransactions.filter {
                        it.categoryName.equals(src, true) || it.counterparty?.equals(src, true) == true
                    }
                    push(InsightsDestination.TxList(src, list))
                }
            )
            is InsightsDestination.Savings -> SavingsInsightsView(
                state = state,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onSelectDestination = { dst ->
                    val list = state.savingsTransactions.filter { it.categoryName.equals(dst, true) }
                    push(InsightsDestination.TxList(dst, list))
                }
            )
            is InsightsDestination.LendOwe -> LendOweInsightsView(
                state = state,
                currencySymbol = prefs.currencySymbol,
                viewModel = viewModel,
                onBack = ::pop,
                onSelectPerson = { agg -> push(InsightsDestination.PersonDetail(agg.personName)) }
            )
            is InsightsDestination.SplitPayments -> SplitPaymentsInsightsView(
                splitDashboard = state.splitDashboard,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onRecordExpensePayment = { item, amount, date, note, onDone, onError ->
                    viewModel.recordSplitExpensePayment(
                        item = item,
                        amount = amount,
                        notes = note,
                        paymentDate = date,
                        onDone = onDone,
                        onFailure = onError
                    )
                },
                onRecordPersonPayment = { person, amount, date, note, onDone, onError ->
                    viewModel.recordPersonSplitPayment(
                        person = person,
                        amount = amount,
                        notes = note,
                        paymentDate = date,
                        onDone = onDone,
                        onFailure = onError
                    )
                }
            )
            is InsightsDestination.PersonDetail -> {
                val liveAgg = state.personAggregates.firstOrNull { it.personName.equals(dest.personName, true) }
                if (liveAgg != null) {
                    PersonSettlementDetailView(
                        person = liveAgg,
                        currencySymbol = prefs.currencySymbol,
                        viewModel = viewModel,
                        onBack = ::pop
                    )
                } else {
                    pop()
                }
            }
            is InsightsDestination.PersonalBudgets -> PersonalBudgetInsightsView(
                state = state,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onOpenBudget = onOpenBudgetDetail
            )
            is InsightsDestination.EventReport -> EventFinancialReportView(
                budgetId = dest.budgetId,
                viewModel = viewModel,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop,
                onSelectEventCategory = { cat, exps ->
                    push(InsightsDestination.EventCategoryTxs(cat, exps))
                }
            )
            is InsightsDestination.TxList -> TransactionListDrillDownView(
                title = dest.title,
                transactions = dest.txs,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop
            )
            is InsightsDestination.EventCategoryTxs -> EventCategoryDrillDownView(
                title = dest.title,
                expenses = dest.expenses,
                currencySymbol = prefs.currencySymbol,
                onBack = ::pop
            )
            InsightsDestination.Home -> InsightsHomeDashboard(
                state = state,
                dateRange = dateRange,
                customStart = customStart,
                customEnd = customEnd,
                currencySymbol = prefs.currencySymbol,
                onSelectDateRange = { viewModel.setDateRange(it) },
                onSetCustomRange = { s, e -> viewModel.setCustomRange(s, e) },
                onTapExpenses = { push(InsightsDestination.Expenses) },
                onTapIncome = { push(InsightsDestination.Income) },
                onTapSavings = { push(InsightsDestination.Savings) },
                onTapLendOwe = { push(InsightsDestination.LendOwe) },
                onTapSplitPayments = { push(InsightsDestination.SplitPayments) },
                onTapPersonalBudgets = { push(InsightsDestination.PersonalBudgets) },
                onTapEvent = { id -> push(InsightsDestination.EventReport(id)) }
            )
        }
    }
}

@Composable
private fun InsightsHomeDashboard(
    state: ComprehensiveInsightsState,
    dateRange: InsightsDateRange,
    customStart: java.time.LocalDate,
    customEnd: java.time.LocalDate,
    currencySymbol: String,
    onSelectDateRange: (InsightsDateRange) -> Unit,
    onSetCustomRange: (java.time.LocalDate, java.time.LocalDate) -> Unit,
    onTapExpenses: () -> Unit,
    onTapIncome: () -> Unit,
    onTapSavings: () -> Unit,
    onTapLendOwe: () -> Unit,
    onTapSplitPayments: () -> Unit,
    onTapPersonalBudgets: () -> Unit,
    onTapEvent: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Insights", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                Text(
                    "${DateUtils.formatShort(state.startDate)} – ${DateUtils.formatDisplay(state.endDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText
                )
            }
        }

        // Date Filter Strip: This Month | Last Month | Last 3M | This Year | Custom
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightsDateRange.entries.forEach { range ->
                    val active = dateRange == range
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (active) FinscheTeal else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, if (active) FinscheTeal else FinscheAdaptiveColors.cardBorder),
                        modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { onSelectDateRange(range) }
                    ) {
                        Text(
                            range.label,
                            color = if (active) FinscheWhite else FinscheAdaptiveColors.subText,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (dateRange == InsightsDateRange.CUSTOM) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) { DatePickerField("From", customStart) { onSetCustomRange(it, customEnd) } }
                    Column(modifier = Modifier.weight(1f)) { DatePickerField("To", customEnd) { onSetCustomRange(customStart, it) } }
                }
            }
        }

        // Interactive 6-Metric Overall Financial Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OverviewTapCard("Income", CurrencyFormatter.format(state.totalIncome, currencySymbol), FinscheAdaptiveColors.tealText, Icons.Rounded.ArrowUpward, onTapIncome, Modifier.weight(1f))
                    OverviewTapCard("Expenses", CurrencyFormatter.format(state.totalExpenses, currencySymbol), FinscheAdaptiveColors.expenseText, Icons.Rounded.ArrowDownward, onTapExpenses, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OverviewTapCard("Savings", CurrencyFormatter.format(state.totalSavingsPeriod, currencySymbol), FinscheAdaptiveColors.cyanText, Icons.Rounded.Savings, onTapSavings, Modifier.weight(1f))
                    OverviewTapCard("Net Cash Flow", CurrencyFormatter.format(state.netCashFlow, currencySymbol, showSign = true), if (state.netCashFlow >= 0) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.expenseText, Icons.Rounded.AccountBalanceWallet, onTapExpenses, Modifier.weight(1f))
                }
                // Two separate equal-dimension cards: Card 1 = Lent / Borrowed | Card 2 = Split Amounts
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FinscheCard(
                        modifier = Modifier.weight(1f).height(118.dp),
                        onClick = onTapLendOwe,
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = FinscheAdaptiveColors.violetAccent, modifier = Modifier.size(18.dp))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(16.dp))
                            }
                            Text("Lent / Borrowed", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.subText, maxLines = 1)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    "Lent: ${CurrencyFormatter.format(state.lendOweDashboard.willReceiveTotal, currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FinscheAdaptiveColors.tealText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Borrowed: ${CurrencyFormatter.format(state.lendOweDashboard.needToPayTotal, currencySymbol)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FinscheAdaptiveColors.orangeText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    FinscheCard(
                        modifier = Modifier.weight(1f).height(118.dp),
                        onClick = onTapSplitPayments,
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = FinscheAdaptiveColors.cyanText, modifier = Modifier.size(18.dp))
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(16.dp))
                            }
                            Text("Split Amounts", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.subText, maxLines = 1)
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    CurrencyFormatter.format(state.splitDashboard.totalPending, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.splitDashboard.hasPending) FinscheAdaptiveColors.violetAccent else FinscheAdaptiveColors.tealText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (state.splitDashboard.hasPending) {
                                        "${state.splitDashboard.pendingPeopleCount} ${if (state.splitDashboard.pendingPeopleCount == 1) "friend" else "friends"} pending"
                                    } else {
                                        "All splits settled"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FinscheAdaptiveColors.mutedText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!state.hasData) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Insights,
                    title = "No financial activity in this period",
                    subtitle = "Record income, expenses, savings or budgets to unlock full insights and drill-downs."
                )
            }
        } else {
            // Income vs Expense vs Savings Visualisation
            item {
                FinscheCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Income vs Expense vs Savings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        IncomeExpenseBarChart(points = state.trendPoints)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Savings rate: ${state.savingsRatePercent}%", style = MaterialTheme.typography.labelSmall, color = FinscheBlue, fontWeight = FontWeight.SemiBold)
                            Text("Tap cards above for details", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                        }
                    }
                }
            }

            // Category Expense Breakdown Preview (tap to drill in)
            if (state.expenseBreakdowns.isNotEmpty()) {
                item {
                    FinscheCard(onClick = onTapExpenses) {
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Where Your Money Went", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
                            }
                            Spacer(Modifier.height(12.dp))
                            ExpenseDonutChart(
                                breakdowns = state.expenseBreakdowns,
                                totalExpense = state.totalExpenses,
                                currencySymbol = currencySymbol
                            )
                        }
                    }
                }
            }

            // Monthly Spending Trend
            item {
                FinscheCard(onClick = onTapExpenses) {
                    Column {
                        Text("Monthly Financial Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Spacer(Modifier.height(8.dp))
                        TrendLineChart(points = state.trendPoints, valueSelector = { it.expense }, lineColor = FinscheIndigo)
                    }
                }
            }
        }

        // Personal Budget Insights Card
        item {
            FinscheCard(onClick = onTapPersonalBudgets) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Personal Budgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
                    }
                    if (state.personalBudgetRows.isEmpty()) {
                        Text("No personal monthly budgets yet.", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Allocated: ${CurrencyFormatter.format(state.personalBudgetAllocated, currencySymbol)}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                            Text("Actual: ${CurrencyFormatter.format(state.personalBudgetActual, currencySymbol)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                        }
                        GlassProgressIndicator(
                            progress = if (state.personalBudgetAllocated > 0) (state.personalBudgetActual / state.personalBudgetAllocated).toFloat().coerceIn(0f, 1f) else 0f,
                            height = 7.dp,
                            startColor = if (state.personalBudgetOverspent > 0) FinscheExpense.copy(alpha = 0.85f) else FinscheTeal.copy(alpha = 0.85f),
                            endColor = if (state.personalBudgetOverspent > 0) FinscheExpense else FinscheTeal
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Budget saved: ${CurrencyFormatter.format(state.personalBudgetSaved, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.tealText, fontWeight = FontWeight.SemiBold)
                            if (state.personalBudgetOverspent > 0) {
                                Text("Overspent: ${CurrencyFormatter.format(state.personalBudgetOverspent, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.expenseText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Trips & Events Section (active + completed!)
        if (state.eventBudgets.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Trips & Events", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                    Text(CurrencyFormatter.format(state.totalTravelAndEventSpending, currencySymbol), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = FinschePurplePrimary)
                }
            }
            items(state.eventBudgets, key = { it.id }) { event ->
                FinscheCard(onClick = { onTapEvent(event.id) }, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(FinschePurplePrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = FinschePurplePrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${if (event.isArchived) "Completed · " else ""}${event.memberCount} ${if (event.memberCount == 1) "person" else "people"} · My spend ${CurrencyFormatter.format(event.myPersonalSpent, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FinscheAdaptiveColors.subText
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(CurrencyFormatter.format(event.totalSpent, currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                            Text("of ${CurrencyFormatter.format(event.totalAllocated, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
                    }
                }
            }
        }

        // Financial Performance Observations (real data only!)
        if (state.observations.isNotEmpty()) {
            item {
                Text("Financial Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }
            items(state.observations, key = { "${it.title}_${it.detail}" }) { obs ->
                Surface(
                    color = if (obs.isPositive) FinscheAdaptiveColors.tealSoft else FinscheAdaptiveColors.expenseSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = if (obs.isPositive) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.expenseText,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(obs.title, style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold)
                            Text(obs.detail, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTapCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FinscheCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(13.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(16.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
