package com.finsche.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.ui.components.glass.GlassButton
import com.finsche.app.ui.components.glass.GlassButtonStyle
import com.finsche.app.ui.components.glass.GlassDialog
import com.finsche.app.ui.components.glass.GlassTextField
import com.finsche.app.ui.screens.transactions.DatePickerField
import java.time.LocalDate
import java.util.Locale

private fun formatInputAmount(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)
}

/**
 * Unified, Liquid Glass payment recording dialog for both:
 * - Personal Lent / Borrowed repayments
 * - Split Expense payments (individual expense or person-level FIFO)
 *
 * Enforces `0 < amount <= remainingAmount + 0.01`, captures payment date and optional note,
 * and shows Original / Already Paid / Remaining clearly.
 */
@Composable
fun EnhancedPaymentRecordDialog(
    title: String,
    personName: String,
    subtitle: String? = null,
    originalAmount: Double,
    alreadyPaidAmount: Double,
    remainingAmount: Double,
    currencySymbol: String,
    isReceiving: Boolean,
    confirmLabel: String = if (isReceiving) "Confirm Received" else "Confirm Payment",
    helperNote: String = "Payments update your balance immediately without counting as income or expense.",
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, paymentDate: LocalDate, description: String, onError: (String) -> Unit) -> Unit
) {
    val accent = if (isReceiving) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.orangeText
    val softBg = if (isReceiving) FinscheAdaptiveColors.positiveSoft else FinscheAdaptiveColors.expenseSoft

    var amountText by remember(remainingAmount) { mutableStateOf(formatInputAmount(remainingAmount)) }
    var paymentDate by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(softBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isReceiving) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FinscheAdaptiveColors.heading
                    )
                    Text(
                        text = if (!subtitle.isNullOrBlank()) "$personName · $subtitle" else personName,
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Original / Already Paid / Remaining Summary Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FinscheAdaptiveColors.lavenderChip.copy(alpha = 0.72f),
                    border = BorderStroke(0.7.dp, FinscheAdaptiveColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PaymentStatColumn("Original", CurrencyFormatter.format(originalAmount, currencySymbol), FinscheAdaptiveColors.heading)
                        PaymentStatColumn("Already Paid", CurrencyFormatter.format(alreadyPaidAmount, currencySymbol), FinscheAdaptiveColors.tealText)
                        PaymentStatColumn("Remaining", CurrencyFormatter.format(remainingAmount, currencySymbol), accent)
                    }
                }

                // Amount Input + Quick-fill chips
                GlassTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = CurrencyFormatter.sanitizeDecimalInput(it)
                        errorMsg = null
                    },
                    label = { Text("Payment Amount ($currencySymbol)") },
                    placeholder = { Text("0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorMsg != null
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickFillChip(
                        label = "Full (${CurrencyFormatter.format(remainingAmount, currencySymbol)})",
                        selected = amountText.toDoubleOrNull()?.let { kotlin.math.abs(it - remainingAmount) < 0.01 } == true,
                        onClick = {
                            amountText = formatInputAmount(remainingAmount)
                            errorMsg = null
                        }
                    )
                    if (remainingAmount >= 2.0) {
                        val half = ((remainingAmount / 2.0) * 100.0).toLong() / 100.0
                        QuickFillChip(
                            label = "50% (${CurrencyFormatter.format(half, currencySymbol)})",
                            selected = amountText.toDoubleOrNull()?.let { kotlin.math.abs(it - half) < 0.01 } == true,
                            onClick = {
                                amountText = formatInputAmount(half)
                                errorMsg = null
                            }
                        )
                    }
                }

                // Payment Date
                DatePickerField(
                    label = "Payment Date",
                    date = paymentDate,
                    onDateSelected = { paymentDate = it }
                )

                // Optional Description
                GlassTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("e.g. UPI transfer, cash settled") },
                    singleLine = false
                )

                errorMsg?.let {
                    Text(it, color = FinscheExpense, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }

                HorizontalDivider(color = FinscheAdaptiveColors.cardBorder)
                Text(
                    text = helperNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = FinscheAdaptiveColors.mutedText
                )
            }
        },
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = FinscheAdaptiveColors.subText)
                }
                Box(modifier = Modifier.width(164.dp)) {
                    GlassButton(
                        text = confirmLabel,
                        icon = Icons.Rounded.Check,
                        height = 44.dp,
                        style = if (isReceiving) GlassButtonStyle.Teal else GlassButtonStyle.Primary,
                        onClick = {
                            val amt = amountText.toDoubleOrNull()
                            when {
                                amt == null || amt <= 0.0 -> errorMsg = "Enter a valid amount greater than 0."
                                amt > remainingAmount + 0.01 -> errorMsg = "Amount cannot exceed ${CurrencyFormatter.format(remainingAmount, currencySymbol)}."
                                else -> onConfirm(amt, paymentDate, note.trim()) { err -> errorMsg = err }
                            }
                        }
                    )
                }
            }
        },
        dismissButton = {}
    )
}

@Composable
private fun PaymentStatColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, fontSize = 10.sp, color = FinscheAdaptiveColors.mutedText)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun QuickFillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) FinscheTeal.copy(alpha = 0.18f) else FinscheAdaptiveColors.lavenderChip,
        border = BorderStroke(0.8.dp, if (selected) FinscheTeal else FinscheAdaptiveColors.cardBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) FinscheAdaptiveColors.tealText else FinscheAdaptiveColors.heading,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
