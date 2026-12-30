package com.finsche.app.ui.screens.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.usecase.SplitCalculator
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.screens.transactions.DatePickerField
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddGroupExpenseScreen(
    budgetId: String,
    viewModel: BudgetViewModel,
    onBack: () -> Unit,
    onOpenBankAccounts: () -> Unit,
    editExpenseId: String? = null
) {
    val detailFlow = remember(budgetId) { viewModel.observeBudgetDetail(budgetId) }
    val detail by detailFlow.collectAsState(initial = BudgetDetailUiState())
    val prefs by viewModel.preferences.collectAsState()
    val error by viewModel.error.collectAsState()

    val isEditMode = !editExpenseId.isNullOrBlank()
    val editingExpense = remember(detail.expenses, editExpenseId) {
        if (editExpenseId.isNullOrBlank()) null
        else detail.expenses.firstOrNull { it.id == editExpenseId }
    }
    var editHydrated by remember(editExpenseId) { mutableStateOf(false) }

    // Exclude REMOVED participants from new selections, but keep them visible if already on an edited expense
    val activeMembers = remember(detail.members, editingExpense) {
        detail.members.filter { m ->
            !m.isRemoved ||
                editingExpense?.paidByMemberId == m.id ||
                editingExpense?.splits?.any { it.memberId == m.id } == true
        }
    }
    val members = activeMembers
    val eventCategories = listOf("Accommodation", "Food", "Transportation", "Fuel", "Activities", "Shopping", "Tickets", "Miscellaneous")

    var expenseScope by remember { mutableStateOf(ExpenseScope.GROUP) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var paidByMember by remember { mutableStateOf<BudgetMember?>(null) }
    var splitMethod by remember { mutableStateOf(SplitMethod.EQUAL_SELECTED) }
    var headcountText by remember { mutableStateOf("") }

    val selectedMemberIds = remember { mutableStateListOf<String>() }
    val customAmountInputs = remember { mutableStateMapOf<String, String>() }
    val percentageInputs = remember { mutableStateMapOf<String, String>() }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.clearMessages() }
    LaunchedEffect(editingExpense, members, editHydrated) {
        if (isEditMode && !editHydrated && editingExpense != null && members.isNotEmpty()) {
            val fmtAmt: (Double) -> String = { v ->
                if (v % 1.0 == 0.0) v.toLong().toString()
                else String.format(java.util.Locale.US, "%.2f", v)
            }
            expenseScope = editingExpense.scope
            amountText = fmtAmt(editingExpense.amount)
            description = editingExpense.description
            selectedCategory = editingExpense.categoryName
            date = editingExpense.date
            paidByMember = members.firstOrNull { it.id == editingExpense.paidByMemberId } ?: members.firstOrNull { it.isCurrentUser }
            splitMethod = editingExpense.splitMethod
            selectedMemberIds.clear()
            selectedMemberIds.addAll(editingExpense.splits.map { it.memberId })
            customAmountInputs.clear()
            percentageInputs.clear()
            editingExpense.splits.forEach { s ->
                customAmountInputs[s.memberId] = fmtAmt(s.owedAmount)
                s.percentage?.let { pct -> percentageInputs[s.memberId] = fmtAmt(pct) }
            }
            headcountText = if (editingExpense.splits.isNotEmpty()) editingExpense.splits.size.toString() else ""
            editHydrated = true
        } else if (!isEditMode) {
            if (members.isNotEmpty() && members.none { it.id == paidByMember?.id }) {
                paidByMember = members.firstOrNull { it.isCurrentUser } ?: members.first()
            }
            if (selectedMemberIds.isEmpty() && members.isNotEmpty()) {
                selectedMemberIds.addAll(members.map { it.id })
            }
        }
    }

    val selectedMembers = members.filter { it.id in selectedMemberIds }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val previewResult = if (expenseScope == ExpenseScope.GROUP && amount > 0 && selectedMembers.isNotEmpty()) {
        SplitCalculator.calculateSplits(
            groupExpenseId = "preview",
            totalAmount = amount,
            payerMemberId = paidByMember?.id ?: "",
            method = splitMethod,
            selectedMembers = selectedMembers,
            customAmounts = customAmountInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
            percentages = percentageInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
            headcountOverride = headcountText.toIntOrNull()
        )
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(
            title = when {
                isEditMode && expenseScope == ExpenseScope.PERSONAL -> "Edit Personal Expense"
                isEditMode -> "Edit Shared Expense"
                expenseScope == ExpenseScope.PERSONAL -> "Add Personal Event Expense"
                else -> "Add Shared Group Expense"
            },
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Scope toggle: Personal Event Expense vs Shared Group Expense
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, FinscheAdaptiveColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(ExpenseScope.PERSONAL to "Personal", ExpenseScope.GROUP to "Shared Group").forEach { (scope, label) ->
                        val active = expenseScope == scope
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) (if (scope == ExpenseScope.PERSONAL) FinscheTeal else FinschePurplePrimary) else Color.Transparent)
                                .clickable {
                                    expenseScope = scope
                                    if (scope == ExpenseScope.PERSONAL) {
                                        paidByMember = members.firstOrNull { it.isCurrentUser } ?: paidByMember
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (active) FinscheWhite else FinscheAdaptiveColors.subText,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            if (expenseScope == ExpenseScope.PERSONAL) {
                Surface(color = FinscheTeal.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Tracked under YOUR personal event budget and synced once to your main expense ledger. Does NOT affect shared group splits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.heading,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = CurrencyFormatter.sanitizeDecimalInput(it); localError = null },
                label = { Text("Amount *") },
                prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold) },
                placeholder = { Text(if (expenseScope == ExpenseScope.PERSONAL) "400" else "3000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; localError = null },
                label = { Text(if (expenseScope == ExpenseScope.PERSONAL) "Description (e.g., Sweets) *" else "Description (e.g., Accommodation) *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Text("Category", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    eventCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FinscheAdaptiveColors.indigoSoft,
                                selectedLabelColor = FinscheAdaptiveColors.heading
                            )
                        )
                    }
                }
            }

            DatePickerField("Date", date) { date = it }

            if (expenseScope == ExpenseScope.GROUP) {
                Column {
                    Text("Paid By", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.forEach { m ->
                            FilterChip(
                                selected = paidByMember?.id == m.id,
                                onClick = { paidByMember = m },
                                label = { Text(if (m.isCurrentUser) "${m.displayName} (You)" else m.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinscheTeal.copy(alpha = 0.22f),
                                    selectedLabelColor = FinscheAdaptiveColors.heading
                                )
                            )
                        }
                    }
                }

                val payerBannerMember = paidByMember
                if (payerBannerMember != null && !payerBannerMember.isCurrentUser) {
                    Surface(color = FinscheAdaptiveColors.blueSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Since ${payerBannerMember.displayName} paid, your share is tracked as a payable liability — your available balance won't drop until settled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinscheAdaptiveColors.heading,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Column {
                    Text("Split Method", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SplitMethod.entries.forEach { m ->
                            FilterChip(
                                selected = splitMethod == m,
                                onClick = { splitMethod = m },
                                label = { Text(m.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinschePurplePrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = FinscheAdaptiveColors.heading
                                )
                            )
                        }
                    }
                }

                if (splitMethod == SplitMethod.BY_HEADCOUNT) {
                    OutlinedTextField(
                        value = headcountText,
                        onValueChange = { headcountText = it.filter { c -> c.isDigit() } },
                        label = { Text("Number of People Sharing") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column {
                    Text("Participants (${selectedMembers.size} of ${members.size} sharing)", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Spacer(Modifier.height(6.dp))
                    members.forEach { m ->
                        val checked = m.id in selectedMemberIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.6.dp, FinscheAdaptiveColors.cardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it && m.id !in selectedMemberIds) selectedMemberIds.add(m.id)
                                        else selectedMemberIds.remove(m.id)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = FinscheTeal)
                                )
                                Text(
                                    if (m.isCurrentUser) "${m.displayName} (You)" else m.displayName,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FinscheAdaptiveColors.heading
                                )
                                if (checked && splitMethod == SplitMethod.CUSTOM_AMOUNT) {
                                    OutlinedTextField(
                                        value = customAmountInputs[m.id] ?: "",
                                        onValueChange = { customAmountInputs[m.id] = CurrencyFormatter.sanitizeDecimalInput(it) },
                                        prefix = { Text(prefs.currencySymbol) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.width(110.dp)
                                    )
                                } else if (checked && splitMethod == SplitMethod.PERCENTAGE) {
                                    OutlinedTextField(
                                        value = percentageInputs[m.id] ?: "",
                                        onValueChange = { percentageInputs[m.id] = CurrencyFormatter.sanitizeDecimalInput(it) },
                                        suffix = { Text("%") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.width(96.dp)
                                    )
                                } else if (checked) {
                                    val splitAmt = previewResult?.getOrNull()?.firstOrNull { it.memberId == m.id }?.owedAmount
                                    splitAmt?.let {
                                        Text(
                                            CurrencyFormatter.format(it, prefs.currencySymbol),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = FinscheAdaptiveColors.tealText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                previewResult?.exceptionOrNull()?.let { ex ->
                    Text(ex.message ?: "", color = FinscheExpense, style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                (localError ?: error)?.let { err ->
                    Text(err, color = FinscheExpense, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                }
                PrimaryGradientButton(
                    text = when {
                        isEditMode -> "Save Changes"
                        expenseScope == ExpenseScope.PERSONAL -> "Save Personal Expense"
                        else -> "Save Shared Expense"
                    },
                    icon = Icons.Rounded.Check,
                    useTealGradient = true,
                    onClick = {
                        localError = null
                        val payer = paidByMember ?: members.firstOrNull { it.isCurrentUser }
                        when {
                            amount <= 0 -> localError = "Enter a valid expense amount"
                            description.isBlank() -> localError = "Enter a description"
                            payer == null -> localError = "Select who paid"
                            expenseScope == ExpenseScope.GROUP && selectedMembers.isEmpty() -> localError = "Select at least one participant"
                            editExpenseId != null -> viewModel.updateGroupExpense(
                                expenseId = editExpenseId,
                                paidByMember = payer,
                                categoryName = selectedCategory,
                                description = description,
                                amount = amount,
                                date = date,
                                splitMethod = splitMethod,
                                selectedMembers = if (expenseScope == ExpenseScope.PERSONAL) listOf(payer) else selectedMembers,
                                customAmounts = customAmountInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                                percentages = percentageInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                                headcountOverride = headcountText.toIntOrNull(),
                                expenseScope = expenseScope,
                                onSuccess = onBack
                            )
                            else -> viewModel.addGroupExpense(
                                budgetId = budgetId,
                                paidByMember = payer,
                                bankAccountIdForUserPayer = null, // uses unified available balance automatically
                                categoryName = selectedCategory,
                                description = description,
                                amount = amount,
                                date = date,
                                splitMethod = splitMethod,
                                selectedMembers = if (expenseScope == ExpenseScope.PERSONAL) listOf(payer) else selectedMembers,
                                customAmounts = customAmountInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                                percentages = percentageInputs.mapValues { it.value.toDoubleOrNull() ?: 0.0 },
                                headcountOverride = headcountText.toIntOrNull(),
                                expenseScope = expenseScope,
                                onSuccess = onBack
                            )
                        }
                    }
                )
            }
        }
    }
}
