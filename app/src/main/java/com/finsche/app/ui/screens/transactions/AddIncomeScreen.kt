package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheBackground
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheNavy
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddIncomeScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    onOpenBankAccounts: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val allCategories by viewModel.categories.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val error by viewModel.error.collectAsState()

    val incomeCategories = allCategories.filter { it.type == CategoryType.INCOME }
    var amountText by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("Salary") }
    var selectedAccountId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var notes by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) } // OFF by default
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.clearMessages()
    }
    LaunchedEffect(accounts) {
        if (accounts.isNotEmpty() && accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = (accounts.firstOrNull { it.isPrimary } ?: accounts.first()).id
        }
    }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(title = "Add Income", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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

            Column {
                Text("From (Who gave the amount) *", style = MaterialTheme.typography.labelLarge, color = FinscheNavy)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    incomeCategories.forEach { cat ->
                        FilterChip(
                            selected = source.equals(cat.name, ignoreCase = true),
                            onClick = { source = cat.name },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FinscheTealSoft,
                                selectedLabelColor = FinscheNavy
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Source / Sender") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            BankAccountPickerField(
                label = "Choose Bank *",
                accounts = accounts,
                selectedAccount = selectedAccount,
                onSelected = { selectedAccountId = it.id },
                onAddAccountClick = onOpenBankAccounts
            )

            DatePickerField(label = "Date", date = date, onDateSelected = { date = it })

            RecurringToggleSection(
                enabled = isRecurring,
                onEnabledChange = { isRecurring = it },
                frequency = frequency,
                onFrequencyChange = { frequency = it },
                subtitle = "Repeat this income automatically"
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                placeholder = { Text("Monthly salary") },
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
                    text = "Add Income",
                    useTealGradient = true,
                    icon = Icons.Filled.Check,
                    onClick = {
                        localError = null
                        val amt = amountText.toDoubleOrNull()
                        when {
                            amt == null || amt <= 0 -> localError = "Enter a valid income amount"
                            source.isBlank() -> localError = "Enter income source"
                            selectedAccount == null -> localError = "Add and select a bank account first"
                            else -> {
                                val matchedCat = incomeCategories.firstOrNull { it.name.equals(source, ignoreCase = true) }
                                viewModel.addIncome(
                                    bankAccountId = selectedAccount.id,
                                    categoryId = matchedCat?.id,
                                    source = source,
                                    amount = amt,
                                    date = date,
                                    notes = notes,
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
}
