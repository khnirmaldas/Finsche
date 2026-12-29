package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.BankAccount
import com.finsche.app.domain.model.RecurrenceFrequency
import java.time.LocalDate

@Composable
fun BankAccountPickerField(
    label: String,
    accounts: List<BankAccount>,
    selectedAccount: BankAccount?,
    onSelected: (BankAccount) -> Unit,
    onAddAccountClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (accounts.isEmpty()) onAddAccountClick() else expanded = true
                    },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, FinscheAdaptiveColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = FinscheAdaptiveColors.heading, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedAccount?.let {
                                if (it.isPrimary) "${it.bankName} – Primary" else it.bankName
                            } ?: if (accounts.isEmpty()) "Tap to add a bank account" else "Select bank account",
                            style = MaterialTheme.typography.titleSmall,
                            color = FinscheAdaptiveColors.heading
                        )
                        selectedAccount?.let {
                            Text(
                                it.displaySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = FinscheAdaptiveColors.mutedText
                            )
                        }
                    }
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = FinscheAdaptiveColors.subText)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                accounts.forEach { acc ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    if (acc.isPrimary) "${acc.bankName} (Primary)" else acc.bankName,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FinscheAdaptiveColors.heading
                                )
                                Text(acc.displaySubtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                            }
                        },
                        trailingIcon = {
                            if (acc.id == selectedAccount?.id) Icon(Icons.Filled.Check, contentDescription = null, tint = FinscheTeal)
                        },
                        onClick = {
                            onSelected(acc)
                            expanded = false
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("+ Add New Bank Account", color = FinscheAdaptiveColors.indigoAccent, fontWeight = FontWeight.Bold) },
                    onClick = {
                        expanded = false
                        onAddAccountClick()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
        Spacer(Modifier.height(6.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showPicker = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, FinscheAdaptiveColors.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = DateUtils.formatDisplay(date),
                    style = MaterialTheme.typography.bodyLarge,
                    color = FinscheAdaptiveColors.heading
                )
            }
        }
    }

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcEpochMillis(date))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onDateSelected(DateUtils.fromUtcEpochMillis(it))
                    }
                    showPicker = false
                }) {
                    Text("OK", color = FinscheTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel", color = FinscheAdaptiveColors.subText)
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringToggleSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    frequency: RecurrenceFrequency,
    onFrequencyChange: (RecurrenceFrequency) -> Unit,
    subtitle: String = "Repeat this transaction automatically"
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Recurring", style = MaterialTheme.typography.titleSmall, color = FinscheAdaptiveColors.heading)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = FinscheWhite,
                    checkedTrackColor = FinscheTeal,
                    uncheckedThumbColor = FinscheAdaptiveColors.subText,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = FinscheAdaptiveColors.cardBorder
                )
            )
        }
        if (enabled) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RecurrenceFrequency.entries.filter { it != RecurrenceFrequency.CUSTOM }.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { onFrequencyChange(freq) },
                        label = { Text(freq.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinscheAdaptiveColors.tealSoft,
                            selectedLabelColor = FinscheAdaptiveColors.heading,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = FinscheAdaptiveColors.subText
                        )
                    )
                }
            }
        }
    }
}
