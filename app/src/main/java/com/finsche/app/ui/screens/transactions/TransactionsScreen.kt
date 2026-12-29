package com.finsche.app.ui.screens.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.R
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.core.util.DateUtils
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.LendOweItem
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.categoryIconForName
import com.finsche.app.ui.screens.home.FinanceViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private enum class TxFilterTab(val label: String, val icon: ImageVector) {
    ALL("All", Icons.AutoMirrored.Rounded.ReceiptLong),
    INCOME("Income", Icons.Rounded.Download),
    EXPENSES("Expenses", Icons.Rounded.Restaurant),
    SAVINGS("Savings", Icons.Rounded.Savings),
    LEND_OWE("Lent / Borrowed", Icons.Rounded.SwapHoriz)
}

private enum class LendOweFilterChip(val label: String) {
    ALL("All"),
    LENT("Lent"),
    OWE("Borrowed"),
    PENDING("Pending"),
    SETTLED("Settled")
}

private enum class DateRangePreset(val label: String) {
    ALL_TIME("All Time"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month")
}

private fun matchesDateRange(date: LocalDate, preset: DateRangePreset): Boolean {
    val today = LocalDate.now()
    return when (preset) {
        DateRangePreset.ALL_TIME -> true
        DateRangePreset.THIS_WEEK -> !date.isBefore(today.with(DayOfWeek.MONDAY))
        DateRangePreset.THIS_MONTH -> YearMonth.from(date) == YearMonth.now()
        DateRangePreset.LAST_MONTH -> YearMonth.from(date) == YearMonth.now().minusMonths(1)
    }
}

private fun dateGroupLabel(date: LocalDate): String {
    val today = LocalDate.now()
    val startOfWeek = today.with(DayOfWeek.MONDAY)
    return when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        !date.isBefore(startOfWeek) -> "This Week"
        else -> "Earlier"
    }
}

private fun lendOweGroupLabel(date: LocalDate): String =
    if (YearMonth.from(date) == YearMonth.now()) "This Month" else "Earlier"

/**
 * Complete dark-mode Transactions page redesign featuring:
 * - Header with FINSCHE branding, back arrow, search & filter icons
 * - 5 animated filter tabs: All, Income, Expenses, Savings, Lend / Owe
 * - Chronological grouped rows (Today, Yesterday, This Week, Earlier)
 * - Dedicated Lend / Owe dashboard (I Will Receive / I Need to Pay summary cards,
 *   5 filter chips, direct lent / borrowed / shared expense rows, + Add Lend / Owe button)
 * - Read-only Details bottom sheet first with three-dot Edit / Delete menu
 */
@Composable
fun TransactionsScreen(
    viewModel: FinanceViewModel,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    showFab: Boolean = true,
    onOpenAddTransaction: () -> Unit = {},
    onOpenAddLendOwe: () -> Unit = onOpenAddTransaction,
    onEditTransaction: (FinscheTransaction) -> Unit = {},
    onEditLendOwe: (LendOweItem) -> Unit = {},
    initialTabName: String? = null,
    initialLendFilterName: String? = null
) {
    val transactions by viewModel.transactions.collectAsState()
    val lendOweDashboard by viewModel.lendOweDashboard.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    val startTab = remember(initialTabName) {
        when (initialTabName?.uppercase()) {
            "INCOME" -> TxFilterTab.INCOME
            "EXPENSES" -> TxFilterTab.EXPENSES
            "SAVINGS" -> TxFilterTab.SAVINGS
            "LEND_OWE" -> TxFilterTab.LEND_OWE
            else -> TxFilterTab.ALL
        }
    }
    val startLendFilter = remember(initialLendFilterName) {
        when (initialLendFilterName?.uppercase()) {
            "LENT" -> LendOweFilterChip.LENT
            "OWE", "BORROWED" -> LendOweFilterChip.OWE
            "PENDING" -> LendOweFilterChip.PENDING
            "SETTLED" -> LendOweFilterChip.SETTLED
            else -> LendOweFilterChip.ALL
        }
    }

    var activeTab by remember(startTab) { mutableStateOf(startTab) }
    var lendFilter by remember(startLendFilter) { mutableStateOf(startLendFilter) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }

    // Advanced filter state
    var datePreset by remember { mutableStateOf(DateRangePreset.ALL_TIME) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var statusFilter by remember { mutableStateOf<LendOweStatus?>(null) }

    // Details bottom sheets (read-only first!)
    var selectedTxForDetails by remember { mutableStateOf<FinscheTransaction?>(null) }
    var selectedLendOweForDetails by remember { mutableStateOf<LendOweItem?>(null) }
    var fallbackEditTransfer by remember { mutableStateOf<FinscheTransaction?>(null) }

    val activeFilterCount = listOfNotNull(
        datePreset.takeIf { it != DateRangePreset.ALL_TIME },
        selectedCategoryFilter,
        statusFilter
    ).size

    val lendOweByGroupExpenseId = remember(lendOweDashboard.items) {
        lendOweDashboard.items.associateBy { it.groupExpenseId }
    }
    val recurringById = remember(recurringRules) {
        recurringRules.associateBy { it.id }
    }

    // Filtered standard transactions
    val filteredTransactions = remember(transactions, activeTab, searchQuery, datePreset, selectedCategoryFilter, lendOweByGroupExpenseId) {
        val q = searchQuery.trim()
        transactions.filter { tx ->
            val matchesTab = when (activeTab) {
                TxFilterTab.ALL -> true
                TxFilterTab.INCOME -> tx.type == TransactionType.INCOME
                TxFilterTab.EXPENSES -> tx.type == TransactionType.EXPENSE
                TxFilterTab.SAVINGS -> tx.type == TransactionType.SAVING
                TxFilterTab.LEND_OWE -> false
            }
            if (!matchesTab) return@filter false
            if (!matchesDateRange(tx.date, datePreset)) return@filter false
            if (selectedCategoryFilter != null && !tx.categoryName.equals(selectedCategoryFilter, ignoreCase = true)) {
                return@filter false
            }
            if (q.isNotBlank()) {
                val linkedParticipants = tx.groupExpenseId?.let { lendOweByGroupExpenseId[it]?.counterpartySummary }.orEmpty()
                val hit = tx.title.contains(q, ignoreCase = true) ||
                    tx.categoryName.contains(q, ignoreCase = true) ||
                    tx.notes.contains(q, ignoreCase = true) ||
                    tx.counterparty?.contains(q, ignoreCase = true) == true ||
                    linkedParticipants.contains(q, ignoreCase = true)
                if (!hit) return@filter false
            }
            true
        }
    }

    // Filtered Lend / Owe records
    val filteredLendOweItems = remember(lendOweDashboard.items, lendFilter, searchQuery, datePreset, selectedCategoryFilter, statusFilter) {
        val q = searchQuery.trim()
        lendOweDashboard.items.filter { item ->
            val matchesChip = when (lendFilter) {
                LendOweFilterChip.ALL -> true
                LendOweFilterChip.LENT -> item.kind == LendOweKind.DIRECT_LENT || item.kind == LendOweKind.SHARED_EXPENSE
                LendOweFilterChip.OWE -> item.kind == LendOweKind.DIRECT_OWE
                LendOweFilterChip.PENDING -> item.status != LendOweStatus.SETTLED
                LendOweFilterChip.SETTLED -> item.status == LendOweStatus.SETTLED
            }
            if (!matchesChip) return@filter false
            if (!matchesDateRange(item.date, datePreset)) return@filter false
            if (selectedCategoryFilter != null && !item.categoryName.equals(selectedCategoryFilter, ignoreCase = true)) {
                return@filter false
            }
            if (statusFilter != null && item.status != statusFilter) return@filter false
            if (q.isNotBlank()) {
                val namesHit = item.participants.any { it.member.displayName.contains(q, ignoreCase = true) }
                val hit = item.title.contains(q, ignoreCase = true) ||
                    item.categoryName.contains(q, ignoreCase = true) ||
                    item.counterpartySummary.contains(q, ignoreCase = true) ||
                    item.primaryPersonName.contains(q, ignoreCase = true) ||
                    namesHit
                if (!hit) return@filter false
            }
            true
        }
    }

    val groupedTxs = remember(filteredTransactions) {
        val order = listOf("Today", "Yesterday", "This Week", "Earlier")
        filteredTransactions
            .groupBy { dateGroupLabel(it.date) }
            .entries
            .sortedBy { order.indexOf(it.key).let { idx -> if (idx == -1) 99 else idx } }
    }

    val groupedLendOwe = remember(filteredLendOweItems) {
        val order = listOf("This Month", "Earlier")
        filteredLendOweItems
            .groupBy { lendOweGroupLabel(it.date) }
            .entries
            .sortedBy { order.indexOf(it.key).let { idx -> if (idx == -1) 99 else idx } }
    }

    val availableCategoryNames = remember(categories, transactions) {
        (categories.filter { it.parentId == null }.map { it.name } + transactions.map { it.categoryName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TxDarkColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header with FINSCHE branding, back arrow, Search & Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(TxDarkColors.Secondary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = TxDarkColors.TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Image(
                    painter = painterResource(id = R.drawable.finsche_logo_icon),
                    contentDescription = "Finsche",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transactions",
                        color = TxDarkColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Your money in one place",
                        color = TxDarkColors.TextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (searchVisible) TxDarkColors.Purple.copy(alpha = 0.28f) else TxDarkColors.Secondary)
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = if (searchVisible) TxDarkColors.TextPrimary else TxDarkColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box {
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (activeFilterCount > 0) TxDarkColors.Purple.copy(alpha = 0.28f) else TxDarkColors.Secondary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filter",
                            tint = if (activeFilterCount > 0) TxDarkColors.TextPrimary else TxDarkColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (activeFilterCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(TxDarkColors.Green),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeFilterCount.toString(),
                                color = Color(0xFF052016),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Expandable Search Bar
            AnimatedVisibility(
                visible = searchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search title, category, description, or people",
                            color = TxDarkColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TxDarkColors.TextSecondary)
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TxDarkColors.TextSecondary)
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = TxDarkColors.Card,
                        unfocusedContainerColor = TxDarkColors.Card,
                        focusedBorderColor = TxDarkColors.Purple,
                        unfocusedBorderColor = TxDarkColors.Border,
                        focusedTextColor = TxDarkColors.TextPrimary,
                        unfocusedTextColor = TxDarkColors.TextPrimary,
                        focusedPlaceholderColor = TxDarkColors.TextSecondary,
                        unfocusedPlaceholderColor = TxDarkColors.TextSecondary,
                        cursorColor = TxDarkColors.Purple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            // 2. Five Filter Tabs (All, Income, Expenses, Savings, Lend / Owe) — all 5 visible at once
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TxDarkColors.Card,
                border = BorderStroke(1.dp, TxDarkColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TxFilterTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (selected) {
                                        Modifier
                                            .background(Brush.verticalGradient(listOf(TxDarkColors.PurpleStart, TxDarkColors.PurpleEnd)))
                                            .border(1.dp, TxDarkColors.Purple, RoundedCornerShape(12.dp))
                                    } else Modifier
                                )
                                .clickable { activeTab = tab }
                                .padding(vertical = 8.dp, horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) TxDarkColors.OnAccent else TxDarkColors.TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = tab.label,
                                    color = if (selected) TxDarkColors.OnAccent else TxDarkColors.TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Body Content: Standard Chronological List OR Dedicated Lend / Owe Screen
            if (activeTab == TxFilterTab.LEND_OWE) {
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Explicit 2x2 summary grid: Total Lent/Borrowed & Pending Receive/Repay
                        item(key = "lend_summary") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LendOweSummaryCard(
                                        title = "Total Money Lent",
                                        amount = CurrencyFormatter.format(lendOweDashboard.totalMoneyLent, prefs.currencySymbol),
                                        subtitle = "Explicitly lent",
                                        accent = TxDarkColors.Green,
                                        icon = Icons.Rounded.ArrowUpward,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LendOweSummaryCard(
                                        title = "Total Money Borrowed",
                                        amount = CurrencyFormatter.format(lendOweDashboard.totalMoneyBorrowed, prefs.currencySymbol),
                                        subtitle = "Explicitly borrowed",
                                        accent = TxDarkColors.Coral,
                                        icon = Icons.Rounded.ArrowDownward,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LendOweSummaryCard(
                                        title = "Pending to Receive",
                                        amount = CurrencyFormatter.format(lendOweDashboard.willReceiveTotal, prefs.currencySymbol),
                                        subtitle = if (lendOweDashboard.willReceivePeopleCount == 1) "From 1 person"
                                        else "From ${lendOweDashboard.willReceivePeopleCount} people",
                                        accent = TxDarkColors.Green,
                                        icon = Icons.Rounded.ArrowDownward,
                                        modifier = Modifier.weight(1f)
                                    )
                                    LendOweSummaryCard(
                                        title = "Pending to Repay",
                                        amount = CurrencyFormatter.format(lendOweDashboard.needToPayTotal, prefs.currencySymbol),
                                        subtitle = if (lendOweDashboard.needToPayPeopleCount == 1) "To 1 person"
                                        else "To ${lendOweDashboard.needToPayPeopleCount} people",
                                        accent = TxDarkColors.Coral,
                                        icon = Icons.Rounded.ArrowUpward,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Five Lend / Owe filter chips
                        item(key = "lend_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 4.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LendOweFilterChip.entries.forEach { chip ->
                                    val sel = lendFilter == chip
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (sel) TxDarkColors.Purple.copy(alpha = 0.28f) else TxDarkColors.Card,
                                        border = BorderStroke(1.dp, if (sel) TxDarkColors.Purple else TxDarkColors.Border),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { lendFilter = chip }
                                    ) {
                                        Text(
                                            text = chip.label,
                                            color = if (sel) TxDarkColors.TextPrimary else TxDarkColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (groupedLendOwe.isEmpty()) {
                            item(key = "lend_empty") {
                                DarkEmptyState(
                                    icon = Icons.Rounded.SwapHoriz,
                                    title = "No Lent / Borrowed records",
                                    subtitle = "Tap + Add Lent / Borrowed below to explicitly record money lent or borrowed."
                                )
                            }
                        } else {
                            groupedLendOwe.forEach { (groupTitle, itemsInGroup) ->
                                item(key = "lo_hdr_$groupTitle") {
                                    Text(
                                        text = groupTitle,
                                        color = TxDarkColors.TextSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                items(itemsInGroup, key = { it.groupExpenseId }) { item ->
                                    LendOweRowCard(
                                        item = item,
                                        currencySymbol = prefs.currencySymbol,
                                        onClick = { selectedLendOweForDetails = item }
                                    )
                                }
                            }
                        }
                    }

                    // Prominent full-width + Add Lend / Owe bottom CTA
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TxDarkColors.SheetBackground)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.horizontalGradient(listOf(TxDarkColors.PurpleStart, TxDarkColors.PurpleEnd)))
                                .clickable(onClick = onOpenAddLendOwe),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = TxDarkColors.OnAccent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Add Lent / Borrowed",
                                    color = TxDarkColors.OnAccent,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = if (showFab) 96.dp else 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (groupedTxs.isEmpty()) {
                        item(key = "tx_empty") {
                            DarkEmptyState(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "No matching transactions",
                                subtitle = "Try another filter or add a new transaction."
                            )
                        }
                    } else {
                        groupedTxs.forEach { (groupTitle, itemsInGroup) ->
                            item(key = "hdr_$groupTitle") {
                                Text(
                                    text = groupTitle,
                                    color = TxDarkColors.TextSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(itemsInGroup, key = { it.id }) { tx ->
                                DarkTransactionRowCard(
                                    tx = tx,
                                    currencySymbol = prefs.currencySymbol,
                                    onClick = { selectedTxForDetails = tx }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Standard FAB only on non-Lend/Owe tabs (Lend/Owe has full-width + Add Lend / Owe button)
        if (showFab && activeTab != TxFilterTab.LEND_OWE) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 22.dp)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(TxDarkColors.PurpleStart, TxDarkColors.PurpleEnd)))
                    .clickable(onClick = onOpenAddTransaction),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Transaction", tint = TxDarkColors.OnAccent, modifier = Modifier.size(28.dp))
            }
        }
    }

    // Read-only Transaction Details Sheet
    selectedTxForDetails?.let { tx ->
        val matchingLo = tx.groupExpenseId?.let { lendOweByGroupExpenseId[it] }
        val matchingRec = tx.recurringId?.let { recurringById[it] }
        TransactionDetailsSheet(
            transaction = tx,
            matchingLendOweItem = matchingLo,
            recurringRule = matchingRec,
            viewModel = viewModel,
            onEdit = { toEdit ->
                if (toEdit.type == TransactionType.TRANSFER_IN || toEdit.type == TransactionType.TRANSFER_OUT) {
                    fallbackEditTransfer = toEdit
                } else {
                    onEditTransaction(toEdit)
                }
            },
            onDismiss = { selectedTxForDetails = null }
        )
    }

    // Read-only Lend / Owe Details Sheet
    selectedLendOweForDetails?.let { item ->
        LendOweDetailsSheet(
            item = item,
            viewModel = viewModel,
            onEdit = { toEdit -> onEditLendOwe(toEdit) },
            onDismiss = { selectedLendOweForDetails = null }
        )
    }

    // Legacy transfer edit fallback (preserves transfer editing without leaving a Transfer tab)
    fallbackEditTransfer?.let { tx ->
        EditTransactionSheet(
            transaction = tx,
            viewModel = viewModel,
            onDismiss = { fallbackEditTransfer = null }
        )
    }

    if (showFilterSheet) {
        TxFilterBottomSheet(
            datePreset = datePreset,
            selectedCategory = selectedCategoryFilter,
            statusFilter = statusFilter,
            showStatusSection = activeTab == TxFilterTab.LEND_OWE,
            categoryNames = availableCategoryNames,
            onApply = { preset, cat, status ->
                datePreset = preset
                selectedCategoryFilter = cat
                statusFilter = status
                showFilterSheet = false
            },
            onReset = {
                datePreset = DateRangePreset.ALL_TIME
                selectedCategoryFilter = null
                statusFilter = null
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun DarkTransactionRowCard(
    tx: FinscheTransaction,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val isIncome = tx.type == TransactionType.INCOME || tx.type == TransactionType.SETTLEMENT_IN
    val isSaving = tx.type == TransactionType.SAVING
    val isExpense = tx.type == TransactionType.EXPENSE || tx.type == TransactionType.SETTLEMENT_OUT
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
    val iconTint = categoryColorForName(tx.categoryName)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TxDarkColors.Card,
        border = BorderStroke(1.dp, TxDarkColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconForName(tx.subcategoryName ?: tx.categoryName),
                    contentDescription = tx.categoryName,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    color = TxDarkColors.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val subtitle = buildString {
                    append(DateUtils.formatShort(tx.date))
                    if (tx.notes.isNotBlank() && !tx.notes.equals(tx.title, ignoreCase = true)) {
                        append(" · ")
                        append(tx.notes)
                    } else if (!tx.categoryName.equals(tx.title, ignoreCase = true)) {
                        append(" · ")
                        append(tx.categoryName)
                    }
                }
                Text(
                    text = subtitle,
                    color = TxDarkColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$prefix${CurrencyFormatter.format(tx.amount, currencySymbol)}",
                color = amountColor,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = TxDarkColors.TextSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LendOweSummaryCard(
    title: String,
    amount: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = TxDarkColors.Card,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = TxDarkColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = amount,
                color = accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TxDarkColors.TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LendOweRowCard(
    item: LendOweItem,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val isOwe = item.kind == LendOweKind.DIRECT_OWE
    val accent = when {
        item.status == LendOweStatus.SETTLED -> TxDarkColors.Green
        isOwe -> TxDarkColors.Coral
        else -> TxDarkColors.Green
    }
    val rowIcon = when (item.kind) {
        LendOweKind.DIRECT_LENT -> Icons.Rounded.ArrowUpward
        LendOweKind.DIRECT_OWE -> Icons.Rounded.ArrowDownward
        LendOweKind.SHARED_EXPENSE -> Icons.Rounded.Group
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TxDarkColors.Card,
        border = BorderStroke(1.dp, TxDarkColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(rowIcon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    color = TxDarkColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = buildString {
                    append(DateUtils.formatShort(item.date))
                    item.dueDate?.let { append(" · Due ${DateUtils.formatShort(it)}") }
                }
                Text(
                    text = metaLine,
                    color = TxDarkColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.kind == LendOweKind.SHARED_EXPENSE && item.userShare >= 0.01) {
                    Text(
                        text = "${CurrencyFormatter.format(item.userShare, currencySymbol)} your share",
                        color = TxDarkColors.Violet,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val amountLabel = when {
                    item.status == LendOweStatus.SETTLED -> CurrencyFormatter.format(item.totalAmount, currencySymbol)
                    isOwe -> "${CurrencyFormatter.format(item.outstandingAmount, currencySymbol)} to pay"
                    else -> "${CurrencyFormatter.format(item.outstandingAmount, currencySymbol)} to receive"
                }
                Text(
                    text = amountLabel,
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                StatusBadgePill(item.status)
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = TxDarkColors.TextSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DarkEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = TxDarkColors.Card,
        border = BorderStroke(1.dp, TxDarkColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(TxDarkColors.Purple.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = TxDarkColors.Violet, modifier = Modifier.size(26.dp))
            }
            Text(title, color = TxDarkColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TxDarkColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TxFilterBottomSheet(
    datePreset: DateRangePreset,
    selectedCategory: String?,
    statusFilter: LendOweStatus?,
    showStatusSection: Boolean,
    categoryNames: List<String>,
    onApply: (DateRangePreset, String?, LendOweStatus?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftPreset by remember { mutableStateOf(datePreset) }
    var draftCategory by remember { mutableStateOf(selectedCategory) }
    var draftStatus by remember { mutableStateOf(statusFilter) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TxDarkColors.SheetBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filter Transactions", color = TxDarkColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onReset) {
                    Text("Reset", color = TxDarkColors.Coral, fontWeight = FontWeight.SemiBold)
                }
            }

            Text("Date Range", color = TxDarkColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = draftPreset == preset,
                        onClick = { draftPreset = preset },
                        label = { Text(preset.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TxDarkColors.Purple.copy(alpha = 0.28f),
                            selectedLabelColor = TxDarkColors.TextPrimary,
                            containerColor = TxDarkColors.Secondary,
                            labelColor = TxDarkColors.TextSecondary
                        )
                    )
                }
            }

            if (categoryNames.isNotEmpty()) {
                Text("Category", color = TxDarkColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = draftCategory == null,
                        onClick = { draftCategory = null },
                        label = { Text("All Categories", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TxDarkColors.Purple.copy(alpha = 0.28f),
                            selectedLabelColor = TxDarkColors.TextPrimary,
                            containerColor = TxDarkColors.Secondary,
                            labelColor = TxDarkColors.TextSecondary
                        )
                    )
                    categoryNames.forEach { cat ->
                        FilterChip(
                            selected = draftCategory.equals(cat, ignoreCase = true),
                            onClick = { draftCategory = if (draftCategory.equals(cat, ignoreCase = true)) null else cat },
                            label = { Text(cat, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TxDarkColors.Purple.copy(alpha = 0.28f),
                                selectedLabelColor = TxDarkColors.TextPrimary,
                                containerColor = TxDarkColors.Secondary,
                                labelColor = TxDarkColors.TextSecondary
                            )
                        )
                    }
                }
            }

            if (showStatusSection) {
                Text("Repayment Status", color = TxDarkColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = draftStatus == null,
                        onClick = { draftStatus = null },
                        label = { Text("Any", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TxDarkColors.Purple.copy(alpha = 0.28f),
                            selectedLabelColor = TxDarkColors.TextPrimary,
                            containerColor = TxDarkColors.Secondary,
                            labelColor = TxDarkColors.TextSecondary
                        )
                    )
                    LendOweStatus.entries.forEach { st ->
                        FilterChip(
                            selected = draftStatus == st,
                            onClick = { draftStatus = if (draftStatus == st) null else st },
                            label = { Text(st.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = statusColor(st).copy(alpha = 0.24f),
                                selectedLabelColor = TxDarkColors.TextPrimary,
                                containerColor = TxDarkColors.Secondary,
                                labelColor = TxDarkColors.TextSecondary
                            )
                        )
                    }
                }
            }

            Button(
                onClick = { onApply(draftPreset, draftCategory, draftStatus) },
                colors = ButtonDefaults.buttonColors(containerColor = TxDarkColors.Green, contentColor = Color(0xFF052016)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Apply Filters", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
