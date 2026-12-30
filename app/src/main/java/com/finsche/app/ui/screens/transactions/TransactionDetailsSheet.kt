package com.finsche.app.ui.screens.transactions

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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.FinscheDarkTextMuted
import com.finsche.app.core.theme.FinscheDarkTextPrimary
import com.finsche.app.core.theme.FinscheDarkTextSecondary
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinscheExpenseDark
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheRoyalIndigo
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealDark
import com.finsche.app.core.theme.FinscheTextPrimary
import com.finsche.app.core.theme.FinscheTextSecondary
import com.finsche.app.core.theme.FinscheWarning
import com.finsche.app.core.theme.FinscheWarningDark
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.ParticipantLedgerRow
import com.finsche.app.domain.model.RecurringTransaction
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.categoryIconForName
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.util.Locale

internal object TxDarkColors {
    val Background: Color
        @Composable get() = Color.Transparent
    val SheetBackground: Color
        @Composable get() = LocalLiquidGlassTokens.current.strongFillTop
    val Card: Color
        @Composable get() = LocalLiquidGlassTokens.current.mediumFillTop
    val Secondary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF22242A) else Color(0xA6EAF0FB)
    val Purple = Color(0xFFA855F7)
    val PurpleStart = Color(0xFFA855F7)
    val PurpleEnd = Color(0xFFEC4899)
    val OnAccent = Color(0xFFFFFFFF)
    val Green: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF62E6B5) else FinscheTealDark
    val GreenDark = FinscheTealDark
    val Coral: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFFB7185) else FinscheExpense
    val Amber: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFF6CB62) else FinscheWarning
    val Orange: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFFFAD42) else FinscheWarning
    val Cyan: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF38D9D6) else Color(0xFF0E9F9C)
    val Violet: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFA855F7) else FinschePurplePrimary
    val TextPrimary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextPrimary else FinscheTextPrimary
    val TextSecondary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextSecondary else FinscheTextSecondary
    val Border: Color
        @Composable get() = LocalLiquidGlassTokens.current.borderSubtle
}

@Composable
internal fun statusColor(status: LendOweStatus): Color = when (status) {
    LendOweStatus.PENDING -> TxDarkColors.Amber
    LendOweStatus.PARTIALLY_PAID -> TxDarkColors.Purple
    LendOweStatus.SETTLED -> TxDarkColors.Green
}

@Composable
internal fun StatusBadgePill(status: LendOweStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = status.label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Read-only details bottom sheet for standard Expense, Income, Savings, Transfer, and Settlement rows.
 * Includes a three-dot More menu with Edit Transaction & Delete Transaction (with impact warning).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailsSheet(
    transaction: FinscheTransaction,
    matchingLendOweItem: LendOweItem?,
    recurringRule: RecurringTransaction?,
    viewModel: FinanceViewModel,
    onEdit: (FinscheTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var repayTarget by remember { mutableStateOf<ParticipantLedgerRow?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isIncome = transaction.type == TransactionType.INCOME || transaction.type == TransactionType.SETTLEMENT_IN
    val isSaving = transaction.type == TransactionType.SAVING
    val isExpense = transaction.type == TransactionType.EXPENSE || transaction.type == TransactionType.SETTLEMENT_OUT
    val amountColor = when {
        isIncome -> TxDarkColors.Green
        isSaving -> TxDarkColors.Violet
        isExpense -> TxDarkColors.Coral
        else -> TxDarkColors.Violet
    }
    val prefix = when {
        isIncome -> "+"
        isExpense -> "-"
        else -> ""
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TxDarkColors.SheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(TxDarkColors.Border)
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with three-dot More menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val catTint = categoryColorForName(transaction.categoryName)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(catTint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIconForName(transaction.subcategoryName ?: transaction.categoryName),
                        contentDescription = transaction.categoryName,
                        tint = catTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.type.label,
                        color = TxDarkColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = transaction.title,
                        color = TxDarkColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = TxDarkColors.TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = TxDarkColors.Secondary
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Transaction", color = TxDarkColors.TextPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = TxDarkColors.Violet) },
                            onClick = {
                                showMenu = false
                                onDismiss()
                                onEdit(transaction)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Transaction", color = TxDarkColors.Coral) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = TxDarkColors.Coral) },
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }

            // Hero Amount Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TxDarkColors.Secondary,
                border = BorderStroke(1.dp, TxDarkColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when {
                            matchingLendOweItem?.kind == LendOweKind.SHARED_EXPENSE -> "Total Purchase Amount"
                            isIncome -> "Amount Received"
                            isSaving -> "Amount Saved"
                            else -> "Expense Amount"
                        },
                        color = TxDarkColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$prefix${CurrencyFormatter.format(transaction.amount, prefs.currencySymbol)}",
                        color = amountColor,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (matchingLendOweItem != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadgePill(matchingLendOweItem.status)
                            if (matchingLendOweItem.kind == LendOweKind.SHARED_EXPENSE) {
                                Text(
                                    text = "Your share ${CurrencyFormatter.format(matchingLendOweItem.userShare, prefs.currencySymbol)}",
                                    color = TxDarkColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TxDarkColors.Secondary,
                border = BorderStroke(1.dp, TxDarkColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val categoryLabel = if (!transaction.subcategoryName.isNullOrBlank()) {
                        "${transaction.categoryName} — ${transaction.subcategoryName}"
                    } else {
                        transaction.categoryName
                    }
                    DetailInfoRow(icon = categoryIconForName(transaction.categoryName), label = "Category", value = categoryLabel)
                    DetailInfoRow(icon = Icons.Rounded.CalendarMonth, label = "Date", value = DateUtils.formatDisplay(transaction.date))
                    if (!transaction.counterparty.isNullOrBlank()) {
                        DetailInfoRow(icon = Icons.Rounded.Person, label = "Person / Counterparty", value = transaction.counterparty)
                    }
                    if (transaction.type == TransactionType.EXPENSE) {
                        DetailInfoRow(
                            icon = if (matchingLendOweItem != null) Icons.Rounded.Group else Icons.Rounded.Person,
                            label = "Who was it for?",
                            value = when {
                                matchingLendOweItem == null -> "You Only"
                                matchingLendOweItem.kind == LendOweKind.DIRECT_LENT -> "Lent to ${matchingLendOweItem.primaryPersonName}"
                                else -> "Split with ${matchingLendOweItem.participants.count { !it.isCurrentUser }} friend(s)"
                            }
                        )
                    }
                    if (transaction.notes.isNotBlank()) {
                        DetailInfoRow(icon = Icons.AutoMirrored.Rounded.Notes, label = "Description", value = transaction.notes)
                    }
                    if (recurringRule != null || !transaction.recurringId.isNullOrBlank()) {
                        val recValue = if (recurringRule != null) {
                            buildString {
                                append(recurringRule.frequency.label)
                                append(" · ")
                                append(recurringRule.status.label)
                                recurringRule.endDate?.let { append(" · Ends ${DateUtils.formatDisplay(it)}") }
                            }
                        } else {
                            "Recurring transaction"
                        }
                        DetailInfoRow(icon = Icons.Rounded.Repeat, label = "Recurring Schedule", value = recValue)
                    }
                }
            }

            // Shared Expense Participant Ledger Table (when linked to a split/lend record)
            if (matchingLendOweItem != null && matchingLendOweItem.participants.isNotEmpty()) {
                ParticipantSplitTableSection(
                    item = matchingLendOweItem,
                    currencySymbol = prefs.currencySymbol,
                    onRecordRepayment = { row -> repayTarget = row }
                )
            }
        }
    }

    repayTarget?.let { row ->
        RepaymentAmountDialog(
            title = if (matchingLendOweItem?.kind == LendOweKind.DIRECT_OWE) "Record Repayment Paid" else "Record Repayment Received",
            subtitle = "${row.member.displayName} · Outstanding: ${CurrencyFormatter.format(row.outstanding, prefs.currencySymbol)}",
            defaultAmount = row.outstanding,
            currencySymbol = prefs.currencySymbol,
            isReceive = matchingLendOweItem?.kind != LendOweKind.DIRECT_OWE,
            onConfirm = { amt, notes, onErr ->
                val item = matchingLendOweItem ?: return@RepaymentAmountDialog
                viewModel.recordLendOweRepayment(
                    item = item,
                    participant = row.member,
                    amount = amt,
                    maxAllowed = row.outstanding,
                    notes = notes,
                    onSuccess = { repayTarget = null },
                    onFailure = onErr
                )
            },
            onDismiss = { repayTarget = null }
        )
    }

    if (showDeleteConfirm) {
        DeleteImpactConfirmDialog(
            title = "Delete Transaction?",
            message = "Are you sure you want to delete \"${transaction.title}\"? This may affect your available balance, personal spending totals, participant outstanding balances, and lending/borrowing records.",
            onConfirm = {
                viewModel.deleteTransaction(transaction.id)
                showDeleteConfirm = false
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/**
 * Read-only details bottom sheet dedicated to Lend / Owe items (Direct Lent, Borrowing, Shared Expense).
 * Supports per-participant partial/full repayments, full repayment history, and three-dot Edit / Delete.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LendOweDetailsSheet(
    item: LendOweItem,
    viewModel: FinanceViewModel,
    onEdit: ((LendOweItem) -> Unit)?,
    onDismiss: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var repayTarget by remember { mutableStateOf<ParticipantLedgerRow?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isOwe = item.kind == LendOweKind.DIRECT_OWE
    val accent = if (isOwe) TxDarkColors.Coral else TxDarkColors.Green
    val icon = when (item.kind) {
        LendOweKind.DIRECT_LENT -> Icons.Rounded.ArrowUpward
        LendOweKind.DIRECT_OWE -> Icons.Rounded.ArrowDownward
        LendOweKind.SHARED_EXPENSE -> Icons.Rounded.Group
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TxDarkColors.SheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(TxDarkColors.Border)
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with three-dot More menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (item.kind) {
                            LendOweKind.DIRECT_LENT -> "Direct Lending"
                            LendOweKind.DIRECT_OWE -> "Money Borrowed"
                            LendOweKind.SHARED_EXPENSE -> "Shared Expense"
                        },
                        color = TxDarkColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = item.title,
                        color = TxDarkColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = TxDarkColors.TextSecondary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = TxDarkColors.Secondary
                    ) {
                        if (onEdit != null) {
                            DropdownMenuItem(
                                text = { Text("Edit Transaction", color = TxDarkColors.TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = TxDarkColors.Violet) },
                                onClick = {
                                    showMenu = false
                                    onDismiss()
                                    onEdit(item)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete Transaction", color = TxDarkColors.Coral) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = TxDarkColors.Coral) },
                            onClick = {
                                showMenu = false
                                showDeleteConfirm = true
                            }
                        )
                    }
                }
            }

            // Summary metrics card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TxDarkColors.Secondary,
                border = BorderStroke(1.dp, TxDarkColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isOwe) "Outstanding to Pay" else "Outstanding to Receive",
                                color = TxDarkColors.TextSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = CurrencyFormatter.format(item.outstandingAmount, prefs.currencySymbol),
                                color = if (item.status == LendOweStatus.SETTLED) TxDarkColors.Green else accent,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        StatusBadgePill(item.status)
                    }
                    HorizontalDivider(color = TxDarkColors.Border)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricColumn(
                            label = if (item.kind == LendOweKind.SHARED_EXPENSE) "Total Expense" else "Original",
                            value = CurrencyFormatter.format(item.totalAmount, prefs.currencySymbol),
                            color = TxDarkColors.TextPrimary
                        )
                        if (item.kind == LendOweKind.SHARED_EXPENSE) {
                            MetricColumn(
                                label = "Your Share",
                                value = CurrencyFormatter.format(item.userShare, prefs.currencySymbol),
                                color = TxDarkColors.Violet
                            )
                        }
                        MetricColumn(
                            label = "Repaid",
                            value = CurrencyFormatter.format(item.totalRepaid, prefs.currencySymbol),
                            color = TxDarkColors.Green
                        )
                        MetricColumn(
                            label = "Date",
                            value = DateUtils.formatShort(item.date),
                            color = TxDarkColors.TextSecondary
                        )
                        item.dueDate?.let { due ->
                            MetricColumn(
                                label = "Due",
                                value = DateUtils.formatShort(due),
                                color = if (item.status != LendOweStatus.SETTLED && due.isBefore(java.time.LocalDate.now())) {
                                    TxDarkColors.Coral
                                } else TxDarkColors.Violet
                            )
                        }
                    }
                }
            }

            // Participant split breakdown table (with per-participant Record Repayment actions)
            if (item.participants.isNotEmpty()) {
                ParticipantSplitTableSection(
                    item = item,
                    currencySymbol = prefs.currencySymbol,
                    onRecordRepayment = { row -> repayTarget = row }
                )
            }

            // Quick single-tap repayment CTA for direct lent/owe when pending
            val singleActionRow = item.participants.firstOrNull { row ->
                if (isOwe) row.isCurrentUser && row.outstanding >= 0.01
                else !row.isCurrentUser && row.outstanding >= 0.01
            }
            if (item.kind != LendOweKind.SHARED_EXPENSE && singleActionRow != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(TxDarkColors.PurpleStart, TxDarkColors.PurpleEnd)))
                        .clickable { repayTarget = singleActionRow },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isOwe) "Record Payment" else "Record Repayment Received",
                        color = TxDarkColors.OnAccent,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Repayment history
            if (item.repayments.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TxDarkColors.Secondary,
                    border = BorderStroke(1.dp, TxDarkColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Repayment History",
                            color = TxDarkColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        item.repayments.sortedByDescending { it.date }.forEach { rep ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = TxDarkColors.Green,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isOwe) "Paid to ${rep.toMemberName}" else "From ${rep.fromMemberName}",
                                        color = TxDarkColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = DateUtils.formatDisplay(rep.date),
                                        color = TxDarkColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.format(rep.amount, prefs.currencySymbol),
                                    color = TxDarkColors.Green,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    repayTarget?.let { row ->
        RepaymentAmountDialog(
            title = if (isOwe) "Record Repayment Paid" else "Record Repayment Received",
            subtitle = "${if (isOwe) item.primaryPersonName else row.member.displayName} · Outstanding: ${CurrencyFormatter.format(row.outstanding, prefs.currencySymbol)}",
            defaultAmount = row.outstanding,
            currencySymbol = prefs.currencySymbol,
            isReceive = !isOwe,
            onConfirm = { amt, notes, onErr ->
                val targetParticipant = if (isOwe) {
                    item.counterpartyMember
                        ?: item.participants.firstOrNull { !it.isCurrentUser }?.member
                        ?: return@RepaymentAmountDialog
                } else {
                    row.member
                }
                viewModel.recordLendOweRepayment(
                    item = item,
                    participant = targetParticipant,
                    amount = amt,
                    maxAllowed = row.outstanding,
                    notes = notes,
                    onSuccess = {
                        repayTarget = null
                        onDismiss()
                    },
                    onFailure = onErr
                )
            },
            onDismiss = { repayTarget = null }
        )
    }

    if (showDeleteConfirm) {
        DeleteImpactConfirmDialog(
            title = "Delete Record?",
            message = "Are you sure you want to delete \"${item.title}\"? This may affect your available balance, personal spending totals, participant outstanding balances, and lending/borrowing records.",
            onConfirm = {
                viewModel.deleteGroupExpense(item.groupExpenseId) {
                    showDeleteConfirm = false
                    onDismiss()
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun ParticipantSplitTableSection(
    item: LendOweItem,
    currencySymbol: String,
    onRecordRepayment: (ParticipantLedgerRow) -> Unit
) {
    val isOwe = item.kind == LendOweKind.DIRECT_OWE
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TxDarkColors.Secondary,
        border = BorderStroke(1.dp, TxDarkColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Participant Breakdown",
                    color = TxDarkColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.kind == LendOweKind.SHARED_EXPENSE) {
                    Text(
                        text = "Receivable ${CurrencyFormatter.format(item.outstandingAmount, currencySymbol)}",
                        color = TxDarkColors.Green,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TxDarkColors.Card, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Participant", color = TxDarkColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.4f))
                Text("Share", color = TxDarkColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                Text("Repaid", color = TxDarkColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                Text("Due", color = TxDarkColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
            }

            item.participants.forEach { row ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (row.isCurrentUser) "You" else row.member.displayName,
                            color = TxDarkColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = if (row.isCurrentUser) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.4f)
                        )
                        Text(
                            text = CurrencyFormatter.format(row.share, currencySymbol),
                            color = TxDarkColors.TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = CurrencyFormatter.format(row.repaid, currencySymbol),
                            color = TxDarkColors.Green,
                            fontSize = 12.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = CurrencyFormatter.format(row.outstanding, currencySymbol),
                            color = if (row.outstanding >= 0.01) (if (isOwe) TxDarkColors.Coral else TxDarkColors.Amber) else TxDarkColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (row.outstanding >= 0.01) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    if (!row.isCurrentUser && !isOwe && row.outstanding >= 0.01 && item.kind == LendOweKind.SHARED_EXPENSE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TxDarkColors.Purple.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, TxDarkColors.Purple),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRecordRepayment(row) }
                            ) {
                                Text(
                                    text = "Record Received",
                                    color = TxDarkColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TxDarkColors.Violet,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TxDarkColors.TextSecondary, fontSize = 11.sp)
            Text(value, color = TxDarkColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String, color: Color) {
    Column {
        Text(label, color = TxDarkColors.TextSecondary, fontSize = 10.5.sp)
        Text(value, color = color, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RepaymentAmountDialog(
    title: String,
    subtitle: String,
    defaultAmount: Double,
    currencySymbol: String,
    isReceive: Boolean,
    onConfirm: (Double, String, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (defaultAmount % 1.0 == 0.0) defaultAmount.toLong().toString()
            else String.format(Locale.US, "%.2f", defaultAmount)
        )
    }
    var notes by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TxDarkColors.SheetBackground,
        titleContentColor = TxDarkColors.TextPrimary,
        textContentColor = TxDarkColors.TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, color = if (isReceive) TxDarkColors.Green else TxDarkColors.Coral, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Repayments update your available balance directly and are never counted as income.",
                    color = TxDarkColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = CurrencyFormatter.sanitizeDecimalInput(it); err = null },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TxDarkColors.Secondary,
                        unfocusedContainerColor = TxDarkColors.Secondary,
                        focusedBorderColor = TxDarkColors.Purple,
                        unfocusedBorderColor = TxDarkColors.Border,
                        focusedTextColor = TxDarkColors.TextPrimary,
                        unfocusedTextColor = TxDarkColors.TextPrimary,
                        focusedLabelColor = TxDarkColors.Purple,
                        unfocusedLabelColor = TxDarkColors.TextSecondary,
                        cursorColor = TxDarkColors.Purple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TxDarkColors.Secondary,
                        unfocusedContainerColor = TxDarkColors.Secondary,
                        focusedBorderColor = TxDarkColors.Purple,
                        unfocusedBorderColor = TxDarkColors.Border,
                        focusedTextColor = TxDarkColors.TextPrimary,
                        unfocusedTextColor = TxDarkColors.TextPrimary,
                        focusedLabelColor = TxDarkColors.Purple,
                        unfocusedLabelColor = TxDarkColors.TextSecondary,
                        cursorColor = TxDarkColors.Purple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = TxDarkColors.Coral, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = "Enter a valid amount greater than zero"
                        return@Button
                    }
                    onConfirm(amt, notes) { msg -> err = msg }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TxDarkColors.Green, contentColor = Color(0xFF052016)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TxDarkColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun DeleteImpactConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TxDarkColors.SheetBackground,
        titleContentColor = TxDarkColors.TextPrimary,
        textContentColor = TxDarkColors.TextSecondary,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, fontSize = 13.5.sp) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = TxDarkColors.Coral, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TxDarkColors.TextSecondary)
            }
        }
    )
}
