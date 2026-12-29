package com.finsche.app.ui.screens.recurring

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.RecurringStatus
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.EmptyStateCard
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.screens.profile.ProfileViewModel

@Composable
fun RecurringScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit
) {
    val allRecurring by viewModel.recurring.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) } // 0=Expenses, 1=Income, 2=Savings
    var editingRule by remember { mutableStateOf<RecurringTransaction?>(null) }

    val targetType = when (activeTab) {
        0 -> TransactionType.EXPENSE
        1 -> TransactionType.INCOME
        else -> TransactionType.SAVING
    }
    val filtered = allRecurring.filter { it.type == targetType }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(
            title = "Recurring Transactions",
            onBack = onBack,
            actions = {
                IconButton(onClick = { viewModel.processDueRecurringNow() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Process Due", tint = FinscheAdaptiveColors.heading)
                }
            }
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, FinscheAdaptiveColors.cardBorder)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("Expenses", "Income", "Savings").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) FinschePurplePrimary else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) FinscheWhite else FinscheAdaptiveColors.subText,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        statusMsg?.let { msg ->
            Surface(
                color = FinscheAdaptiveColors.blueSoft,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            ) {
                Text(msg, color = FinscheAdaptiveColors.heading, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Repeat,
                        title = "No recurring ${targetType.label.lowercase()} rules",
                        subtitle = "Enable the Recurring toggle when adding an expense, income, or saving to automate repeat entries safely."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    FinscheCard(contentPadding = PaddingValues(14.dp)) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium, color = FinscheAdaptiveColors.heading)
                                    Text(
                                        "${rec.bankAccountName} · ${rec.frequency.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FinscheAdaptiveColors.subText
                                    )
                                    Text(
                                        "Next: ${DateUtils.formatDisplay(rec.nextOccurrence)} · Started ${DateUtils.formatShort(rec.startDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FinscheAdaptiveColors.mutedText
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        CurrencyFormatter.format(rec.amount, prefs.currencySymbol),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FinscheAdaptiveColors.heading
                                    )
                                    Surface(
                                        color = when (rec.status) {
                                            RecurringStatus.ACTIVE -> FinscheAdaptiveColors.tealSoft
                                            RecurringStatus.PAUSED -> FinscheAdaptiveColors.blueSoft
                                            RecurringStatus.STOPPED -> FinscheAdaptiveColors.expenseSoft
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            rec.status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (rec.status) {
                                                RecurringStatus.ACTIVE -> FinscheAdaptiveColors.tealText
                                                RecurringStatus.PAUSED -> FinscheAdaptiveColors.heading
                                                RecurringStatus.STOPPED -> FinscheAdaptiveColors.expenseText
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { editingRule = rec }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = FinscheAdaptiveColors.heading)
                                }
                                if (rec.status == RecurringStatus.ACTIVE) {
                                    IconButton(onClick = { viewModel.updateRecurringStatus(rec.id, RecurringStatus.PAUSED) }) {
                                        Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = FinscheAdaptiveColors.heading)
                                    }
                                } else if (rec.status == RecurringStatus.PAUSED) {
                                    IconButton(onClick = { viewModel.updateRecurringStatus(rec.id, RecurringStatus.ACTIVE) }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", tint = FinscheAdaptiveColors.tealText)
                                    }
                                }
                                if (rec.status != RecurringStatus.STOPPED) {
                                    IconButton(onClick = { viewModel.updateRecurringStatus(rec.id, RecurringStatus.STOPPED) }) {
                                        Icon(Icons.Filled.Stop, contentDescription = "Stop permanently", tint = FinscheAdaptiveColors.expenseText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRule?.let { rec ->
        var title by remember { mutableStateOf(rec.title) }
        var amountText by remember { mutableStateOf(rec.amount.toString()) }
        var frequency by remember { mutableStateOf(rec.frequency) }
        var notes by remember { mutableStateOf(rec.notes) }
        AlertDialog(
            onDismissRequest = { editingRule = null },
            title = { Text("Edit Recurring Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(RecurrenceFrequency.WEEKLY, RecurrenceFrequency.MONTHLY, RecurrenceFrequency.YEARLY).forEach { f ->
                            FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f.label) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: rec.amount
                    viewModel.updateRecurringDetails(rec.id, title, amt, frequency, rec.intervalDays, rec.nextOccurrence, rec.endDate, notes)
                    editingRule = null
                }) { Text("Save", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editingRule = null }) { Text("Cancel", color = FinscheAdaptiveColors.subText) } }
        )
    }
}
