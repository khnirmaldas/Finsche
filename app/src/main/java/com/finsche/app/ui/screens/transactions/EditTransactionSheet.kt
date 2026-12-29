package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.ConfirmDialog
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.screens.home.FinanceViewModel

/**
 * Reusable modal bottom sheet allowing users to edit (or delete) ANY transaction type:
 * Expense, Income, Saving, Transfer pair, or Settlement — keeping bank balances and linked
 * savings / transfers / group expenses atomically synchronized.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionSheet(
    transaction: FinscheTransaction,
    viewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val allCategories by viewModel.categories.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    val isTransfer = transaction.type == TransactionType.TRANSFER_OUT || transaction.type == TransactionType.TRANSFER_IN
    val isSettlement = transaction.type == TransactionType.SETTLEMENT_OUT || transaction.type == TransactionType.SETTLEMENT_IN

    val initialAmount = remember(transaction.id) {
        if (transaction.amount % 1.0 == 0.0) transaction.amount.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", transaction.amount)
    }

    var amountText by remember(transaction.id) { mutableStateOf(initialAmount) }
    var titleText by remember(transaction.id) { mutableStateOf(transaction.title) }
    var notesText by remember(transaction.id) { mutableStateOf(transaction.notes) }
    var selectedDate by remember(transaction.id) { mutableStateOf(transaction.date) }
    var selectedCategoryName by remember(transaction.id) { mutableStateOf(transaction.categoryName) }
    var selectedCategoryId by remember(transaction.id) { mutableStateOf(transaction.categoryId) }
    var selectedBankId by remember(transaction.id) { mutableStateOf(transaction.bankAccountId) }
    var isCreditDebt by remember(transaction.id) { mutableStateOf(transaction.isCreditDebt) }
    var counterparty by remember(transaction.id) { mutableStateOf(transaction.counterparty.orEmpty()) }

    // For transfers: track source & destination accounts
    var sourceAccountId by remember(transaction.id) { mutableStateOf(transaction.bankAccountId) }
    var destAccountId by remember(transaction.id) { mutableStateOf(transaction.bankAccountId) }
    LaunchedEffect(transaction.id, transaction.transferId) {
        val tid = transaction.transferId
        if (isTransfer && !tid.isNullOrBlank()) {
            val tr = viewModel.getTransferById(tid)
            if (tr != null) {
                sourceAccountId = tr.sourceAccountId
                destAccountId = tr.destinationAccountId
                notesText = tr.notes
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val matchingCategories = remember(allCategories, transaction.type) {
        val targetType = when (transaction.type) {
            TransactionType.EXPENSE -> CategoryType.EXPENSE
            TransactionType.INCOME -> CategoryType.INCOME
            TransactionType.SAVING -> CategoryType.SAVING
            else -> null
        }
        if (targetType == null) emptyList()
        else allCategories.filter { it.type == targetType && it.parentId == null }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LocalLiquidGlassTokens.current.strongFillTop,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Edit ${transaction.type.label}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading
                    )
                    Text(
                        text = "Changes update your bank balance automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FinscheExpense.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FinscheExpense)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                }
            }

            // Amount
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = CurrencyFormatter.sanitizeDecimalInput(it)
                    validationError = null
                },
                label = { Text("Amount (${prefs.currencySymbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isTransfer) {
                AccountDropdownField(
                    label = "From Account",
                    accounts = accounts,
                    selectedId = sourceAccountId,
                    onSelect = { sourceAccountId = it; validationError = null }
                )
                AccountDropdownField(
                    label = "To Account",
                    accounts = accounts,
                    selectedId = destAccountId,
                    onSelect = { destAccountId = it; validationError = null }
                )
            } else {
                // Title / Description
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it; validationError = null },
                    label = { Text(if (transaction.type == TransactionType.INCOME) "Source / Title" else "Title / Description") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Chips (when applicable)
                if (!isSettlement && matchingCategories.isNotEmpty()) {
                    Column {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelMedium,
                            color = FinscheAdaptiveColors.subText
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            matchingCategories.forEach { cat ->
                                val selected = selectedCategoryName.equals(cat.name, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategoryName = cat.name
                                        selectedCategoryId = cat.id
                                    },
                                    label = { Text(cat.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FinscheAdaptiveColors.violetSoft,
                                        selectedLabelColor = FinscheAdaptiveColors.heading
                                    )
                                )
                            }
                        }
                    }
                }

                // Bank Account Dropdown
                AccountDropdownField(
                    label = "Bank Account",
                    accounts = accounts,
                    selectedId = selectedBankId,
                    onSelect = { selectedBankId = it; validationError = null }
                )
            }

            // Date Picker Trigger
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, FinscheAdaptiveColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = FinscheAdaptiveColors.indigoAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Date", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                        Text(
                            DateUtils.formatDisplay(selectedDate),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = FinscheAdaptiveColors.subText)
                }
            }

            // Credit / Debt option for Expenses
            if (transaction.type == TransactionType.EXPENSE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Credit / Debt Expense", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                        Text("Tracked under Lent / Borrowed overview", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                    }
                    Switch(
                        checked = isCreditDebt,
                        onCheckedChange = { isCreditDebt = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = FinschePurplePrimary)
                    )
                }
                if (isCreditDebt) {
                    OutlinedTextField(
                        value = counterparty,
                        onValueChange = { counterparty = it },
                        label = { Text("Person / Lender (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Notes
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (Optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            validationError?.let { err ->
                Text(err, color = FinscheExpense, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))

            PrimaryGradientButton(
                text = "Save Changes",
                useTealGradient = transaction.type == TransactionType.INCOME,
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        validationError = "Enter a valid amount greater than zero"
                        return@PrimaryGradientButton
                    }
                    if (isTransfer) {
                        val tid = transaction.transferId
                        if (tid.isNullOrBlank()) {
                            validationError = "Transfer link missing; delete and recreate this transfer."
                            return@PrimaryGradientButton
                        }
                        if (sourceAccountId == destAccountId) {
                            validationError = "Source and destination accounts must differ"
                            return@PrimaryGradientButton
                        }
                        viewModel.updateTransfer(
                            transferId = tid,
                            sourceAccountId = sourceAccountId,
                            destinationAccountId = destAccountId,
                            amount = amount,
                            date = selectedDate,
                            notes = notesText,
                            onSuccess = onDismiss,
                            onFailure = { validationError = it }
                        )
                    } else {
                        if (selectedBankId.isBlank()) {
                            validationError = "Select a bank account"
                            return@PrimaryGradientButton
                        }
                        viewModel.updateTransaction(
                            transactionId = transaction.id,
                            title = titleText,
                            categoryId = selectedCategoryId,
                            categoryName = selectedCategoryName,
                            bankAccountId = selectedBankId,
                            amount = amount,
                            date = selectedDate,
                            notes = notesText,
                            isCreditDebt = isCreditDebt,
                            counterparty = counterparty.ifBlank { null },
                            onSuccess = onDismiss,
                            onFailure = { validationError = it }
                        )
                    }
                }
            )
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.toUtcEpochMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = DateUtils.fromUtcEpochMillis(it)
                    }
                    showDatePicker = false
                }) { Text("OK", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete Transaction?",
            message = "Deleting '${transaction.title}' will automatically reverse its effect on ${transaction.bankAccountName}.",
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteTransaction(transaction.id)
                showDeleteConfirm = false
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun AccountDropdownField(
    label: String,
    accounts: List<BankAccount>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = accounts.firstOrNull { it.id == selectedId }
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, FinscheAdaptiveColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = FinscheAdaptiveColors.indigoAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                    Text(
                        text = selected?.let { "${it.bankName} · ${it.displaySubtitle}" } ?: "Select account",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = FinscheAdaptiveColors.heading
                    )
                }
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = FinscheAdaptiveColors.subText)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            accounts.forEach { acc ->
                DropdownMenuItem(
                    text = { Text("${acc.bankName} · ${acc.displaySubtitle}") },
                    onClick = {
                        onSelect(acc.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
