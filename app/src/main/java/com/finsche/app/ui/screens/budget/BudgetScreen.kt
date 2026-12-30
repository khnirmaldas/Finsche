package com.finsche.app.ui.screens.budget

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheRoyalIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetHealthLevel
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.categoryIconForName
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.ui.components.glass.GlassProgressIndicator
import java.time.LocalDate

private val BudgetAmber = Color(0xFFF59E0B)
private val BudgetRed = Color(0xFFEF4444)

internal fun budgetHealthColor(level: BudgetHealthLevel): Color = when (level) {
    BudgetHealthLevel.OK -> FinscheTeal
    BudgetHealthLevel.WARNING -> BudgetAmber
    BudgetHealthLevel.EXCEEDED -> BudgetRed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel,
    onCreateBudget: (String) -> Unit,
    onOpenBudgetDetail: (String) -> Unit,
    onEditBudget: (String, String) -> Unit = { _, _ -> }
) {
    val budgets by viewModel.budgets.collectAsState()
    val historyFilter by viewModel.historyFilter.collectAsState()
    val customRange by viewModel.customRange.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showCreateChooser by remember { mutableStateOf(false) }
    var showCustomStartPicker by remember { mutableStateOf(false) }
    var showCustomEndPicker by remember { mutableStateOf(false) }
    var tempStart by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }

    val filtered = remember(budgets, query) {
        if (query.isBlank()) budgets
        else budgets.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.eventCategory.contains(query, ignoreCase = true) ||
                it.categoryNames.any { c -> c.contains(query, ignoreCase = true) }
        }
    }

    val personalBudgets = remember(filtered) { filtered.filter { it.isPersonalBudget } }
    val groupBudgets = remember(filtered) { filtered.filter { it.isGroupOrEventBudget } }

    val totalPersonalAllocated = personalBudgets.sumOf { it.totalAllocated }
    val totalPersonalSpent = personalBudgets.sumOf { it.totalSpent }
    val totalPersonalRemaining = totalPersonalAllocated - totalPersonalSpent
    val totalPersonalPct = if (totalPersonalAllocated > 0) ((totalPersonalSpent / totalPersonalAllocated) * 100.0).toInt() else 0
    val personalOverallHealth = when {
        totalPersonalAllocated <= 0 -> BudgetHealthLevel.OK
        totalPersonalPct >= 100 -> BudgetHealthLevel.EXCEEDED
        totalPersonalPct >= 75 -> BudgetHealthLevel.WARNING
        else -> BudgetHealthLevel.OK
    }

    val totalGroupAllocated = groupBudgets.sumOf { it.totalAllocated }
    val totalGroupSpent = groupBudgets.sumOf { it.totalSpent }
    val totalMyGroupSpent = groupBudgets.sumOf { it.myPersonalSpent }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Budget",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
                val activeCustomRange = customRange
                Text(
                    if (historyFilter == BudgetHistoryFilter.ARCHIVED) "Completed & archived history"
                    else if (historyFilter == BudgetHistoryFilter.CUSTOM && activeCustomRange != null)
                        "${DateUtils.formatShort(activeCustomRange.first)} – ${DateUtils.formatShort(activeCustomRange.second)}"
                    else "Personal limits & group events",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, FinscheAdaptiveColors.cardBorder),
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        searchVisible = !searchVisible
                        if (!searchVisible) query = ""
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = FinscheAdaptiveColors.heading,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { showCreateChooser = true },
                colors = ButtonDefaults.buttonColors(containerColor = FinscheTeal),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = FinscheWhite)
                Spacer(Modifier.width(4.dp))
                Text("Create", style = MaterialTheme.typography.labelMedium, color = FinscheWhite, fontWeight = FontWeight.Bold)
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search personal categories, trips, or events") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            )
        }

        // Period & History Filter Strip (This Month, Last Month, Custom, Completed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BudgetHistoryFilter.entries.forEach { f ->
                val selected = historyFilter == f
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) FinscheAdaptiveColors.indigoAccent else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, if (selected) FinscheAdaptiveColors.indigoAccent else FinscheAdaptiveColors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (f == BudgetHistoryFilter.CUSTOM) showCustomStartPicker = true
                            else viewModel.setHistoryFilter(f)
                        }
                ) {
                    Text(
                        text = f.label,
                        color = if (selected) FinscheWhite else FinscheAdaptiveColors.subText,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ================= SECTION A: PERSONAL BUDGET =================
            item(key = "sec_personal_hdr") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FinscheTeal.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = FinscheTealDark, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Personal Budget",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                    Text(
                        text = "+ Add",
                        color = FinscheAdaptiveColors.tealText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCreateBudget("PERSONAL") }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (personalBudgets.isNotEmpty()) {
                item(key = "sec_personal_summary") {
                    PersonalBudgetOverviewCard(
                        allocated = totalPersonalAllocated,
                        spent = totalPersonalSpent,
                        remaining = totalPersonalRemaining,
                        percent = totalPersonalPct,
                        health = personalOverallHealth,
                        currencySymbol = prefs.currencySymbol
                    )
                }
                items(personalBudgets, key = { "p_${it.id}" }) { budget ->
                    PersonalBudgetCard(
                        budget = budget,
                        currencySymbol = prefs.currencySymbol,
                        onClick = { onOpenBudgetDetail(budget.id) },
                        onEdit = { onEditBudget(budget.id, "PERSONAL") }
                    )
                }
            } else {
                item(key = "sec_personal_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No personal budgets yet",
                        subtitle = "Set monthly limits for Food, Groceries, Transport or Bills — expenses update automatically.",
                        actionLabel = "+ Create Personal Budget",
                        onAction = { onCreateBudget("PERSONAL") }
                    )
                }
            }

            // ================= SECTION B: GROUP & EVENT BUDGET =================
            item(key = "sec_group_hdr") {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FinschePurplePrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = FinschePurplePrimary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Group & Event Budget",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                    Text(
                        text = "+ Add",
                        color = FinschePurplePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCreateBudget("GROUP") }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (groupBudgets.isNotEmpty()) {
                item(key = "sec_group_summary") {
                    GroupOverviewSummaryCard(
                        activeCount = groupBudgets.size,
                        totalPlanned = totalGroupAllocated,
                        totalSpent = totalGroupSpent,
                        mySpent = totalMyGroupSpent,
                        currencySymbol = prefs.currencySymbol
                    )
                }
                items(groupBudgets, key = { "g_${it.id}" }) { budget ->
                    GroupEventBudgetCard(
                        budget = budget,
                        currencySymbol = prefs.currencySymbol,
                        onClick = { onOpenBudgetDetail(budget.id) },
                        onEdit = { onEditBudget(budget.id, "GROUP") }
                    )
                }
            } else {
                item(key = "sec_group_empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.FlightTakeoff,
                        title = if (historyFilter == BudgetHistoryFilter.ARCHIVED) "No completed events yet" else "No group or event budgets",
                        subtitle = "Plan trips like Goa, birthdays or weddings with separate overall and personal budgets.",
                        actionLabel = "+ Create Group / Event",
                        onAction = { onCreateBudget("GROUP") }
                    )
                }
            }
        }
    }

    if (showCreateChooser) {
        ModalBottomSheet(
            onDismissRequest = { showCreateChooser = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = LocalLiquidGlassTokens.current.strongFillTop,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Choose Budget Type",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
                Text(
                    "Keep monthly personal spending limits separate from trips and group events.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText
                )
                ChooserOptionCard(
                    icon = Icons.Rounded.Person,
                    accent = FinscheTeal,
                    title = "Personal Budget",
                    subtitle = "Monthly, weekly or custom limit per category. Auto-tracks your expenses.",
                    onClick = {
                        showCreateChooser = false
                        onCreateBudget("PERSONAL")
                    }
                )
                ChooserOptionCard(
                    icon = Icons.Rounded.Groups,
                    accent = FinschePurplePrimary,
                    title = "Group & Event Budget",
                    subtitle = "Trips, birthdays, weddings & shopping with both overall and personal limits.",
                    onClick = {
                        showCreateChooser = false
                        onCreateBudget("GROUP")
                    }
                )
            }
        }
    }

    if (showCustomStartPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcEpochMillis(tempStart))
        DatePickerDialog(
            onDismissRequest = { showCustomStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { tempStart = DateUtils.fromUtcEpochMillis(it) }
                    showCustomStartPicker = false
                    showCustomEndPicker = true
                }) { Text("Next: End Date", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCustomStartPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showCustomEndPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcEpochMillis(LocalDate.now()))
        DatePickerDialog(
            onDismissRequest = { showCustomEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val end = state.selectedDateMillis?.let { DateUtils.fromUtcEpochMillis(it) } ?: LocalDate.now()
                    viewModel.setCustomDateRange(tempStart, end)
                    showCustomEndPicker = false
                }) { Text("Apply", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCustomEndPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun PersonalBudgetOverviewCard(
    allocated: Double,
    spent: Double,
    remaining: Double,
    percent: Int,
    health: BudgetHealthLevel,
    currencySymbol: String
) {
    val barColor = budgetHealthColor(health)
    FinscheCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Total Monthly Allocated", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                    Text(
                        CurrencyFormatter.format(allocated, currencySymbol),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = barColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        "$percent% used",
                        color = barColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            GlassProgressIndicator(
                progress = if (allocated > 0) (spent / allocated).toFloat().coerceIn(0f, 1f) else 0f,
                height = 9.dp,
                startColor = barColor.copy(alpha = 0.85f),
                endColor = barColor
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Spent", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    Text(CurrencyFormatter.format(spent, currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (remaining >= 0) "Remaining" else "Exceeded By", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    Text(
                        CurrencyFormatter.format(if (remaining >= 0) remaining else -remaining, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (remaining >= 0) FinscheTealDark else BudgetRed
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalBudgetCard(
    budget: Budget,
    currencySymbol: String,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val barColor = budgetHealthColor(budget.healthLevel)
    val mainCat = budget.categoryNames.firstOrNull() ?: budget.name
    val catColor = categoryColorForName(mainCat)

    FinscheCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIconForName(mainCat), contentDescription = mainCat, tint = catColor, modifier = Modifier.size(21.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(budget.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                    Text(
                        "${budget.period.label} · ${budget.categoryNames.joinToString(", ").ifBlank { "General" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${budget.utilizationPercent}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${budget.name}", tint = FinscheAdaptiveColors.subText, modifier = Modifier.size(16.dp))
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(18.dp))
            }

            GlassProgressIndicator(
                progress = budget.utilizationFraction.coerceIn(0f, 1f),
                height = 7.dp,
                startColor = barColor.copy(alpha = 0.85f),
                endColor = barColor
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${CurrencyFormatter.format(budget.totalSpent, currencySymbol)} / ${CurrencyFormatter.format(budget.totalAllocated, currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FinscheAdaptiveColors.heading
                )
                if (budget.remaining < 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = BudgetRed, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "Over by ${CurrencyFormatter.format(-budget.remaining, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BudgetRed
                        )
                    }
                } else {
                    Text(
                        "${CurrencyFormatter.format(budget.remaining, currencySymbol)} left",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinscheAdaptiveColors.subText
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupOverviewSummaryCard(
    activeCount: Int,
    totalPlanned: Double,
    totalSpent: Double,
    mySpent: Double,
    currencySymbol: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(FinscheNavy, FinscheRoyalIndigo, FinschePurplePrimary)))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$activeCount Active Event${if (activeCount == 1) "" else "s"}", color = FinscheWhite.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("Remaining ${CurrencyFormatter.format((totalPlanned - totalSpent).coerceAtLeast(0.0), currencySymbol)}", color = FinscheTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Planned Overall", color = FinscheWhite.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text(CurrencyFormatter.format(totalPlanned, currencySymbol), color = FinscheWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Expenses", color = FinscheWhite.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text(CurrencyFormatter.format(totalSpent, currencySymbol), color = FinscheWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("My Spending", color = FinscheWhite.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text(CurrencyFormatter.format(mySpent, currencySymbol), color = FinscheTeal, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GroupEventBudgetCard(
    budget: Budget,
    currencySymbol: String,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val (icon, tint) = when (budget.type) {
        BudgetType.TRAVEL -> Icons.Rounded.FlightTakeoff to FinscheBlue
        BudgetType.EVENT -> Icons.Rounded.Event to FinscheIndigo
        else -> Icons.Rounded.Groups to FinschePurplePrimary
    }
    val barColor = budgetHealthColor(budget.healthLevel)

    FinscheCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            budget.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FinscheAdaptiveColors.heading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (budget.eventCategory.isNotBlank()) {
                            Surface(color = tint.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                Text(budget.eventCategory, color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(13.dp), tint = FinscheAdaptiveColors.mutedText)
                        Spacer(Modifier.width(4.dp))
                        Text("${budget.memberCount} ${if (budget.memberCount == 1) "person" else "people"}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(11.dp), tint = FinscheAdaptiveColors.mutedText)
                        Spacer(Modifier.width(4.dp))
                        Text("${DateUtils.formatShort(budget.startDate)} – ${DateUtils.formatShort(budget.endDate)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${budget.name}", tint = FinscheAdaptiveColors.subText, modifier = Modifier.size(17.dp))
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Overall", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    Text(
                        if (budget.totalAllocated > 0) {
                            "${CurrencyFormatter.format(budget.totalSpent, currencySymbol)} / ${CurrencyFormatter.format(budget.totalAllocated, currencySymbol)}"
                        } else {
                            "Spent ${CurrencyFormatter.format(budget.totalSpent, currencySymbol)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading
                    )
                }
                if (budget.personalAllocated > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("My Personal", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                        Text(
                            "${CurrencyFormatter.format(budget.myPersonalSpent, currencySymbol)} / ${CurrencyFormatter.format(budget.personalAllocated, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = FinscheAdaptiveColors.tealText
                        )
                    }
                }
            }

            GlassProgressIndicator(
                progress = budget.utilizationFraction.coerceIn(0f, 1f),
                height = 7.dp,
                startColor = barColor.copy(alpha = 0.85f),
                endColor = barColor
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                when {
                    budget.totalAllocated <= 0 -> {
                        Text(
                            "No group limit set",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinscheAdaptiveColors.subText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    budget.remaining >= 0 -> {
                        Text(
                            "Remaining ${CurrencyFormatter.format(budget.remaining, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FinscheAdaptiveColors.subText,
                            fontWeight = FontWeight.Medium
                        )
                        Text("${budget.utilizationPercent}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = barColor)
                    }
                    else -> {
                        Text(
                            "Over by ${CurrencyFormatter.format(-budget.remaining, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BudgetRed,
                            fontWeight = FontWeight.Medium
                        )
                        Text("${budget.utilizationPercent}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = barColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChooserOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, FinscheAdaptiveColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = FinscheAdaptiveColors.mutedText)
        }
    }
}
