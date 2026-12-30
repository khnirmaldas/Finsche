package com.finsche.app.ui.screens.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheTextMuted
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.AccountType
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.ui.components.ConfirmDialog
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.screens.home.FinanceViewModel
import com.finsche.app.ui.screens.home.TransactionRowCard
import com.finsche.app.ui.screens.transactions.EditTransactionSheet

@Composable
fun BankAccountsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val vmError by viewModel.error.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<BankAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<BankAccount?>(null) }
    var historyAccount by remember { mutableStateOf<BankAccount?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAccount = null
                    showForm = true
                },
                containerColor = FinscheAdaptiveColors.heading,
                contentColor = FinscheWhite
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Bank Account")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
        ) {
            FinscheSubTopBar(title = "Bank Accounts", onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(color = FinscheTealSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Finsche tracks manually entered opening balances and your recorded transactions. No external bank credentials are requested.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinscheAdaptiveColors.heading,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (accounts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AccountBalance,
                            title = "No bank accounts added",
                            subtitle = "Add your primary bank account so expenses, income, savings, and settlements stay accurate.",
                            actionLabel = "Add Account",
                            onAction = {
                                editingAccount = null
                                showForm = true
                            }
                        )
                    }
                } else {
                    items(accounts, key = { it.id }) { acc ->
                        FinscheCard(onClick = { historyAccount = acc }) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(FinscheAdaptiveColors.heading.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = FinscheAdaptiveColors.heading)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(acc.bankName, style = MaterialTheme.typography.titleMedium, color = FinscheAdaptiveColors.heading)
                                            if (acc.isPrimary) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(color = FinscheTealSoft, shape = RoundedCornerShape(8.dp)) {
                                                    Text(
                                                        "Primary",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = FinscheAdaptiveColors.tealText,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            "${acc.accountHolder} · ${acc.displaySubtitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FinscheTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.setPrimaryAccount(acc.id) }) {
                                        Icon(
                                            if (acc.isPrimary) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Set Primary",
                                            tint = if (acc.isPrimary) FinscheTeal else FinscheTextMuted
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Current Balance", style = MaterialTheme.typography.labelSmall, color = FinscheTextMuted)
                                        Text(
                                            CurrencyFormatter.format(acc.currentBalance, prefs.currencySymbol),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = FinscheAdaptiveColors.heading,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingAccount = acc
                                        showForm = true
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit account", tint = FinscheAdaptiveColors.heading)
                                    }
                                    IconButton(onClick = { deletingAccount = acc }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete account", tint = FinscheExpense)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        BankAccountFormDialog(
            existing = editingAccount,
            currencySymbol = prefs.currencySymbol,
            externalError = vmError,
            onDismiss = {
                viewModel.clearMessages()
                showForm = false
            },
            onSave = { bankName, holder, type, last4, opening, isPrimary ->
                viewModel.clearMessages()
                viewModel.saveBankAccount(
                    id = editingAccount?.id,
                    bankName = bankName,
                    accountHolder = holder,
                    accountType = type,
                    lastFourDigits = last4,
                    openingBalance = opening,
                    isPrimary = isPrimary,
                    onSuccess = { showForm = false }
                )
            }
        )
    }

    deletingAccount?.let { acc ->
        ConfirmDialog(
            title = "Remove ${acc.bankName}?",
            message = "If this account has transaction history, it will be safely archived instead of permanently deleted to preserve accounting integrity.",
            confirmText = "Remove",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteBankAccount(acc.id)
                deletingAccount = null
            },
            onDismiss = { deletingAccount = null }
        )
    }

    historyAccount?.let { acc ->
        val acctTxs by viewModel.transactionsForAccount(acc.id).collectAsState(initial = emptyList())
        var editingTx by remember { mutableStateOf<com.finsche.app.domain.model.FinscheTransaction?>(null) }
        AlertDialog(
            onDismissRequest = { historyAccount = null },
            title = { Text("${acc.bankName} History") },
            text = {
                if (acctTxs.isEmpty()) {
                    Text("No transactions recorded for this account yet.", color = FinscheTextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(acctTxs, key = { it.id }) { tx ->
                            TransactionRowCard(
                                tx = tx,
                                currencySymbol = prefs.currencySymbol,
                                onClick = { editingTx = tx }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyAccount = null }) {
                    Text("Close", color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold)
                }
            }
        )
        editingTx?.let { tx ->
            EditTransactionSheet(
                transaction = tx,
                viewModel = viewModel,
                onDismiss = { editingTx = null }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BankAccountFormDialog(
    existing: BankAccount?,
    currencySymbol: String,
    externalError: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, AccountType, String, Double, Boolean) -> Unit
) {
    var bankName by remember { mutableStateOf(existing?.bankName ?: "") }
    var holder by remember { mutableStateOf(existing?.accountHolder ?: "") }
    var type by remember { mutableStateOf(existing?.accountType ?: AccountType.SAVINGS) }
    var last4 by remember { mutableStateOf(existing?.lastFourDigits ?: "") }
    var openingText by remember { mutableStateOf(existing?.openingBalance?.toString() ?: "") }
    var isPrimary by remember { mutableStateOf(existing?.isPrimary ?: false) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Bank Account" else "Edit Bank Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("Bank Name (e.g., SBI, HDFC) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = holder,
                    onValueChange = { holder = it },
                    label = { Text("Account Holder *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = last4,
                    onValueChange = { last4 = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Last 4 Digits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = CurrencyFormatter.sanitizeDecimalInput(it, allowNegative = true) },
                    label = { Text("Opening Balance ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Set as Primary Account", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPrimary, onCheckedChange = { isPrimary = it })
                }
                (err ?: externalError)?.let { Text(it, color = FinscheExpense, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val bal = openingText.toDoubleOrNull() ?: 0.0
                if (bankName.isBlank() || holder.isBlank()) {
                    err = "Bank name and account holder are required"
                } else {
                    onSave(bankName, holder, type, last4, bal, isPrimary)
                }
            }) {
                Text("Save", color = FinscheAdaptiveColors.heading, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FinscheTextSecondary)
            }
        }
    )
}
