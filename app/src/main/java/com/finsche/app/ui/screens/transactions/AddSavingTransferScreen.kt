package com.finsche.app.ui.screens.transactions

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheBlueSoft
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.Category
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSavingTransferScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    onOpenBankAccounts: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val allCategories by viewModel.categories.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val error by viewModel.error.collectAsState()

    val savingCategories = allCategories.filter { it.type == CategoryType.SAVING }
    var isTransferTab by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var amountText by remember { mutableStateOf("") }
    var sourceAccountId by remember { mutableStateOf("") }
    var destAccountId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var notes by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showAddCategory by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.clearMessages()
    }
    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && accounts.none { it.id == sourceAccountId }) {
            sourceAccountId = (accounts.firstOrNull { it.isPrimary } ?: accounts.first()).id
        }
        if (accounts.size > 1 && (accounts.none { it.id == destAccountId } || destAccountId == sourceAccountId)) {
            destAccountId = accounts.firstOrNull { it.id != sourceAccountId }?.id ?: ""
        }
    }
    LaunchedEffect(savingCategories) {
        if (savingCategories.isNotEmpty() && savingCategories.none { it.id == selectedCategory?.id }) {
            selectedCategory = savingCategories.first()
        }
    }

    val sourceAccount = accounts.firstOrNull { it.id == sourceAccountId }
    val destAccount = accounts.firstOrNull { it.id == destAccountId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(title = "Add Saving / Transfer", onBack = onBack)

        // Segmented toggle matching Finsche mockup
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            shape = RoundedCornerShape(24.dp),
            color = FinscheWhite,
            shadowElevation = 2.dp
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (!isTransferTab) FinscheTeal else FinscheWhite)
                        .clickable { isTransferTab = false; localError = null }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Saving",
                        color = if (!isTransferTab) FinscheWhite else FinscheTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isTransferTab) FinscheNavy else FinscheWhite)
                        .clickable { isTransferTab = true; localError = null }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Transfer",
                        color = if (isTransferTab) FinscheWhite else FinscheTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isTransferTab) {
                BankAccountPickerField(
                    label = "Choose Bank *",
                    accounts = accounts,
                    selectedAccount = sourceAccount,
                    onSelected = { sourceAccountId = it.id },
                    onAddAccountClick = onOpenBankAccounts
                )

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showAddCategory = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = FinscheNavy)
                            Spacer(Modifier.width(4.dp))
                            Text("Add New Category", color = FinscheNavy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savingCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory?.id == cat.id,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinscheTealSoft,
                                    selectedLabelColor = FinscheNavy
                                )
                            )
                        }
                    }
                }

                Column {
                    Text("Amount *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = CurrencyFormatter.sanitizeDecimalInput(it) },
                        prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold, color = FinscheNavy) },
                        placeholder = { Text("5500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                RecurringToggleSection(
                    enabled = isRecurring,
                    onEnabledChange = { isRecurring = it },
                    frequency = frequency,
                    onFrequencyChange = { frequency = it },
                    subtitle = "Repeat this saving contribution automatically"
                )

                DatePickerField(label = "Start Date", date = date, onDateSelected = { date = it })

                Surface(color = FinscheTealSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Savings are recorded separately from ordinary expenses so the same money is never counted twice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheNavy,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                BankAccountPickerField(
                    label = "Source Bank Account *",
                    accounts = accounts,
                    selectedAccount = sourceAccount,
                    onSelected = { sourceAccountId = it.id },
                    onAddAccountClick = onOpenBankAccounts
                )

                BankAccountPickerField(
                    label = "Destination Bank Account *",
                    accounts = accounts,
                    selectedAccount = destAccount,
                    onSelected = { destAccountId = it.id },
                    onAddAccountClick = onOpenBankAccounts
                )

                Column {
                    Text("Transfer Amount *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy)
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

                DatePickerField(label = "Date", date = date, onDateSelected = { date = it })

                Surface(color = FinscheBlueSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = FinscheNavy)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Transfers move funds between your accounts without counting as income or expense.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinscheNavy
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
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
                    text = if (isTransferTab) "Transfer Funds" else "Add Saving",
                    icon = Icons.Filled.Check,
                    onClick = {
                        localError = null
                        val amt = amountText.toDoubleOrNull()
                        if (!isTransferTab) {
                            when {
                                amt == null || amt <= 0 -> localError = "Enter a valid saving amount"
                                sourceAccount == null -> localError = "Add and select a bank account first"
                                selectedCategory == null -> localError = "Select a saving category"
                                else -> viewModel.addSaving(
                                    bankAccountId = sourceAccount.id,
                                    categoryId = selectedCategory!!.id,
                                    categoryName = selectedCategory!!.name,
                                    amount = amt,
                                    date = date,
                                    notes = notes,
                                    isRecurring = isRecurring,
                                    frequency = frequency,
                                    intervalDays = null,
                                    onSuccess = onBack
                                )
                            }
                        } else {
                            when {
                                amt == null || amt <= 0 -> localError = "Enter a valid transfer amount"
                                sourceAccount == null || destAccount == null -> localError = "Add at least two bank accounts to transfer"
                                sourceAccount.id == destAccount.id -> localError = "Source and destination accounts must be different"
                                else -> viewModel.addTransfer(
                                    sourceAccountId = sourceAccount.id,
                                    destinationAccountId = destAccount.id,
                                    amount = amt,
                                    date = date,
                                    notes = notes,
                                    onSuccess = onBack
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    if (showAddCategory) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("New Saving Category") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Category Name (e.g., PPF, Gold)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.saveCustomCategory(name = newName, type = CategoryType.SAVING)
                        showAddCategory = false
                    }
                }) {
                    Text("Add", color = FinscheNavy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategory = false }) {
                    Text("Cancel", color = FinscheTextSecondary)
                }
            }
        )
    }
}
