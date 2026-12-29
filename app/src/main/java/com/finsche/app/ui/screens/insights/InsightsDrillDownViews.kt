package com.finsche.app.ui.screens.insights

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.ui.components.CategoryIconBadge
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.ExpenseDonutChart
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.TrendLineChart
import com.finsche.app.ui.components.categoryColorForName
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
    onBack: () -> Unit,
    onSelectPerson: (PersonLedgerAggregate) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        FinscheSubTopBar(title = "Lent / Borrowed Insights", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FinscheCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Money I Lent", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText, fontWeight = FontWeight.SemiBold)
                            Text(CurrencyFormatter.format(state.lendOweDashboard.willReceiveTotal, currencySymbol), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FinscheTealDark)
                            Text("Original: ${CurrencyFormatter.format(state.totalOriginalLent, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                            Text("Repaid: ${CurrencyFormatter.format(state.totalRepaidToMe, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheTealDark)
                            Text("${state.lendOweDashboard.willReceivePeopleCount} ${if (state.lendOweDashboard.willReceivePeopleCount == 1) "person owes" else "people owe"} me", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        }
                    }
                    FinscheCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Money I Borrowed", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText, fontWeight = FontWeight.SemiBold)
                            Text(CurrencyFormatter.format(state.lendOweDashboard.needToPayTotal, currencySymbol), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FinscheExpense)
                            Text("Borrowed: ${CurrencyFormatter.format(state.totalOriginalBorrowed, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                            Text("Repaid: ${CurrencyFormatter.format(state.totalRepaidByMe, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheTealDark)
                            Text("${state.lendOweDashboard.needToPayPeopleCount} ${if (state.lendOweDashboard.needToPayPeopleCount == 1) "person" else "people"} I owe", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        }
                    }
                }
            }

            item {
                Text("Person-Wise Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
            }

            if (state.personAggregates.isEmpty()) {
                item { EmptyStateCard(icon = Icons.Rounded.Groups, title = "No lending or borrowing records", subtitle = "Split an expense or add a Lent / Borrowed entry to track balances here.") }
            } else {
                items(state.personAggregates, key = { it.personName }) { agg ->
                    FinscheCard(onClick = { onSelectPerson(agg) }, contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background((if (agg.isOweToMe) FinscheTeal else FinscheExpense).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(agg.personName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = if (agg.isOweToMe) FinscheTealDark else FinscheExpense)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agg.personName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                Text(
                                    "${if (agg.isOweToMe) "Owes me" else "I owe"} · ${agg.status.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FinscheAdaptiveColors.subText
                                )
                            }
                            Text(
                                CurrencyFormatter.format(agg.outstandingAmount, currencySymbol),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (agg.status == LendOweStatus.SETTLED) FinscheTealDark else if (agg.isOweToMe) FinscheTealDark else FinscheExpense
                            )
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
                        }
                    }
                }
            }
        }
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                                Text("Mark as Settled / Record Repayment", color = FinscheTealDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    settleTarget?.let { item ->
        val pMember = if (item.kind == LendOweKind.DIRECT_OWE) item.counterpartyMember
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.member
        val maxDue = if (item.kind == LendOweKind.DIRECT_OWE) item.outstandingAmount
        else item.participants.firstOrNull { it.member.displayName.equals(person.personName, true) }?.outstanding ?: item.outstandingAmount

        var amtText by remember(item) { mutableStateOf(if (maxDue % 1.0 == 0.0) maxDue.toLong().toString() else String.format(java.util.Locale.US, "%.2f", maxDue)) }
        var err by remember(item) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { settleTarget = null },
            title = { Text("Record Settlement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repayments update your available balance without counting as income or expense.", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = CurrencyFormatter.sanitizeDecimalInput(it); err = null },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    err?.let { Text(it, color = FinscheExpense, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FinscheTeal),
                    onClick = {
                        val amt = amtText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0 || pMember == null) {
                            err = "Enter a valid amount"
                            return@Button
                        }
                        viewModel.recordRepaymentOrSettle(
                            item = item,
                            participant = pMember,
                            amount = amt,
                            maxAllowed = maxDue,
                            onDone = { settleTarget = null },
                            onFailure = { err = it }
                        )
                    }
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { settleTarget = null }) { Text("Cancel") } }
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
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                            LinearProgressIndicator(
                                progress = { row.budget.utilizationFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                strokeCap = StrokeCap.Round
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

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                        HorizontalDivider(color = FinscheAdaptiveColors.cardBorder.copy(alpha = 0.5f))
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
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                LinearProgressIndicator(
                    progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = c,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    strokeCap = StrokeCap.Round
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
