package com.finsche.app.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.FinscheCard
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.screens.home.FinanceViewModel

/**
 * Profile → "My Money": manages the unified Total Available Balance, Opening Balance,
 * transparent Balance Adjustments (without silently overwriting history), and Balance History.
 */
@Composable
fun MyMoneyScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit
) {
    val summary by viewModel.unifiedWalletSummary.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val allTxs by viewModel.transactions.collectAsState()

    var showAdjustDialog by remember { mutableStateOf(false) }
    var showOpeningDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        FinscheSubTopBar(title = "My Money", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Current Available Balance Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(listOf(FinschePurplePrimary, FinschePurpleVibrant, Color(0xFF4F46E5)))
                        )
                        .padding(22.dp)
                ) {
                    Column {
                        Text("Current Available Balance", color = FinscheWhite.copy(alpha = 0.85f), fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = CurrencyFormatter.format(summary.currentBalance, prefs.currencySymbol),
                            color = FinscheWhite,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { showAdjustDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2ED49A),
                                contentColor = Color(0xFF052016)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Adjust Balance", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Opening Balance & Adjustments cards
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FinscheCard(
                        modifier = Modifier.weight(1f),
                        onClick = { showOpeningDialog = true }
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Opening Balance", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit opening balance", tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(14.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                CurrencyFormatter.format(summary.openingBalance, prefs.currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FinscheAdaptiveColors.heading
                            )
                        }
                    }
                    FinscheCard(modifier = Modifier.weight(1f)) {
                        Column {
                            Text("Adjustments", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                CurrencyFormatter.format(summary.totalAdjustments, prefs.currencySymbol, showSign = true),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.totalAdjustments >= 0) FinscheAdaptiveColors.positiveText else FinscheAdaptiveColors.expenseText
                            )
                        }
                    }
                }
            }

            // Balance Adjustments History
            item {
                Text(
                    "Balance Adjustments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
            }

            if (summary.adjustments.isEmpty()) {
                item {
                    FinscheCard {
                        Text(
                            "No manual adjustments yet. Use 'Adjust Balance' to reconcile your real-world cash or bank total without altering past transactions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinscheAdaptiveColors.subText
                        )
                    }
                }
            } else {
                items(summary.adjustments, key = { it.id }) { adj ->
                    val isPlus = adj.type == TransactionType.SETTLEMENT_IN || adj.type == TransactionType.INCOME
                    FinscheCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(adj.notes.ifBlank { "Balance adjustment" }, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading)
                                Text(DateUtils.formatDisplay(adj.date), style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                            }
                            Text(
                                "${if (isPlus) "+" else "-"}${CurrencyFormatter.format(adj.amount, prefs.currencySymbol)}",
                                fontWeight = FontWeight.Bold,
                                color = if (isPlus) FinscheAdaptiveColors.positiveText else FinscheAdaptiveColors.expenseText
                            )
                        }
                    }
                }
            }

            // Recent Balance History (all money-affecting transactions)
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Balance History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
            }

            items(allTxs.take(15), key = { "hist_${it.id}" }) { tx ->
                val isPositive = tx.type == TransactionType.INCOME || tx.type == TransactionType.SETTLEMENT_IN || tx.type == TransactionType.TRANSFER_IN
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, FinscheAdaptiveColors.cardBorder.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = FinscheAdaptiveColors.heading)
                            Text("${DateUtils.formatRelative(tx.date)} · ${tx.type.label}", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                        }
                        Text(
                            "${if (isPositive) "+" else "-"}${CurrencyFormatter.format(tx.amount, prefs.currencySymbol)}",
                            fontWeight = FontWeight.Bold,
                            color = if (isPositive) FinscheAdaptiveColors.positiveText else FinscheAdaptiveColors.expenseText
                        )
                    }
                }
            }
        }
    }

    if (showAdjustDialog) {
        var newBalanceText by remember { mutableStateOf(summary.currentBalance.toLong().toString()) }
        var reasonText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAdjustDialog = false },
            title = { Text("Adjust Available Balance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Creates a transparent Balance Adjustment entry for the difference. Past transactions remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    OutlinedTextField(
                        value = newBalanceText,
                        onValueChange = { newBalanceText = CurrencyFormatter.sanitizeDecimalInput(it, allowNegative = true); err = null },
                        label = { Text("Actual Current Balance (${prefs.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Reason (e.g. Cash count / Bank sync)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = FinscheExpense, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = newBalanceText.toDoubleOrNull()
                    if (target == null) {
                        err = "Enter a valid number"
                        return@TextButton
                    }
                    viewModel.adjustUnifiedBalance(
                        targetNewBalance = target,
                        reason = reasonText,
                        onSuccess = { showAdjustDialog = false },
                        onFailure = { err = it }
                    )
                }) { Text("Save", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAdjustDialog = false }) { Text("Cancel") } }
        )
    }

    if (showOpeningDialog) {
        var openingText by remember { mutableStateOf(summary.openingBalance.toLong().toString()) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showOpeningDialog = false },
            title = { Text("Update Opening Balance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Adjusts your starting balance baseline while keeping all recorded transactions intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    OutlinedTextField(
                        value = openingText,
                        onValueChange = { openingText = CurrencyFormatter.sanitizeDecimalInput(it); err = null },
                        label = { Text("Opening Balance (${prefs.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    err?.let { Text(it, color = FinscheExpense, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = openingText.toDoubleOrNull()
                    if (amt == null || amt < 0.0) {
                        err = "Enter a non-negative amount"
                        return@TextButton
                    }
                    viewModel.setOpeningBalance(
                        amount = amt,
                        onDone = { showOpeningDialog = false },
                        onFailure = { err = it }
                    )
                }) { Text("Update", color = FinscheTeal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showOpeningDialog = false }) { Text("Cancel") } }
        )
    }
}
