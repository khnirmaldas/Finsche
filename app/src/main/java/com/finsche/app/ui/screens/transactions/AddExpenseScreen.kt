package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheBorder
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheIndigoSoft
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTextMuted
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.Category
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.ui.components.CategoryIconBadge
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    onOpenBankAccounts: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val allCategories by viewModel.categories.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val error by viewModel.error.collectAsState()

    val parentCategories = allCategories.filter { it.type == CategoryType.EXPENSE && it.parentId == null }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var selectedSubcategory by remember { mutableStateOf<Category?>(null) }
    val subcategories = allCategories.filter { it.parentId != null && it.parentId == selectedCategory?.id }

    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var notes by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) } // OFF by default
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var isCreditDebt by remember { mutableStateOf(false) }
    var counterparty by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) {
        viewModel.clearMessages()
    }
    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = (accounts.firstOrNull { it.isPrimary } ?: accounts.first()).id
        }
    }
    LaunchedEffect(parentCategories) {
        if (parentCategories.isNotEmpty() && parentCategories.none { it.id == selectedCategory?.id }) {
            selectedCategory = parentCategories.first()
        }
    }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(title = "Add Expense", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Amount
            Column {
                Text("Amount *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = CurrencyFormatter.sanitizeDecimalInput(it) },
                    prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold, color = FinscheNavy) },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Category picker + Add/Edit/Delete Custom Category
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        editingCategory = null
                        showCategoryDialog = true
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = FinscheNavy)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Category", color = FinscheNavy, fontWeight = FontWeight.SemiBold)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    parentCategories.forEach { cat ->
                        val active = cat.id == selectedCategory?.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) FinscheIndigoSoft else FinscheWhite,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) FinscheNavy else FinscheBorder),
                            modifier = Modifier.clickable {
                                selectedCategory = cat
                                selectedSubcategory = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(cat.name, categoryColorForName(cat.name), sizeDp = 24)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    cat.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = FinscheNavy
                                )
                                if (!cat.isSystem) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit category",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                editingCategory = cat
                                                showCategoryDialog = true
                                            },
                                        tint = FinscheTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Subcategories (e.g., Vehicle -> Petrol, Maintenance, Insurance, Other)
                if (subcategories.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${selectedCategory?.name} Subcategory",
                        style = MaterialTheme.typography.labelMedium,
                        color = FinscheTextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        subcategories.forEach { sub ->
                            FilterChip(
                                selected = selectedSubcategory?.id == sub.id,
                                onClick = {
                                    selectedSubcategory = if (selectedSubcategory?.id == sub.id) null else sub
                                },
                                label = { Text(sub.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinscheIndigoSoft,
                                    selectedLabelColor = FinscheNavy
                                )
                            )
                        }
                    }
                }
            }

            // Bank Account (auto-selects Primary)
            BankAccountPickerField(
                label = "Choose Bank *",
                accounts = accounts,
                selectedAccount = selectedAccount,
                onSelected = { selectedAccountId = it.id },
                onAddAccountClick = onOpenBankAccounts
            )

            // Date
            DatePickerField(label = "Date", date = date, onDateSelected = { date = it })

            // Credit / Debt tracking
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Credit / Debt Expense", style = MaterialTheme.typography.titleSmall, color = FinscheNavy)
                    Text("Track money lent or owed to someone", style = MaterialTheme.typography.bodySmall, color = FinscheTextSecondary)
                }
                Switch(
                    checked = isCreditDebt,
                    onCheckedChange = { isCreditDebt = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = FinscheWhite, checkedTrackColor = FinscheNavy)
                )
            }
            if (isCreditDebt) {
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text("Person / Lender Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Recurring toggle (OFF by default)
            RecurringToggleSection(
                enabled = isRecurring,
                onEnabledChange = { isRecurring = it },
                frequency = frequency,
                onFrequencyChange = { frequency = it },
                subtitle = "Repeat this expense automatically"
            )

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                placeholder = { Text("Dinner with friends") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
        }

        Surface(color = FinscheWhite, shadowElevation = 8.dp) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                (localError ?: error)?.let { err ->
                    Text(
                        err,
                        color = FinscheExpense,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                PrimaryGradientButton(
                    text = "Add Expense",
                    icon = Icons.Filled.Check,
                    onClick = {
                        localError = null
                        val amt = amountText.toDoubleOrNull()
                        when {
                            amt == null || amt <= 0 -> localError = "Enter a valid expense amount"
                            selectedCategory == null -> localError = "Select an expense category"
                            selectedAccount == null -> localError = "Add and select a bank account first"
                            else -> {
                                viewModel.addExpense(
                                    bankAccountId = selectedAccount.id,
                                    categoryId = selectedSubcategory?.id ?: selectedCategory!!.id,
                                    categoryName = selectedCategory!!.name,
                                    subcategoryName = selectedSubcategory?.name,
                                    amount = amt,
                                    date = date,
                                    notes = notes,
                                    isCreditDebt = isCreditDebt,
                                    counterparty = counterparty.takeIf { isCreditDebt },
                                    isRecurring = isRecurring,
                                    frequency = frequency,
                                    intervalDays = null,
                                    onSuccess = onBack
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    if (showCategoryDialog) {
        var catName by remember(editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(if (editingCategory == null) "New Expense Category" else "Edit Category") },
            text = {
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (catName.isNotBlank()) {
                        viewModel.saveCustomCategory(
                            id = editingCategory?.id,
                            name = catName,
                            type = CategoryType.EXPENSE
                        )
                        showCategoryDialog = false
                    }
                }) {
                    Text("Save", color = FinscheNavy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    editingCategory?.let { existing ->
                        IconButton(onClick = {
                            viewModel.deleteCustomCategory(existing.id)
                            if (selectedCategory?.id == existing.id) selectedCategory = parentCategories.firstOrNull()
                            showCategoryDialog = false
                        }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = FinscheExpense)
                        }
                    }
                    TextButton(onClick = { showCategoryDialog = false }) {
                        Text("Cancel", color = FinscheTextSecondary)
                    }
                }
            }
        )
    }
}
