package com.finsche.app.ui.screens.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.CategoryType
import com.finsche.app.domain.model.PersonDebtSummary
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.usecase.SmartCustomSplitCalculator
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.categoryIconForName
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private object AddTxColors {
    val Background: Color
        @Composable get() = Color.Transparent
    val Card: Color
        @Composable get() = LocalLiquidGlassTokens.current.mediumFillTop
    val Secondary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF22242A) else Color(0xA6EAF0FB)
    val PurplePrimary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFA855F7) else FinschePurpleVibrant
    val PurpleGradStart: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFA855F7) else FinschePurplePrimary
    val PurpleGradEnd: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFEC4899) else FinscheRoyalIndigo
    val OnAccent = Color(0xFFFFFFFF)
    val Green: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF62E6B5) else Color(0xFF10B981)
    val GreenDark: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF38D9D6) else FinscheTealDark
    val GreenText: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF62E6B5) else FinscheTealDark
    val GreenOn = Color(0xFF0A1F18)
    val TextPrimary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextPrimary else FinscheTextPrimary
    val TextSecondary: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) FinscheDarkTextSecondary else FinscheTextSecondary
    val Border: Color
        @Composable get() = LocalLiquidGlassTokens.current.borderSubtle
    val Error: Color
        @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFFB7185) else FinscheExpense
}

private enum class AddTxTab(val label: String, val icon: ImageVector) {
    SPEND("Spend", Icons.Rounded.Restaurant),
    INCOME("Income", Icons.Rounded.Download),
    SAVINGS("Savings", Icons.Rounded.Savings),
    LEND_OWE("Lent / Borrowed", Icons.Rounded.SwapHoriz)
}

private enum class RecurrenceEndMode(val label: String) {
    NEVER("Never"),
    ON_DATE("On a specific date"),
    AFTER_OCCURRENCES("After occurrences")
}

private val QuickAmountValues = listOf(50, 100, 200, 500, 1000)
private val WeekdayLabels = listOf("S", "M", "T", "W", "T", "F", "S")
private val WeekdayNames = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val SixExpenseShortcuts = listOf(
    CategorySelection(null, "Food", null),
    CategorySelection(null, "House", "Rent"),
    CategorySelection(null, "Transport", "Travel"),
    CategorySelection(null, "Shopping", null),
    CategorySelection(null, "Bills", null),
    CategorySelection(null, "Others", null)
)

/**
 * Redesigned Dark-Mode Add Transaction screen using ONE unified Available Balance
 * (no bank account picker required), 6 compact category shortcuts, Equal + Custom
 * auto-distributing Split with Friends, Recurring schedules, and Lend / Owe repayments.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    onOpenBankAccounts: () -> Unit = {},
    initialTabName: String? = null,
    editTransactionId: String? = null,
    editGroupExpenseId: String? = null
) {
    val allCategories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val lendOweDashboard by viewModel.lendOweDashboard.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
    val frequentParticipants by viewModel.frequentParticipants.collectAsState()
    val personDebts by viewModel.personDebts.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    val isEditMode = !editTransactionId.isNullOrBlank() || !editGroupExpenseId.isNullOrBlank()
    val initialTab = remember(initialTabName) {
        when (initialTabName?.uppercase()) {
            "INCOME" -> AddTxTab.INCOME
            "SAVINGS" -> AddTxTab.SAVINGS
            "LEND_OWE" -> AddTxTab.LEND_OWE
            else -> AddTxTab.SPEND
        }
    }

    var activeTab by remember { mutableStateOf(initialTab) }
    var amountText by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var editInitialized by remember(editTransactionId, editGroupExpenseId) { mutableStateOf(false) }

    // Category selections per tab
    var spendCategory by remember { mutableStateOf(CategorySelection(null, "Food", "Mess")) }
    var incomeCategory by remember { mutableStateOf(CategorySelection(null, "Salary", null)) }
    var savingsCategory by remember { mutableStateOf(CategorySelection(null, "SIP", null)) }
    var showCategoryPicker by remember { mutableStateOf(false) }

    // Split with friends (Spend tab): Equal OR Custom with auto-remaining distribution
    var isSplitMode by remember { mutableStateOf(false) }
    var isCustomSplit by remember { mutableStateOf(false) }
    var friendInput by remember { mutableStateOf("") }
    var splitFriends by remember { mutableStateOf<List<String>>(emptyList()) }
    var customInputs by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    // Lend / Owe tab
    var isLentMode by remember { mutableStateOf(true) }
    var lendPersonInput by remember { mutableStateOf("") }
    var lendDueDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var repayDebtTarget by remember { mutableStateOf<PersonDebtSummary?>(null) }

    // Recurring state (default OFF)
    var isRecurring by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var dailyInterval by remember { mutableStateOf("1") }
    var selectedWeekdays by remember { mutableStateOf(setOf(selectedDate.dayOfWeek.value % 7)) }
    var monthlyDay by remember { mutableIntStateOf(selectedDate.dayOfMonth) }
    var selectedMonths by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var yearlyMonth by remember { mutableIntStateOf(selectedDate.monthValue) }
    var yearlyDay by remember { mutableIntStateOf(selectedDate.dayOfMonth) }
    var endMode by remember { mutableStateOf(RecurrenceEndMode.NEVER) }
    var endDate by remember { mutableStateOf(selectedDate.plusMonths(6)) }
    var endOccurrences by remember { mutableStateOf("12") }
    var showEndDatePicker by remember { mutableStateOf(false) }

    // Description & state
    var description by remember { mutableStateOf("") }
    var selectedBudgetId by remember { mutableStateOf<String?>(null) }
    var selectedBudgetIsPersonalScope by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successBanner by remember { mutableStateOf<String?>(null) }

    // Hydrate form cleanly once when opened in Edit Mode from Transaction Details
    val editingTx = remember(transactions, editTransactionId) {
        if (editTransactionId.isNullOrBlank()) null
        else transactions.firstOrNull { it.id == editTransactionId }
    }
    val editingGroupItem = remember(lendOweDashboard.items, editGroupExpenseId, editingTx) {
        val targetGeId = editGroupExpenseId?.takeIf { it.isNotBlank() } ?: editingTx?.groupExpenseId
        if (targetGeId.isNullOrBlank()) null
        else lendOweDashboard.items.firstOrNull { it.groupExpenseId == targetGeId }
    }

    LaunchedEffect(editingTx, editingGroupItem, recurringRules, editInitialized) {
        if (!isEditMode || editInitialized) return@LaunchedEffect
        val fmtAmt: (Double) -> String = { v ->
            if (v % 1.0 == 0.0) v.toLong().toString()
            else String.format(Locale.US, "%.2f", v)
        }
        if (editingGroupItem != null && (editingGroupItem.kind == com.finsche.app.domain.model.LendOweKind.DIRECT_LENT || editingGroupItem.kind == com.finsche.app.domain.model.LendOweKind.DIRECT_OWE)) {
            activeTab = AddTxTab.LEND_OWE
            isLentMode = editingGroupItem.kind == com.finsche.app.domain.model.LendOweKind.DIRECT_LENT
            lendPersonInput = editingGroupItem.primaryPersonName
            lendDueDate = editingGroupItem.dueDate
            amountText = fmtAmt(editingGroupItem.totalAmount)
            selectedDate = editingGroupItem.date
            description = editingTx?.notes.orEmpty()
            editInitialized = true
        } else if (editingGroupItem != null && editingGroupItem.kind == com.finsche.app.domain.model.LendOweKind.SHARED_EXPENSE) {
            activeTab = AddTxTab.SPEND
            amountText = fmtAmt(editingGroupItem.totalAmount)
            selectedDate = editingGroupItem.date
            description = editingTx?.notes.orEmpty()
            spendCategory = CategorySelection(editingTx?.categoryId, editingGroupItem.categoryName, editingTx?.subcategoryName)
            isSplitMode = true
            val friendRows = editingGroupItem.participants.filter { !it.isCurrentUser }
            splitFriends = friendRows.map { it.member.displayName }
            val allShares = editingGroupItem.participants.map { it.share }
            val unequal = allShares.size >= 2 && (allShares.max() - allShares.min()) > 0.02
            isCustomSplit = unequal
            if (unequal) {
                customInputs = buildMap {
                    editingGroupItem.participants.forEach { row ->
                        val key = if (row.isCurrentUser) "You" else row.member.displayName
                        put(key, fmtAmt(row.share))
                    }
                }
            }
            editInitialized = true
        } else if (editingTx != null) {
            activeTab = when (editingTx.type) {
                TransactionType.INCOME -> AddTxTab.INCOME
                TransactionType.SAVING -> AddTxTab.SAVINGS
                else -> AddTxTab.SPEND
            }
            amountText = fmtAmt(editingTx.amount)
            selectedDate = editingTx.date
            description = editingTx.notes.ifBlank { editingTx.title }
            val sel = CategorySelection(editingTx.categoryId, editingTx.categoryName, editingTx.subcategoryName)
            when (activeTab) {
                AddTxTab.SPEND -> spendCategory = sel
                AddTxTab.INCOME -> incomeCategory = sel
                AddTxTab.SAVINGS -> savingsCategory = sel
                AddTxTab.LEND_OWE -> Unit
            }
            val recRule = editingTx.recurringId?.let { rid -> recurringRules.firstOrNull { it.id == rid } }
            if (recRule != null) {
                isRecurring = true
                frequency = recRule.frequency
                recRule.endDate?.let {
                    endMode = RecurrenceEndMode.ON_DATE
                    endDate = it
                }
            }
            editInitialized = true
        }
    }

    val parsedAmount = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
    val allParticipantNames = remember(splitFriends) { listOf("You") + splitFriends }

    val manualDoubleMap = remember(customInputs, allParticipantNames) {
        buildMap<String, Double> {
            allParticipantNames.forEach { name ->
                val raw = customInputs[name]?.trim().orEmpty()
                val v = raw.toDoubleOrNull()
                if (raw.isNotEmpty() && v != null && v >= 0.0) put(name, v)
            }
        }
    }

    val customSplitResult = remember(parsedAmount, allParticipantNames, manualDoubleMap) {
        SmartCustomSplitCalculator.calculate(
            totalAmount = parsedAmount,
            participants = allParticipantNames,
            manualAmounts = manualDoubleMap
        )
    }

    val currentCategory = when (activeTab) {
        AddTxTab.SPEND -> spendCategory
        AddTxTab.INCOME -> incomeCategory
        AddTxTab.SAVINGS -> savingsCategory
        AddTxTab.LEND_OWE -> CategorySelection(null, if (isLentMode) "Lent" else "Borrowed", null)
    }

    val matchingDbCategories = remember(allCategories, activeTab) {
        val type = when (activeTab) {
            AddTxTab.SPEND -> CategoryType.EXPENSE
            AddTxTab.INCOME -> CategoryType.INCOME
            AddTxTab.SAVINGS -> CategoryType.SAVING
            AddTxTab.LEND_OWE -> CategoryType.EXPENSE
        }
        allCategories.filter { it.type == type }
    }

    val frequentCategoryNames = remember(transactions, activeTab) {
        val targetType = when (activeTab) {
            AddTxTab.SPEND -> TransactionType.EXPENSE
            AddTxTab.INCOME -> TransactionType.INCOME
            AddTxTab.SAVINGS -> TransactionType.SAVING
            AddTxTab.LEND_OWE -> TransactionType.EXPENSE
        }
        transactions
            .filter { it.type == targetType }
            .groupingBy { it.categoryName }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(6)
    }

    // Prioritise user's most frequently used categories while keeping the 6 clean defaults
    val compactSixShortcuts = remember(activeTab, frequentCategoryNames, matchingDbCategories) {
        if (activeTab == AddTxTab.SPEND) {
            val base = SixExpenseShortcuts.toMutableList()
            val ordered = mutableListOf<CategorySelection>()
            frequentCategoryNames.forEach { freqName ->
                val hit = base.firstOrNull {
                    it.categoryName.equals(freqName, ignoreCase = true) ||
                        it.subcategoryName?.equals(freqName, ignoreCase = true) == true
                }
                if (hit != null && ordered.none { it == hit }) {
                    ordered.add(hit)
                }
            }
            base.forEach { item ->
                if (ordered.size < 6 && ordered.none { it == item }) ordered.add(item)
            }
            ordered.take(6)
        } else {
            matchingDbCategories.filter { it.parentId == null }.take(6).map {
                CategorySelection(it.id, it.name, null)
            }
        }
    }

    fun addFriendsFromInput(raw: String) {
        val parsed = raw.split(",", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("You", ignoreCase = true) }
        if (parsed.isNotEmpty()) {
            splitFriends = (splitFriends + parsed).distinctBy { it.lowercase() }
            friendInput = ""
        }
    }

    fun computeRecurrenceEndDateAndMeta(): Pair<LocalDate?, String?> {
        if (!isRecurring) return null to null
        val interval = dailyInterval.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val metaParts = mutableListOf<String>()
        when (frequency) {
            RecurrenceFrequency.DAILY -> if (interval > 1) metaParts.add("every=${interval}d")
            RecurrenceFrequency.WEEKLY -> {
                val days = selectedWeekdays.sorted().map { WeekdayNames[it] }.joinToString(",")
                if (days.isNotEmpty()) metaParts.add("days=$days")
            }
            RecurrenceFrequency.MONTHLY -> {
                metaParts.add("dom=$monthlyDay")
                if (selectedMonths.isNotEmpty()) metaParts.add("months=${selectedMonths.sorted().joinToString(",")}")
            }
            RecurrenceFrequency.YEARLY -> metaParts.add("yearly=$yearlyMonth/$yearlyDay")
            RecurrenceFrequency.CUSTOM -> metaParts.add("every=${interval}d")
        }
        val computedEnd: LocalDate? = when (endMode) {
            RecurrenceEndMode.NEVER -> null
            RecurrenceEndMode.ON_DATE -> endDate
            RecurrenceEndMode.AFTER_OCCURRENCES -> {
                val count = (endOccurrences.toIntOrNull() ?: 1).coerceAtLeast(1)
                metaParts.add("occurrences=$count")
                when (frequency) {
                    RecurrenceFrequency.DAILY -> selectedDate.plusDays((interval * (count - 1)).toLong())
                    RecurrenceFrequency.WEEKLY -> selectedDate.plusWeeks((count - 1).toLong())
                    RecurrenceFrequency.MONTHLY -> selectedDate.plusMonths((count - 1).toLong())
                    RecurrenceFrequency.YEARLY -> selectedDate.plusYears((count - 1).toLong())
                    RecurrenceFrequency.CUSTOM -> selectedDate.plusDays((interval * (count - 1)).toLong())
                }
            }
        }
        val meta = if (metaParts.isEmpty()) null else "recurrence:${metaParts.joinToString(";")}"
        return computedEnd to meta
    }

    fun resetFormAfterSave() {
        amountText = ""
        description = ""
        friendInput = ""
        splitFriends = emptyList()
        customInputs = emptyMap()
        isSplitMode = false
        isCustomSplit = false
        lendPersonInput = ""
        lendDueDate = null
        isRecurring = false
        endMode = RecurrenceEndMode.NEVER
        errorMessage = null
    }

    fun performSave(addAnother: Boolean) {
        if (isSaving) return
        errorMessage = null
        successBanner = null

        if (parsedAmount <= 0.0) {
            errorMessage = "Please enter a valid amount greater than ${prefs.currencySymbol}0."
            return
        }

        if (activeTab == AddTxTab.SPEND && isSplitMode && friendInput.isNotBlank()) {
            addFriendsFromInput(friendInput)
        }

        if (activeTab == AddTxTab.SPEND && isSplitMode && splitFriends.isNotEmpty() && isCustomSplit) {
            if (customSplitResult.error != null) {
                errorMessage = customSplitResult.error
                return
            }
        }

        val (recEndDate, recMeta) = computeRecurrenceEndDateAndMeta()
        val interval = if (frequency == RecurrenceFrequency.DAILY) (dailyInterval.toIntOrNull()?.coerceAtLeast(1) ?: 1) else null

        isSaving = true
        val handleSuccess: (String) -> Unit = { msg ->
            isSaving = false
            if (addAnother) {
                resetFormAfterSave()
                successBanner = "$msg — ready to add another!"
            } else {
                onBack()
            }
        }
        val handleError: (String) -> Unit = { err ->
            isSaving = false
            errorMessage = err
        }

        if (isEditMode) {
            when {
                editingGroupItem != null -> {
                    val friends = if (activeTab == AddTxTab.LEND_OWE) {
                        listOfNotNull(lendPersonInput.trim().takeIf { it.isNotEmpty() })
                    } else {
                        splitFriends
                    }
                    if (friends.isEmpty()) {
                        isSaving = false
                        errorMessage = if (activeTab == AddTxTab.LEND_OWE) {
                            "Enter the person's name for this Lent / Borrowed record."
                        } else {
                            "Keep at least one participant or delete and re-add as personal expense."
                        }
                        return
                    }
                    viewModel.updateQuickSplitOrLendOwe(
                        groupExpenseId = editingGroupItem.groupExpenseId,
                        categoryId = currentCategory.categoryId,
                        categoryName = if (activeTab == AddTxTab.LEND_OWE) (if (isLentMode) "Lent" else "Borrowed") else spendCategory.categoryName,
                        amount = parsedAmount,
                        date = selectedDate,
                        description = description,
                        isDirectLendOrOwe = activeTab == AddTxTab.LEND_OWE,
                        isLent = isLentMode,
                        friendNames = friends,
                        splitMethod = if (isCustomSplit) SplitMethod.CUSTOM_AMOUNT else SplitMethod.EQUAL_SELECTED,
                        customSharesByName = if (isCustomSplit) customSplitResult.allocations else emptyMap(),
                        dueDate = if (activeTab == AddTxTab.LEND_OWE) lendDueDate else null,
                        onSuccess = { handleSuccess("Record updated") },
                        onFailure = handleError
                    )
                    return
                }
                editingTx != null -> {
                    val title = description.trim().ifBlank {
                        when (activeTab) {
                            AddTxTab.INCOME -> incomeCategory.categoryName
                            AddTxTab.SAVINGS -> savingsCategory.categoryName
                            else -> spendCategory.displayLabel
                        }
                    }
                    viewModel.updateTransaction(
                        transactionId = editingTx.id,
                        title = title,
                        categoryId = currentCategory.categoryId,
                        categoryName = currentCategory.categoryName,
                        bankAccountId = editingTx.bankAccountId,
                        amount = parsedAmount,
                        date = selectedDate,
                        notes = description,
                        isCreditDebt = editingTx.isCreditDebt,
                        counterparty = editingTx.counterparty,
                        onSuccess = { handleSuccess("Transaction updated") },
                        onFailure = handleError
                    )
                    return
                }
            }
        }

        when (activeTab) {
            AddTxTab.SPEND -> {
                val chosenBudget = budgets.firstOrNull { it.id == selectedBudgetId }
                if (chosenBudget != null && chosenBudget.isGroupOrEventBudget) {
                    viewModel.addLinkedEventExpense(
                        budgetId = chosenBudget.id,
                        categoryName = spendCategory.categoryName,
                        amount = parsedAmount,
                        date = selectedDate,
                        description = description.ifBlank { spendCategory.displayLabel },
                        isPersonalScope = !isSplitMode || selectedBudgetIsPersonalScope,
                        friendNames = if (isSplitMode) splitFriends else emptyList(),
                        onSuccess = { handleSuccess("Added to ${chosenBudget.name}") },
                        onFailure = handleError
                    )
                } else if (isSplitMode && splitFriends.isNotEmpty()) {
                    viewModel.addQuickSplitExpense(
                        bankAccountId = null, // Unified Available Balance
                        categoryId = spendCategory.categoryId,
                        categoryName = spendCategory.categoryName,
                        subcategoryName = spendCategory.subcategoryName,
                        amount = parsedAmount,
                        date = selectedDate,
                        notes = description,
                        friendNames = splitFriends,
                        splitMethod = if (isCustomSplit) SplitMethod.CUSTOM_AMOUNT else SplitMethod.EQUAL_SELECTED,
                        customSharesByName = if (isCustomSplit) customSplitResult.allocations else emptyMap(),
                        isRecurring = isRecurring,
                        frequency = frequency,
                        intervalDays = interval,
                        recurringEndDate = recEndDate,
                        recurrenceMeta = recMeta,
                        onSuccess = { handleSuccess("Split expense saved") },
                        onFailure = handleError
                    )
                } else {
                    viewModel.addExpense(
                        bankAccountId = null, // Unified Available Balance
                        categoryId = spendCategory.categoryId,
                        categoryName = spendCategory.categoryName,
                        subcategoryName = spendCategory.subcategoryName,
                        amount = parsedAmount,
                        date = selectedDate,
                        notes = description,
                        isCreditDebt = false,
                        counterparty = null,
                        isRecurring = isRecurring,
                        frequency = frequency,
                        intervalDays = interval,
                        recurringEndDate = recEndDate,
                        recurrenceMeta = recMeta,
                        budgetId = selectedBudgetId,
                        onSuccess = { handleSuccess("Expense saved") },
                        onFailure = handleError
                    )
                }
            }
            AddTxTab.INCOME -> {
                viewModel.addIncome(
                    bankAccountId = null,
                    categoryId = incomeCategory.categoryId,
                    source = incomeCategory.categoryName,
                    amount = parsedAmount,
                    date = selectedDate,
                    notes = description,
                    isRecurring = isRecurring,
                    frequency = frequency,
                    intervalDays = interval,
                    recurringEndDate = recEndDate,
                    recurrenceMeta = recMeta,
                    onSuccess = { handleSuccess("Income saved") },
                    onFailure = handleError
                )
            }
            AddTxTab.SAVINGS -> {
                viewModel.addSaving(
                    bankAccountId = null,
                    categoryId = savingsCategory.categoryId,
                    categoryName = savingsCategory.categoryName,
                    amount = parsedAmount,
                    date = selectedDate,
                    notes = description,
                    isRecurring = isRecurring,
                    frequency = frequency,
                    intervalDays = interval,
                    recurringEndDate = recEndDate,
                    recurrenceMeta = recMeta,
                    onSuccess = { handleSuccess("Savings saved") },
                    onFailure = handleError
                )
            }
            AddTxTab.LEND_OWE -> {
                if (lendPersonInput.isBlank()) {
                    isSaving = false
                    errorMessage = "Enter the person's name for this Lent / Borrowed record."
                    return
                }
                viewModel.addDirectLendOrOwe(
                    bankAccountId = null, // Unified Available Balance
                    personName = lendPersonInput.trim(),
                    amount = parsedAmount,
                    isLent = isLentMode,
                    date = selectedDate,
                    notes = description,
                    dueDate = lendDueDate,
                    onSuccess = { handleSuccess(if (isLentMode) "Lent record saved" else "Borrowed record saved") },
                    onFailure = handleError
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AddTxColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Subtle top handle + date pill + close button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AddTxColors.Card,
                border = BorderStroke(1.dp, AddTxColors.Border),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AddTxColors.PurplePrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(DateUtils.formatRelative(selectedDate), color = AddTxColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(AddTxColors.Border)
            )

            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AddTxColors.Secondary)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AddTxColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top 4-Tab Selector
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AddTxColors.Card,
                border = BorderStroke(1.dp, AddTxColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AddTxTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (selected) {
                                        Modifier
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(AddTxColors.PurpleGradStart, AddTxColors.PurpleGradEnd)
                                                )
                                            )
                                            .border(1.dp, AddTxColors.PurplePrimary, RoundedCornerShape(14.dp))
                                    } else Modifier
                                )
                                .clickable {
                                    activeTab = tab
                                    errorMessage = null
                                    successBanner = null
                                }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) AddTxColors.OnAccent else AddTxColors.TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) AddTxColors.OnAccent else AddTxColors.TextSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hero Amount Input (NO bank account selector anywhere!)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (activeTab) {
                        AddTxTab.SPEND -> "How much did you spend?"
                        AddTxTab.INCOME -> "How much did you receive?"
                        AddTxTab.SAVINGS -> "How much did you save?"
                        AddTxTab.LEND_OWE -> "Manage money lent or borrowed."
                    },
                    color = AddTxColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(prefs.currencySymbol, color = AddTxColors.TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            amountText = CurrencyFormatter.sanitizeDecimalInput(raw)
                            errorMessage = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        cursorBrush = SolidColor(AddTxColors.PurplePrimary),
                        textStyle = TextStyle(color = AddTxColors.TextPrimary, fontSize = 42.sp, fontWeight = FontWeight.Bold),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (amountText.isEmpty()) {
                                    Text("0", color = AddTxColors.TextPrimary.copy(alpha = 0.65f), fontSize = 42.sp, fontWeight = FontWeight.Bold)
                                }
                                inner()
                            }
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    QuickAmountValues.forEach { preset ->
                        val active = amountText == preset.toString()
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) AddTxColors.PurplePrimary.copy(alpha = 0.25f) else AddTxColors.Card,
                            border = BorderStroke(1.dp, if (active) AddTxColors.PurplePrimary else AddTxColors.Border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    amountText = preset.toString()
                                    errorMessage = null
                                }
                        ) {
                            Text(
                                text = CurrencyFormatter.format(preset.toDouble(), prefs.currencySymbol),
                                color = if (active) AddTxColors.TextPrimary else AddTxColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // 3. Lend / Owe Section (with Repayments!) OR Compact 6-Category Shortcut Grid
            if (activeTab == AddTxTab.LEND_OWE) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AddTxColors.Card,
                        border = BorderStroke(1.dp, AddTxColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(true to "I Lent Money", false to "I Borrowed Money").forEach { (lent, label) ->
                                val selected = isLentMode == lent
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) Brush.horizontalGradient(listOf(AddTxColors.PurpleGradStart, AddTxColors.PurpleGradEnd))
                                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                        )
                                        .clickable { isLentMode = lent }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) AddTxColors.OnAccent else AddTxColors.TextSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = lendPersonInput,
                        onValueChange = { lendPersonInput = it; errorMessage = null },
                        placeholder = { Text("Enter person's name", color = AddTxColors.TextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = AddTxColors.TextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AddTxColors.Card,
                            unfocusedContainerColor = AddTxColors.Card,
                            focusedBorderColor = AddTxColors.PurplePrimary,
                            unfocusedBorderColor = AddTxColors.Border,
                            focusedTextColor = AddTxColors.TextPrimary,
                            unfocusedTextColor = AddTxColors.TextPrimary,
                            focusedPlaceholderColor = AddTxColors.TextSecondary,
                            unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                            cursorColor = AddTxColors.PurplePrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (frequentParticipants.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            frequentParticipants.forEach { name ->
                                val sel = lendPersonInput.equals(name, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (sel) AddTxColors.PurplePrimary.copy(alpha = 0.25f) else AddTxColors.Secondary,
                                    border = BorderStroke(1.dp, if (sel) AddTxColors.PurplePrimary else AddTxColors.Border),
                                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { lendPersonInput = name }
                                ) {
                                    Text(name, color = AddTxColors.TextPrimary, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }

                    // Optional Due Date picker
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AddTxColors.Card,
                        border = BorderStroke(1.dp, AddTxColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDueDatePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AddTxColors.PurplePrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Due Date (Optional)", color = AddTxColors.TextSecondary, fontSize = 11.sp)
                                Text(
                                    text = lendDueDate?.let { DateUtils.formatDisplay(it) } ?: "No due date set",
                                    color = AddTxColors.TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (lendDueDate != null) {
                                IconButton(onClick = { lendDueDate = null }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear due date", tint = AddTxColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Individual Outstanding Balances + Partial / Full Repayment
                    if (personDebts.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Pending Balances", color = AddTxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        personDebts.forEach { debt ->
                            val isReceive = debt.direction == SettlementDirection.RECEIVE
                            val accent = if (isReceive) AddTxColors.Green else AddTxColors.Error
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AddTxColors.Card,
                                border = BorderStroke(1.dp, AddTxColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isReceive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(debt.personMember.displayName, color = AddTxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (isReceive) "Owes you ${CurrencyFormatter.format(debt.amount, prefs.currencySymbol)}"
                                            else "You owe ${CurrencyFormatter.format(debt.amount, prefs.currencySymbol)}",
                                            color = accent,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AddTxColors.PurplePrimary.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, AddTxColors.PurplePrimary),
                                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { repayDebtTarget = debt }
                                    ) {
                                        Text(
                                            text = if (isReceive) "Received" else "Repay",
                                            color = AddTxColors.TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Single compact Category Selection Card (tapping opens full Category Picker)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Category",
                        color = AddTxColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AddTxColors.Card,
                        border = BorderStroke(1.dp, AddTxColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCategoryPicker = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val iconTint = categoryColorForName(currentCategory.categoryName)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(iconTint.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIconForName(
                                        currentCategory.subcategoryName ?: currentCategory.categoryName
                                    ),
                                    contentDescription = currentCategory.displayLabel,
                                    tint = iconTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = currentCategory.displayLabel,
                                color = AddTxColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Select category",
                                tint = AddTxColors.TextSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // 4. Who Was It For? — Equal & Custom Auto-Distributing Split
            if (activeTab == AddTxTab.SPEND) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Who was it for?", color = AddTxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AddTxColors.Card,
                        border = BorderStroke(1.dp, AddTxColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(false to "You Only", true to "Split with Friends").forEach { (split, label) ->
                                    val selected = isSplitMode == split
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(
                                                if (selected) {
                                                    Modifier
                                                        .background(Brush.horizontalGradient(listOf(AddTxColors.PurpleGradStart, AddTxColors.PurpleGradEnd)))
                                                        .border(1.dp, AddTxColors.PurplePrimary, RoundedCornerShape(12.dp))
                                                } else Modifier
                                            )
                                            .clickable { isSplitMode = split }
                                            .padding(vertical = 11.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            if (split) Icons.Rounded.Group else Icons.Rounded.Person,
                                            contentDescription = label,
                                            tint = if (selected) AddTxColors.OnAccent else AddTxColors.TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            label,
                                            color = if (selected) AddTxColors.OnAccent else AddTxColors.TextSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isSplitMode,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Comma-separated participant input
                                    OutlinedTextField(
                                        value = friendInput,
                                        onValueChange = { raw ->
                                            if (raw.contains(",") || raw.contains("\n")) addFriendsFromInput(raw)
                                            else friendInput = raw
                                        },
                                        placeholder = { Text("Enter names separated by commas", color = AddTxColors.TextSecondary, fontSize = 13.sp) },
                                        leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null, tint = AddTxColors.TextSecondary, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = if (friendInput.isNotBlank()) {
                                            { TextButton(onClick = { addFriendsFromInput(friendInput) }) { Text("Add", color = AddTxColors.Green, fontWeight = FontWeight.Bold) } }
                                        } else null,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { addFriendsFromInput(friendInput) }),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AddTxColors.Secondary,
                                            unfocusedContainerColor = AddTxColors.Secondary,
                                            focusedBorderColor = AddTxColors.PurplePrimary,
                                            unfocusedBorderColor = AddTxColors.Border,
                                            focusedTextColor = AddTxColors.TextPrimary,
                                            unfocusedTextColor = AddTxColors.TextPrimary,
                                            focusedPlaceholderColor = AddTxColors.TextSecondary,
                                            unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                                            focusedLabelColor = AddTxColors.PurplePrimary,
                                            unfocusedLabelColor = AddTxColors.TextSecondary,
                                            cursorColor = AddTxColors.PurplePrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Removable participant tags
                                    if (splitFriends.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            splitFriends.forEach { friend ->
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = AddTxColors.PurpleGradEnd.copy(alpha = 0.65f),
                                                    border = BorderStroke(1.dp, AddTxColors.PurplePrimary.copy(alpha = 0.65f)),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .clickable {
                                                            splitFriends = splitFriends.filterNot { it == friend }
                                                            customInputs = customInputs - friend
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(friend, color = AddTxColors.OnAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                                        Spacer(Modifier.width(5.dp))
                                                        Icon(Icons.Rounded.Close, contentDescription = "Remove $friend", tint = AddTxColors.OnAccent.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                                                    }
                                                }
                                            }
                                        }

                                        // Equal Split vs Custom Split mode toggle
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(false to "Equal Split", true to "Custom Split").forEach { (custom, label) ->
                                                val sel = isCustomSplit == custom
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (sel) AddTxColors.PurplePrimary.copy(alpha = 0.30f) else AddTxColors.Secondary)
                                                        .border(1.dp, if (sel) AddTxColors.PurplePrimary else AddTxColors.Border, RoundedCornerShape(10.dp))
                                                        .clickable { isCustomSplit = custom }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        label,
                                                        color = if (sel) AddTxColors.TextPrimary else AddTxColors.TextSecondary,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }

                                        if (!isCustomSplit) {
                                            if (parsedAmount > 0) {
                                                val headcount = allParticipantNames.size
                                                val perPerson = parsedAmount / headcount
                                                val owedToYou = parsedAmount - perPerson
                                                Surface(shape = RoundedCornerShape(12.dp), color = AddTxColors.Secondary, modifier = Modifier.fillMaxWidth()) {
                                                    Text(
                                                        text = "Equal ($headcount): Your share ${CurrencyFormatter.format(perPerson, prefs.currencySymbol, showDecimals = perPerson % 1.0 > 0.004)} · Friends owe ${CurrencyFormatter.format(owedToYou, prefs.currencySymbol, showDecimals = owedToYou % 1.0 > 0.004)}",
                                                        color = AddTxColors.GreenText,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            // Custom Split with live automatic remaining distribution!
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                allParticipantNames.forEach { person ->
                                                    val isAuto = person in customSplitResult.autoAssignedNames
                                                    val computedVal = customSplitResult.allocations[person] ?: 0.0
                                                    val autoPlaceholder = if (parsedAmount > 0) {
                                                        "Auto: ${CurrencyFormatter.format(computedVal, prefs.currencySymbol, showDecimals = computedVal % 1.0 > 0.004)}"
                                                    } else "Auto"
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(person, color = AddTxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                            if (isAuto && parsedAmount > 0) {
                                                                Text("Auto-split share", color = AddTxColors.Green, fontSize = 10.5.sp)
                                                            }
                                                        }
                                                        OutlinedTextField(
                                                            value = customInputs[person].orEmpty(),
                                                            onValueChange = { raw ->
                                                                val clean = CurrencyFormatter.sanitizeDecimalInput(raw)
                                                                customInputs = if (clean.isEmpty()) customInputs - person else customInputs + (person to clean)
                                                                errorMessage = null
                                                            },
                                                            placeholder = { Text(autoPlaceholder, color = AddTxColors.TextSecondary, fontSize = 12.sp) },
                                                            prefix = { Text(prefs.currencySymbol, color = AddTxColors.TextSecondary, fontSize = 13.sp) },
                                                            singleLine = true,
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedContainerColor = AddTxColors.Secondary,
                                                                unfocusedContainerColor = AddTxColors.Secondary,
                                                                focusedBorderColor = AddTxColors.PurplePrimary,
                                                                unfocusedBorderColor = if (isAuto) AddTxColors.Green.copy(alpha = 0.45f) else AddTxColors.Border,
                                                                focusedTextColor = AddTxColors.TextPrimary,
                                                                unfocusedTextColor = AddTxColors.TextPrimary,
                                                                focusedPlaceholderColor = AddTxColors.TextSecondary,
                                                                unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                                                                cursorColor = AddTxColors.PurplePrimary
                                                            ),
                                                            modifier = Modifier.width(142.dp)
                                                        )
                                                    }
                                                }

                                                // Remaining summary & personal spending vs receivable readout
                                                val yourShare = customSplitResult.allocations["You"] ?: 0.0
                                                val owedToYou = (parsedAmount - yourShare).coerceAtLeast(0.0)
                                                val rem = customSplitResult.remainingToAssign
                                                val splitErr = customSplitResult.error
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (splitErr != null) AddTxColors.Error.copy(alpha = 0.14f) else AddTxColors.Secondary,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                        if (splitErr != null) {
                                                            Text(splitErr, color = AddTxColors.Error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                        } else {
                                                            Text(
                                                                text = "Remaining to auto-split: ${CurrencyFormatter.format(rem, prefs.currencySymbol, showDecimals = rem % 1.0 > 0.004)}",
                                                                color = AddTxColors.TextSecondary,
                                                                fontSize = 11.5.sp
                                                            )
                                                            if (parsedAmount > 0) {
                                                                Text(
                                                                    text = "Your spending: ${CurrencyFormatter.format(yourShare, prefs.currencySymbol, showDecimals = yourShare % 1.0 > 0.004)} · Owed to you: ${CurrencyFormatter.format(owedToYou, prefs.currencySymbol, showDecimals = owedToYou % 1.0 > 0.004)}",
                                                                    color = AddTxColors.GreenText,
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Medium
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Frequent participant suggestions from DB
                                    val suggestions = frequentParticipants.filter { name ->
                                        splitFriends.none { it.equals(name, ignoreCase = true) }
                                    }
                                    if (suggestions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            suggestions.forEach { name ->
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = AddTxColors.Secondary,
                                                    border = BorderStroke(1.dp, AddTxColors.Border),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable {
                                                            splitFriends = (splitFriends + name).distinctBy { it.lowercase() }
                                                        }
                                                ) {
                                                    Text("+ $name", color = AddTxColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Recurring Transaction Card (default OFF)
            if (activeTab != AddTxTab.LEND_OWE) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AddTxColors.Card,
                    border = BorderStroke(1.dp, AddTxColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(AddTxColors.PurplePrimary.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color(0xFFB794F4), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Recurring", color = AddTxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("Repeat this transaction automatically", color = AddTxColors.TextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = isRecurring,
                                onCheckedChange = { isRecurring = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = AddTxColors.PurplePrimary,
                                    checkedThumbColor = AddTxColors.OnAccent,
                                    uncheckedTrackColor = AddTxColors.Secondary,
                                    uncheckedThumbColor = AddTxColors.TextSecondary,
                                    uncheckedBorderColor = AddTxColors.Border
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRecurring) "ON" else "OFF", color = if (isRecurring) AddTxColors.Green else AddTxColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(10.dp))

                        if (!isRecurring) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AddTxColors.Secondary,
                                border = BorderStroke(0.8.dp, AddTxColors.Border),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { isRecurring = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Does not repeat", color = AddTxColors.TextSecondary, fontSize = 13.sp)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = AddTxColors.TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                HorizontalDivider(color = AddTxColors.Border)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        RecurrenceFrequency.DAILY to "Daily",
                                        RecurrenceFrequency.WEEKLY to "Weekly",
                                        RecurrenceFrequency.MONTHLY to "Monthly",
                                        RecurrenceFrequency.YEARLY to "Yearly"
                                    ).forEach { (freq, label) ->
                                        val sel = frequency == freq
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) AddTxColors.PurplePrimary else AddTxColors.Secondary)
                                                .clickable { frequency = freq }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(label, color = if (sel) AddTxColors.OnAccent else AddTxColors.TextSecondary, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                                        }
                                    }
                                }

                                when (frequency) {
                                    RecurrenceFrequency.DAILY -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Repeat every", color = AddTxColors.TextSecondary, fontSize = 13.sp)
                                            OutlinedTextField(
                                                value = dailyInterval,
                                                onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) dailyInterval = it },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = AddTxColors.Secondary,
                                                    unfocusedContainerColor = AddTxColors.Secondary,
                                                    focusedBorderColor = AddTxColors.PurplePrimary,
                                                    unfocusedBorderColor = AddTxColors.Border,
                                                    focusedTextColor = AddTxColors.TextPrimary,
                                                    unfocusedTextColor = AddTxColors.TextPrimary,
                                                    cursorColor = AddTxColors.PurplePrimary
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.width(68.dp)
                                            )
                                            Text("day(s)", color = AddTxColors.TextSecondary, fontSize = 13.sp)
                                        }
                                    }
                                    RecurrenceFrequency.WEEKLY -> {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            WeekdayLabels.forEachIndexed { idx, letter ->
                                                val sel = idx in selectedWeekdays
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(if (sel) AddTxColors.PurplePrimary else AddTxColors.Secondary)
                                                        .border(1.dp, if (sel) AddTxColors.PurplePrimary else AddTxColors.Border, CircleShape)
                                                        .clickable {
                                                            selectedWeekdays = if (sel && selectedWeekdays.size > 1) selectedWeekdays - idx else selectedWeekdays + idx
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(letter, color = if (sel) AddTxColors.OnAccent else AddTxColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    RecurrenceFrequency.MONTHLY -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Day of month:", color = AddTxColors.TextSecondary, fontSize = 13.sp)
                                            var showDayMenu by remember { mutableStateOf(false) }
                                            Box {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = AddTxColors.Secondary,
                                                    border = BorderStroke(1.dp, AddTxColors.Border),
                                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { showDayMenu = true }
                                                ) {
                                                    Text("Day $monthlyDay", color = AddTxColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                                }
                                                DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
                                                    (1..31).forEach { d ->
                                                        DropdownMenuItem(text = { Text("Day $d") }, onClick = { monthlyDay = d; showDayMenu = false })
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecurrenceFrequency.YEARLY -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            var showM by remember { mutableStateOf(false) }
                                            var showD by remember { mutableStateOf(false) }
                                            Box {
                                                Surface(shape = RoundedCornerShape(10.dp), color = AddTxColors.Secondary, border = BorderStroke(1.dp, AddTxColors.Border), modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { showM = true }) {
                                                    Text(Month.of(yearlyMonth).getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH), color = AddTxColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                                }
                                                DropdownMenu(expanded = showM, onDismissRequest = { showM = false }) {
                                                    (1..12).forEach { m ->
                                                        DropdownMenuItem(text = { Text(Month.of(m).getDisplayName(JavaTextStyle.FULL, Locale.ENGLISH)) }, onClick = { yearlyMonth = m; showM = false })
                                                    }
                                                }
                                            }
                                            Box {
                                                Surface(shape = RoundedCornerShape(10.dp), color = AddTxColors.Secondary, border = BorderStroke(1.dp, AddTxColors.Border), modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { showD = true }) {
                                                    Text("Day $yearlyDay", color = AddTxColors.TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                                                }
                                                DropdownMenu(expanded = showD, onDismissRequest = { showD = false }) {
                                                    (1..31).forEach { d ->
                                                        DropdownMenuItem(text = { Text("Day $d") }, onClick = { yearlyDay = d; showD = false })
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    RecurrenceFrequency.CUSTOM -> Unit
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Ends", color = AddTxColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    RecurrenceEndMode.entries.forEach { mode ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { endMode = mode }) {
                                            RadioButton(
                                                selected = endMode == mode,
                                                onClick = { endMode = mode },
                                                colors = RadioButtonDefaults.colors(selectedColor = AddTxColors.PurplePrimary, unselectedColor = AddTxColors.TextSecondary),
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Text(mode.label, color = AddTxColors.TextPrimary, fontSize = 13.sp)
                                            if (mode == RecurrenceEndMode.ON_DATE && endMode == RecurrenceEndMode.ON_DATE) {
                                                Spacer(Modifier.width(10.dp))
                                                Surface(shape = RoundedCornerShape(8.dp), color = AddTxColors.Secondary, modifier = Modifier.clickable { showEndDatePicker = true }) {
                                                    Text(DateUtils.formatDisplay(endDate), color = AddTxColors.Green, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                                }
                                            } else if (mode == RecurrenceEndMode.AFTER_OCCURRENCES && endMode == RecurrenceEndMode.AFTER_OCCURRENCES) {
                                                Spacer(Modifier.width(10.dp))
                                                OutlinedTextField(
                                                    value = endOccurrences,
                                                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 3) endOccurrences = it },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    shape = RoundedCornerShape(8.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = AddTxColors.Secondary,
                                                        unfocusedContainerColor = AddTxColors.Secondary,
                                                        focusedBorderColor = AddTxColors.PurplePrimary,
                                                        unfocusedBorderColor = AddTxColors.Border,
                                                        focusedTextColor = AddTxColors.TextPrimary,
                                                        unfocusedTextColor = AddTxColors.TextPrimary,
                                                        cursorColor = AddTxColors.PurplePrimary
                                                    ),
                                                    modifier = Modifier.width(68.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5.5 Optional Budget Association (only on Spend tab when active budgets exist)
            if (activeTab == AddTxTab.SPEND && !isEditMode && budgets.isNotEmpty()) {
                val activeBudgets = remember(budgets) { budgets.filter { !it.isArchived } }
                if (activeBudgets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Link to Budget (Optional)",
                            color = AddTxColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val autoSel = selectedBudgetId == null
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (autoSel) AddTxColors.PurplePrimary.copy(alpha = 0.25f) else AddTxColors.Card,
                                border = BorderStroke(1.dp, if (autoSel) AddTxColors.PurplePrimary else AddTxColors.Border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedBudgetId = null }
                            ) {
                                Text(
                                    text = "Auto-match",
                                    color = if (autoSel) AddTxColors.TextPrimary else AddTxColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            activeBudgets.forEach { b ->
                                val sel = selectedBudgetId == b.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (sel) AddTxColors.PurplePrimary.copy(alpha = 0.25f) else AddTxColors.Card,
                                    border = BorderStroke(1.dp, if (sel) AddTxColors.PurplePrimary else AddTxColors.Border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedBudgetId = b.id
                                            selectedBudgetIsPersonalScope = !isSplitMode
                                        }
                                ) {
                                    Text(
                                        text = if (b.isPersonalBudget) b.name else "${b.name} (Event)",
                                        color = if (sel) AddTxColors.TextPrimary else AddTxColors.TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        val chosen = activeBudgets.firstOrNull { it.id == selectedBudgetId }
                        if (chosen != null && chosen.isGroupOrEventBudget) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(true to "Personal Event Expense", false to "Shared Group Expense").forEach { (isPers, label) ->
                                    val active = selectedBudgetIsPersonalScope == isPers
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) AddTxColors.Green.copy(alpha = 0.20f) else AddTxColors.Secondary,
                                        border = BorderStroke(1.dp, if (active) AddTxColors.Green else AddTxColors.Border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedBudgetIsPersonalScope = isPers
                                                isSplitMode = !isPers
                                            }
                                    ) {
                                        Text(
                                            label,
                                            color = if (active) AddTxColors.Green else AddTxColors.TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Description
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Description", color = AddTxColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("e.g. Veg lunch, Groceries", color = AddTxColors.TextSecondary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AddTxColors.Card,
                        unfocusedContainerColor = AddTxColors.Card,
                        focusedBorderColor = AddTxColors.PurplePrimary,
                        unfocusedBorderColor = AddTxColors.Border,
                        focusedTextColor = AddTxColors.TextPrimary,
                        unfocusedTextColor = AddTxColors.TextPrimary,
                        focusedPlaceholderColor = AddTxColors.TextSecondary,
                        unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                        cursorColor = AddTxColors.PurplePrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(6.dp))
        }

        // 7. Sticky Bottom Save Actions + pinned validation/success banner!
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(com.finsche.app.core.theme.LocalLiquidGlassTokens.current.strongFillTop)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AddTxColors.Error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AddTxColors.Error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(err, color = AddTxColors.Error, fontSize = 12.5.sp, modifier = Modifier.padding(10.dp))
                }
            }
            successBanner?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AddTxColors.Green.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AddTxColors.Green.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AddTxColors.Green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(msg, color = AddTxColors.Green, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            val primaryLabel = if (isEditMode) {
                when (activeTab) {
                    AddTxTab.SPEND -> "Update Expense"
                    AddTxTab.INCOME -> "Update Income"
                    AddTxTab.SAVINGS -> "Update Savings"
                    AddTxTab.LEND_OWE -> if (isLentMode) "Update I Lent" else "Update I Borrowed"
                }
            } else {
                when (activeTab) {
                    AddTxTab.SPEND -> "Save Expense"
                    AddTxTab.INCOME -> "Save Income"
                    AddTxTab.SAVINGS -> "Save Savings"
                    AddTxTab.LEND_OWE -> if (isLentMode) "Save I Lent" else "Save I Borrowed"
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(AddTxColors.Green, AddTxColors.GreenDark)))
                    .clickable(enabled = !isSaving) { performSave(addAnother = false) },
                contentAlignment = Alignment.Center
            ) {
                Text(if (isSaving) "Saving..." else primaryLabel, color = AddTxColors.GreenOn, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            if (!isEditMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.2.dp, AddTxColors.PurplePrimary, RoundedCornerShape(16.dp))
                        .clickable(enabled = !isSaving) { performSave(addAnother = true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save & Add Another", color = AddTxColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Partial / Full Repayment Dialog
    repayDebtTarget?.let { debt ->
        var repayText by remember(debt) {
            mutableStateOf(
                if (debt.amount % 1.0 == 0.0) debt.amount.toLong().toString()
                else String.format(Locale.US, "%.2f", debt.amount)
            )
        }
        var repayNotes by remember(debt) { mutableStateOf("") }
        var repayErr by remember(debt) { mutableStateOf<String?>(null) }
        val isReceive = debt.direction == SettlementDirection.RECEIVE
        AlertDialog(
            onDismissRequest = { repayDebtTarget = null },
            containerColor = AddTxColors.Card,
            titleContentColor = AddTxColors.TextPrimary,
            textContentColor = AddTxColors.TextSecondary,
            title = { Text(if (isReceive) "Record Repayment Received" else "Record Repayment Paid", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${debt.personMember.displayName} · Outstanding: ${CurrencyFormatter.format(debt.amount, prefs.currencySymbol)}",
                        color = if (isReceive) AddTxColors.Green else AddTxColors.Error,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = repayText,
                        onValueChange = { repayText = CurrencyFormatter.sanitizeDecimalInput(it); repayErr = null },
                        label = { Text("Amount (${prefs.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AddTxColors.Secondary,
                            unfocusedContainerColor = AddTxColors.Secondary,
                            focusedBorderColor = AddTxColors.PurplePrimary,
                            unfocusedBorderColor = AddTxColors.Border,
                            focusedTextColor = AddTxColors.TextPrimary,
                            unfocusedTextColor = AddTxColors.TextPrimary,
                            focusedLabelColor = AddTxColors.PurplePrimary,
                            unfocusedLabelColor = AddTxColors.TextSecondary,
                            focusedPlaceholderColor = AddTxColors.TextSecondary,
                            unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                            cursorColor = AddTxColors.PurplePrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = repayNotes,
                        onValueChange = { repayNotes = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AddTxColors.Secondary,
                            unfocusedContainerColor = AddTxColors.Secondary,
                            focusedBorderColor = AddTxColors.PurplePrimary,
                            unfocusedBorderColor = AddTxColors.Border,
                            focusedTextColor = AddTxColors.TextPrimary,
                            unfocusedTextColor = AddTxColors.TextPrimary,
                            focusedLabelColor = AddTxColors.PurplePrimary,
                            unfocusedLabelColor = AddTxColors.TextSecondary,
                            focusedPlaceholderColor = AddTxColors.TextSecondary,
                            unfocusedPlaceholderColor = AddTxColors.TextSecondary,
                            cursorColor = AddTxColors.PurplePrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    repayErr?.let { Text(it, color = AddTxColors.Error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = repayText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            repayErr = "Enter a valid repayment amount"
                            return@Button
                        }
                        viewModel.recordRepayment(
                            debt = debt,
                            amount = amt,
                            notes = repayNotes,
                            onSuccess = {
                                repayDebtTarget = null
                                successBanner = "Repayment recorded & balance updated"
                            },
                            onFailure = { repayErr = it }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AddTxColors.Green, contentColor = AddTxColors.GreenOn),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Confirm", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { repayDebtTarget = null }) { Text("Cancel", color = AddTxColors.TextSecondary) }
            }
        )
    }

    if (showDueDatePicker) {
        val initialMillis = (lendDueDate ?: selectedDate.plusDays(7)).toEpochDay() * 86_400_000L
        val dpState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        lendDueDate = LocalDate.ofEpochDay(millis / 86_400_000L)
                    }
                    showDueDatePicker = false
                }) { Text("Set", color = AddTxColors.Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel", color = AddTxColors.TextSecondary) }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    if (showCategoryPicker) {
        DarkCategoryPickerSheet(
            isExpenseMode = activeTab == AddTxTab.SPEND,
            dbCategories = matchingDbCategories,
            frequentCategoryNames = frequentCategoryNames,
            currentSelection = currentCategory,
            onSelect = { sel ->
                when (activeTab) {
                    AddTxTab.SPEND -> spendCategory = sel
                    AddTxTab.INCOME -> incomeCategory = sel
                    AddTxTab.SAVINGS -> savingsCategory = sel
                    AddTxTab.LEND_OWE -> Unit
                }
            },
            onCreateCategory = { name, parentId, iconName, colorHex ->
                val catType = when (activeTab) {
                    AddTxTab.SPEND -> CategoryType.EXPENSE
                    AddTxTab.INCOME -> CategoryType.INCOME
                    AddTxTab.SAVINGS -> CategoryType.SAVING
                    AddTxTab.LEND_OWE -> CategoryType.EXPENSE
                }
                viewModel.saveCustomCategory(name = name, type = catType, parentId = parentId, iconName = iconName, colorHex = colorHex)
            },
            onCreateParentWithSubs = { parentName, iconName, colorHex, subs ->
                val catType = when (activeTab) {
                    AddTxTab.SPEND -> CategoryType.EXPENSE
                    AddTxTab.INCOME -> CategoryType.INCOME
                    AddTxTab.SAVINGS -> CategoryType.SAVING
                    AddTxTab.LEND_OWE -> CategoryType.EXPENSE
                }
                viewModel.createParentWithSubcategories(parentName, catType, iconName, colorHex, subs)
            },
            onUpdateCategory = { id, newName, iconName, colorHex, parentId ->
                viewModel.updateCategoryDetails(id, newName, iconName, colorHex, parentId)
            },
            onReorderCategories = { ids ->
                viewModel.reorderCategories(ids)
            },
            onDeleteCategory = { id ->
                viewModel.deleteCustomCategory(id)
            },
            subtitleText = when (activeTab) {
                AddTxTab.SPEND -> "Choose a category for this expense."
                AddTxTab.INCOME -> "Choose a category for this income."
                AddTxTab.SAVINGS -> "Choose a category for this saving."
                AddTxTab.LEND_OWE -> "Choose a category."
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcEpochMillis(selectedDate))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { selectedDate = DateUtils.fromUtcEpochMillis(it) }
                    showDatePicker = false
                }) { Text("OK", color = AddTxColors.Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.toUtcEpochMillis(endDate))
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { endDate = DateUtils.fromUtcEpochMillis(it) }
                    showEndDatePicker = false
                }) { Text("OK", color = AddTxColors.Green, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
