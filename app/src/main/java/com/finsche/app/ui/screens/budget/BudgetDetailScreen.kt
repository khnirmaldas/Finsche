package com.finsche.app.ui.screens.budget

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheExpenseSoft
import com.finsche.app.core.theme.FinscheIndigo
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.ui.components.CategoryIconBadge
import com.finsche.app.ui.components.ConfirmDialog
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.components.categoryColorForName

@Composable
fun BudgetDetailScreen(
    budgetId: String,
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onAddGroupExpense: (String) -> Unit,
    onOpenBankAccounts: () -> Unit,
    onOpenAddTransaction: () -> Unit = {},
    onEditBudget: (String, String) -> Unit = { _, _ -> }
) {
    val detailFlow = remember(budgetId) { viewModel.observeBudgetDetail(budgetId) }
    val detail by detailFlow.collectAsState(initial = BudgetDetailUiState())
    val prefs by viewModel.preferences.collectAsState()

    var activeTab by remember { mutableIntStateOf(0) } // Group: 0=Expenses, 1=People, 2=Settlement, 3=Breakdown
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMemberBudget by remember { mutableStateOf<BudgetMember?>(null) }
    var showDeleteBudgetDialog by remember { mutableStateOf(false) }
    var showSettleConfirmDialog by remember { mutableStateOf(false) }
    val checkedIds = remember { mutableStateListOf<String>() }

    val budget = detail.budget

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(
            title = budget?.name ?: "Budget Details",
            onBack = onBack,
            actions = {
                if (budget != null && budget.isGroupOrEventBudget) {
                    IconButton(onClick = { showAddMemberDialog = true }) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add participant", tint = FinscheAdaptiveColors.heading)
                    }
                }
                if (budget != null) {
                    IconButton(onClick = {
                        val mode = if (budget.isPersonalBudget) "PERSONAL" else "GROUP"
                        onEditBudget(budgetId, mode)
                    }) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit budget",
                            tint = FinscheAdaptiveColors.heading
                        )
                    }
                    IconButton(onClick = { viewModel.setBudgetArchived(budgetId, !budget.isArchived) }) {
                        Icon(
                            if (budget.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (budget.isArchived) "Restore budget" else "Complete & archive",
                            tint = FinscheAdaptiveColors.heading
                        )
                    }
                }
                IconButton(onClick = { showDeleteBudgetDialog = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", tint = FinscheExpense)
                }
            }
        )

        if (budget == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Loading budget...", color = FinscheAdaptiveColors.subText)
            }
            return@Column
        }

        // ================= PERSONAL BUDGET DETAIL =================
        if (budget.isPersonalBudget) {
            val barColor = budgetHealthColor(budget.healthLevel)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FinscheCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${budget.period.label} Limit", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                                    Text(CurrencyFormatter.format(budget.totalAllocated, prefs.currencySymbol), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                }
                                Surface(color = barColor.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        "${budget.utilizationPercent}% used",
                                        color = barColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { budget.utilizationFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                strokeCap = StrokeCap.Round
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Spent: ${CurrencyFormatter.format(budget.totalSpent, prefs.currencySymbol)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                Text(
                                    if (budget.remaining >= 0) "Remaining: ${CurrencyFormatter.format(budget.remaining, prefs.currencySymbol)}"
                                    else "Exceeded: ${CurrencyFormatter.format(-budget.remaining, prefs.currencySymbol)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (budget.remaining >= 0) FinscheTealDark else Color(0xFFEF4444)
                                )
                            }
                            if (budget.remaining < 0) {
                                Surface(color = Color(0xFFEF4444).copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            "Overspending warning: ${CurrencyFormatter.format(-budget.remaining, prefs.currencySymbol)} over your allocated limit.",
                                            color = Color(0xFFEF4444),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Matched Transactions (${detail.personalTransactions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading
                    )
                }

                if (detail.personalTransactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Person,
                            title = "No matching expenses yet",
                            subtitle = "Add an expense under ${budget.categoryNames.joinToString(", ")} in Transactions — it updates here automatically.",
                            actionLabel = "+ Add Expense",
                            onAction = onOpenAddTransaction
                        )
                    }
                } else {
                    items(detail.personalTransactions, key = { it.id }) { tx ->
                        FinscheCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryIconBadge(tx.categoryName, categoryColorForName(tx.categoryName))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.title, style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading)
                                    Text(
                                        "${DateUtils.formatDisplay(tx.date)}${if (tx.notes.isNotBlank()) " · ${tx.notes}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FinscheAdaptiveColors.subText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "-${CurrencyFormatter.format(tx.amount, prefs.currencySymbol)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = FinscheExpense
                                )
                            }
                        }
                    }
                }
            }
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    PrimaryGradientButton(
                        text = "Add Expense",
                        icon = Icons.Rounded.Add,
                        useTealGradient = true,
                        onClick = onOpenAddTransaction
                    )
                }
            }
        } else {
            // ================= GROUP & EVENT BUDGET DETAIL =================
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(FinscheNavy, FinscheIndigo, FinscheBlue, FinscheTeal)))
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(color = FinscheWhite.copy(alpha = 0.22f), shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        budget.eventCategory.ifBlank { budget.type.label },
                                        color = FinscheWhite,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (budget.isArchived) {
                                    Surface(color = Color(0xFF10B981).copy(alpha = 0.85f), shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            "Completed",
                                            color = FinscheWhite,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(budget.name, style = MaterialTheme.typography.headlineMedium, color = FinscheWhite, fontWeight = FontWeight.Bold)
                            if (budget.description.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(budget.description, style = MaterialTheme.typography.bodySmall, color = FinscheWhite.copy(alpha = 0.85f))
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = FinscheWhite, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${DateUtils.formatShort(budget.startDate)} – ${DateUtils.formatDisplay(budget.endDate)}", color = FinscheWhite.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.width(16.dp))
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = FinscheWhite, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${detail.members.size} ${if (detail.members.size == 1) "Person" else "People"}", color = FinscheWhite.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // TWO DISTINCT BUDGET LEVELS (Overall Group Budget vs My Personal Budget)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        DualLevelBudgetCard(
                            title = "Overall Group",
                            allocated = budget.totalAllocated,
                            spent = budget.totalSpent,
                            subtitle = "Shared: ${CurrencyFormatter.format(detail.sharedGroupTotal, prefs.currencySymbol)}",
                            accent = FinschePurplePrimary,
                            currencySymbol = prefs.currencySymbol,
                            modifier = Modifier.weight(1f)
                        )
                        DualLevelBudgetCard(
                            title = "My Personal",
                            allocated = budget.personalAllocated,
                            spent = detail.myPersonalEventSpent,
                            subtitle = if (budget.personalAllocated > 0) "Remaining ${CurrencyFormatter.format((budget.personalAllocated - detail.myPersonalEventSpent), prefs.currencySymbol)}" else "No limit set",
                            accent = FinscheTeal,
                            currencySymbol = prefs.currencySymbol,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4 Tabs: Expenses | People | Settlement | Summary
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, FinscheAdaptiveColors.cardBorder)
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf("Expenses", "People", "Settle", "Summary").forEachIndexed { idx, label ->
                                val selected = activeTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) FinscheTeal else Color.Transparent)
                                        .clickable { activeTab = idx }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color = if (selected) FinscheWhite else FinscheAdaptiveColors.subText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> { // EXPENSES (clearly labeled Personal vs Shared Group!)
                        if (detail.expenses.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Groups,
                                    title = "No event expenses yet",
                                    subtitle = "Add a personal event expense (e.g., ₹400 sweets) or a shared group expense (e.g., ₹3,000 stay).",
                                    actionLabel = "+ Add Expense",
                                    onAction = { onAddGroupExpense(budgetId) }
                                )
                            }
                        } else {
                            items(detail.expenses, key = { it.id }) { exp ->
                                val isPersonalScope = exp.scope == ExpenseScope.PERSONAL
                                FinscheCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CategoryIconBadge(exp.categoryName, categoryColorForName(exp.categoryName))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    exp.description,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = FinscheAdaptiveColors.heading,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    color = if (isPersonalScope) FinscheTeal.copy(alpha = 0.16f) else FinschePurplePrimary.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        if (isPersonalScope) "Personal" else "Group (${exp.splits.size})",
                                                        color = if (isPersonalScope) FinscheTealDark else FinschePurplePrimary,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                "${exp.categoryName} · Paid by ${exp.paidByName} · ${DateUtils.formatShort(exp.date)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FinscheAdaptiveColors.subText
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                CurrencyFormatter.format(exp.amount, prefs.currencySymbol),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FinscheAdaptiveColors.heading
                                            )
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = FinscheAdaptiveColors.mutedText,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable { viewModel.deleteGroupExpense(exp.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> { // PEOPLE (planned budget, actual personal, contribution, remaining)
                        items(detail.memberBalances, key = { it.member.id }) { mb ->
                            FinscheCard(contentPadding = PaddingValues(14.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(FinschePurplePrimary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(mb.member.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = FinschePurplePrimary)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (mb.member.isCurrentUser) "${mb.member.displayName} (You)" else mb.member.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FinscheAdaptiveColors.heading
                                            )
                                            Text(
                                                "Personal: ${CurrencyFormatter.format(mb.personalSpent, prefs.currencySymbol)} · Shared paid: ${CurrencyFormatter.format(mb.sharedContribution, prefs.currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FinscheAdaptiveColors.subText
                                            )
                                        }
                                        IconButton(onClick = { editingMemberBudget = mb.member }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit planned budget", tint = FinscheAdaptiveColors.mutedText, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        if (mb.member.plannedBudget > 0) {
                                            val rem = mb.remainingPersonalBudget
                                            Text(
                                                "Planned ${CurrencyFormatter.format(mb.member.plannedBudget, prefs.currencySymbol)} · ${if (rem >= 0) "Left ${CurrencyFormatter.format(rem, prefs.currencySymbol)}" else "Over ${CurrencyFormatter.format(-rem, prefs.currencySymbol)}"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (rem >= 0) FinscheAdaptiveColors.subText else Color(0xFFEF4444)
                                            )
                                        } else {
                                            Text("Share: ${CurrencyFormatter.format(mb.totalShare, prefs.currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                                        }
                                        val netColor = when {
                                            mb.netBalance > 0.01 -> FinscheTealDark
                                            mb.netBalance < -0.01 -> FinscheExpense
                                            else -> FinscheAdaptiveColors.mutedText
                                        }
                                        Text(
                                            when {
                                                mb.netBalance > 0.01 -> "Gets ${CurrencyFormatter.format(mb.netBalance, prefs.currencySymbol)}"
                                                mb.netBalance < -0.01 -> "Owes ${CurrencyFormatter.format(-mb.netBalance, prefs.currencySymbol)}"
                                                else -> "Settled"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = netColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> { // SETTLEMENT
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Surface(color = FinscheAdaptiveColors.tealSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = FinscheAdaptiveColors.tealText, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("You will get", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                                            Text(CurrencyFormatter.format(detail.youWillGetTotal, prefs.currencySymbol), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.tealText)
                                        }
                                    }
                                }
                                Surface(color = FinscheAdaptiveColors.expenseSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = FinscheAdaptiveColors.expenseText, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("You owe", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                                            Text(CurrencyFormatter.format(detail.youOweTotal, prefs.currencySymbol), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.expenseText)
                                        }
                                    }
                                }
                            }
                        }

                        val receivables = detail.suggestions.filter { it.direction == SettlementDirection.RECEIVE }
                        val payables = detail.suggestions.filter { it.direction == SettlementDirection.PAY }

                        if (receivables.isEmpty() && payables.isEmpty()) {
                            item {
                                EmptyStateCard(icon = Icons.Rounded.VerifiedUser, title = "All settled up!", subtitle = "No pending shared balances need settlement.")
                            }
                        }
                        if (receivables.isNotEmpty()) {
                            item { Text("Who should pay you?", style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold) }
                            items(receivables, key = { it.id }) { s ->
                                val isChecked = s.id in checkedIds
                                FinscheCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = isChecked, onCheckedChange = { if (it) checkedIds.add(s.id) else checkedIds.remove(s.id) }, colors = CheckboxDefaults.colors(checkedColor = FinscheTeal))
                                        Text(s.fromMember.displayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading)
                                        Text(CurrencyFormatter.format(s.amount, prefs.currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheTealDark)
                                    }
                                }
                            }
                        }
                        if (payables.isNotEmpty()) {
                            item { Text("Who you need to pay?", style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold) }
                            items(payables, key = { it.id }) { s ->
                                val isChecked = s.id in checkedIds
                                FinscheCard(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = isChecked, onCheckedChange = { if (it) checkedIds.add(s.id) else checkedIds.remove(s.id) }, colors = CheckboxDefaults.colors(checkedColor = FinschePurplePrimary))
                                        Text(s.toMember.displayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading)
                                        Text(CurrencyFormatter.format(s.amount, prefs.currencySymbol), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheExpense)
                                    }
                                }
                            }
                        }
                        if (detail.settlements.isNotEmpty()) {
                            item { Text("Settlement Audit History", style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.subText) }
                            items(detail.settlements, key = { it.id }) { rec ->
                                FinscheCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = FinscheTeal, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${rec.fromMemberName} → ${rec.toMemberName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading)
                                            Text(DateUtils.formatDisplay(rec.date), style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                                        }
                                        Text(CurrencyFormatter.format(rec.amount, prefs.currencySymbol), fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                    }
                                }
                            }
                        }
                    }

                    3 -> { // SUMMARY / CATEGORY BREAKDOWN
                        if (detail.categoryBreakdowns.isEmpty()) {
                            item {
                                EmptyStateCard(icon = Icons.Rounded.Groups, title = "No spending breakdown yet", subtitle = "Add expenses to see category distribution across this event.")
                            }
                        } else {
                            item {
                                FinscheCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Expenses by Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                                        detail.categoryBreakdowns.forEach { bd ->
                                            val c = categoryColorForName(bd.categoryName)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(bd.categoryName, style = MaterialTheme.typography.bodyMedium, color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Medium)
                                                    Text(
                                                        "${CurrencyFormatter.format(bd.amount, prefs.currencySymbol)} (${bd.percentage.toInt()}%)",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = c
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { (bd.percentage / 100f).coerceIn(0f, 1f) },
                                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                                                    color = c,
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
                }
                item { Spacer(Modifier.height(12.dp)) }
            }

            // Bottom CTA
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    if (activeTab == 2) {
                        PrimaryGradientButton(
                            text = "Mark as Settled (${checkedIds.size})",
                            useTealGradient = true,
                            icon = Icons.Rounded.Check,
                            enabled = checkedIds.isNotEmpty(),
                            onClick = { showSettleConfirmDialog = true }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Your available balance updates ONLY after confirmation.", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    } else {
                        PrimaryGradientButton(
                            text = "Add Event Expense",
                            icon = Icons.Rounded.Add,
                            onClick = { onAddGroupExpense(budgetId) }
                        )
                    }
                }
            }
        }
    }

    if (showAddMemberDialog) {
        var newName by remember { mutableStateOf("") }
        var newPlanned by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            title = { Text("Add Participant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, singleLine = true, shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(
                        value = newPlanned,
                        onValueChange = { newPlanned = CurrencyFormatter.sanitizeDecimalInput(it) },
                        label = { Text("Planned Budget (Optional)") },
                        prefix = { Text(prefs.currencySymbol) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.addParticipant(budgetId, newName, newPlanned.toDoubleOrNull() ?: 0.0)
                        showAddMemberDialog = false
                    }
                }) { Text("Add", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddMemberDialog = false }) { Text("Cancel") } }
        )
    }

    editingMemberBudget?.let { member ->
        var amtText by remember(member) { mutableStateOf(if (member.plannedBudget > 0) member.plannedBudget.toLong().toString() else "") }
        AlertDialog(
            onDismissRequest = { editingMemberBudget = null },
            title = { Text("Planned Budget — ${member.displayName}") },
            text = {
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = CurrencyFormatter.sanitizeDecimalInput(it) },
                    label = { Text("Planned personal spend (${prefs.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateMemberPlannedBudget(member.id, amtText.toDoubleOrNull() ?: 0.0)
                    editingMemberBudget = null
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editingMemberBudget = null }) { Text("Cancel") } }
        )
    }

    if (showSettleConfirmDialog) {
        val selectedSuggestions = detail.suggestions.filter { it.id in checkedIds }
        AlertDialog(
            onDismissRequest = { showSettleConfirmDialog = false },
            title = { Text("Confirm Settlement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Confirming updates your available balance and creates an immutable audit record:",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    selectedSuggestions.forEach { s ->
                        val label = if (s.direction == SettlementDirection.RECEIVE) {
                            "+ Receive ${CurrencyFormatter.format(s.amount, prefs.currencySymbol)} from ${s.fromMember.displayName}"
                        } else {
                            "- Pay ${CurrencyFormatter.format(s.amount, prefs.currencySymbol)} to ${s.toMember.displayName}"
                        }
                        Text(label, fontWeight = FontWeight.SemiBold, color = if (s.direction == SettlementDirection.RECEIVE) FinscheTealDark else FinscheExpense)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.confirmSettlements(budgetId, selectedSuggestions, null) {
                        checkedIds.clear()
                        showSettleConfirmDialog = false
                    }
                }) { Text("Confirm & Settle", color = FinscheTealDark, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showSettleConfirmDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteBudgetDialog) {
        ConfirmDialog(
            title = "Delete ${budget?.name ?: "budget"}?",
            message = "This removes the budget record. Existing main-ledger transactions are preserved for personal budgets.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteBudget(budgetId, onBack)
                showDeleteBudgetDialog = false
            },
            onDismiss = { showDeleteBudgetDialog = false }
        )
    }
}

@Composable
private fun DualLevelBudgetCard(
    title: String,
    allocated: Double,
    spent: Double,
    subtitle: String,
    accent: Color,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val pct = if (allocated > 0) ((spent / allocated) * 100.0).toInt() else 0
    val barColor = when {
        allocated <= 0 -> accent
        pct >= 100 -> Color(0xFFEF4444)
        pct >= 75 -> Color(0xFFF59E0B)
        else -> accent
    }
    FinscheCard(modifier = modifier, contentPadding = PaddingValues(13.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText, fontWeight = FontWeight.SemiBold)
                if (allocated > 0) Text("$pct%", style = MaterialTheme.typography.labelSmall, color = barColor, fontWeight = FontWeight.Bold)
            }
            Text(
                CurrencyFormatter.format(spent, currencySymbol),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FinscheAdaptiveColors.heading,
                maxLines = 1
            )
            if (allocated > 0) {
                Text("of ${CurrencyFormatter.format(allocated, currencySymbol)}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                LinearProgressIndicator(
                    progress = { (spent / allocated).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    strokeCap = StrokeCap.Round
                )
            }
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
