package com.finsche.app.ui.screens.budget

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.BudgetPeriod
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.domain.model.EventCategory
import com.finsche.app.ui.components.FinscheSubTopBar
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.screens.transactions.DatePickerField
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateBudgetScreen(
    viewModel: BudgetViewModel,
    initialMode: String = "GROUP",
    editBudgetId: String? = null,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val error by viewModel.error.collectAsState()
    val dbExpenseCategories by viewModel.expenseCategories.collectAsState()
    val isEditMode = !editBudgetId.isNullOrBlank()
    val editingBudgetFlow = remember(editBudgetId) {
        if (editBudgetId.isNullOrBlank()) null else viewModel.observeBudgetDetail(editBudgetId)
    }
    val editingDetail by (editingBudgetFlow?.collectAsState(initial = BudgetDetailUiState())
        ?: remember { mutableStateOf(BudgetDetailUiState()) })
    var editHydrated by remember(editBudgetId) { mutableStateOf(false) }

    var isPersonalMode by remember(initialMode) { mutableStateOf(initialMode.equals("PERSONAL", ignoreCase = true)) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var allocatedText by remember { mutableStateOf("") }
    var myPersonalAllocatedText by remember { mutableStateOf("") }
    var eventCategory by remember { mutableStateOf(EventCategory.TRIP) }
    var period by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    var repeatBudget by remember { mutableStateOf(true) }
    var startDate by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var endDate by remember { mutableStateOf(LocalDate.now().withDayOfMonth(LocalDate.now().lengthOfMonth())) }

    val personalCatChoices = remember(dbExpenseCategories) {
        val fromDb = dbExpenseCategories.filter { it.parentId == null }.map { it.name }
        if (fromDb.isNotEmpty()) fromDb.distinct()
        else listOf("Food", "Groceries", "Personal Care", "Transport", "Shopping", "Entertainment", "Bills", "House", "Health", "Others")
    }
    val selectedCategories = remember { mutableStateListOf<String>() }

    var participantInput by remember { mutableStateOf("") }
    var participantBudgetInput by remember { mutableStateOf("") }
    val participants = remember { mutableStateListOf<String>() }
    val participantBudgets = remember { mutableStateMapOf<String, Double>() }
    var localError by remember { mutableStateOf<String?>(null) }

    // One-shot hydration when editing an existing budget
    LaunchedEffect(editingDetail.budget, editHydrated) {
        val existing = editingDetail.budget ?: return@LaunchedEffect
        if (!isEditMode || editHydrated) return@LaunchedEffect
        val fmtAmt: (Double) -> String = { v ->
            if (v % 1.0 == 0.0) v.toLong().toString()
            else String.format(java.util.Locale.US, "%.2f", v)
        }
        isPersonalMode = existing.isPersonalBudget
        name = existing.name
        description = existing.description
        allocatedText = fmtAmt(existing.totalAllocated)
        myPersonalAllocatedText = if (existing.personalAllocated > 0) fmtAmt(existing.personalAllocated) else ""
        period = existing.period
        repeatBudget = existing.repeatEnabled
        startDate = existing.startDate
        endDate = existing.endDate
        eventCategory = EventCategory.entries.firstOrNull {
            it.label.equals(existing.eventCategory, ignoreCase = true)
        } ?: when (existing.type) {
            BudgetType.TRAVEL -> EventCategory.TRIP
            BudgetType.EVENT -> EventCategory.CELEBRATION
            else -> EventCategory.CUSTOM
        }
        selectedCategories.clear()
        selectedCategories.addAll(existing.categoryNames)
        editHydrated = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        FinscheSubTopBar(
            title = when {
                isEditMode && isPersonalMode -> "Edit Personal Budget"
                isEditMode -> "Edit Group / Event Budget"
                isPersonalMode -> "New Personal Budget"
                else -> "New Group / Event Budget"
            },
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Dual Mode Toggle (hidden in Edit Mode so budget type remains consistent)
            if (!isEditMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, FinscheAdaptiveColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(true to "Personal Budget", false to "Group & Event").forEach { (personal, label) ->
                            val active = isPersonalMode == personal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) (if (personal) FinscheTeal else FinschePurplePrimary) else Color.Transparent)
                                    .clickable { isPersonalMode = personal }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (active) FinscheWhite else FinscheAdaptiveColors.subText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; localError = null },
                label = { Text(if (isPersonalMode) "Budget Name (e.g., Monthly Food) *" else "Event Name (e.g., Goa Trip) *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isPersonalMode) {
                // Personal Expense Categories (matches Transactions automatically!)
                Column {
                    Text("Match Expense Category *", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Text(
                        "Expenses added in Transactions with these categories update this budget automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        personalCatChoices.forEach { cat ->
                            val active = cat in selectedCategories
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active) selectedCategories.remove(cat) else selectedCategories.add(cat)
                                },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinscheTeal.copy(alpha = 0.22f),
                                    selectedLabelColor = FinscheAdaptiveColors.heading
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = allocatedText,
                    onValueChange = { allocatedText = CurrencyFormatter.sanitizeDecimalInput(it); localError = null },
                    label = { Text("Monthly / Period Limit *") },
                    prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Period Selector
                Column {
                    Text("Budget Period", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BudgetPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinscheAdaptiveColors.indigoSoft,
                                    selectedLabelColor = FinscheAdaptiveColors.heading
                                )
                            )
                        }
                    }
                }

                if (period == BudgetPeriod.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) { DatePickerField("Start Date", startDate) { startDate = it } }
                        Column(modifier = Modifier.weight(1f)) { DatePickerField("End Date", endDate) { endDate = it } }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, FinscheAdaptiveColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Repeat Budget Automatically", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                                Text("Carries forward each ${period.label.lowercase()} cycle without deleting history.", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                            }
                            Switch(
                                checked = repeatBudget,
                                onCheckedChange = { repeatBudget = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = FinscheTeal)
                            )
                        }
                    }
                }
            } else {
                // GROUP & EVENT BUDGET MODE
                Column {
                    Text("Event Category", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = eventCategory == cat,
                                onClick = { eventCategory = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FinschePurplePrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = FinscheAdaptiveColors.heading
                                )
                            )
                        }
                    }
                }

                // Two distinct budget levels!
                OutlinedTextField(
                    value = allocatedText,
                    onValueChange = { allocatedText = CurrencyFormatter.sanitizeDecimalInput(it); localError = null },
                    label = { Text("Overall Group Budget (e.g., ₹36,000) *") },
                    prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = myPersonalAllocatedText,
                    onValueChange = { myPersonalAllocatedText = CurrencyFormatter.sanitizeDecimalInput(it); localError = null },
                    label = { Text("My Personal Budget (e.g., ₹6,000)") },
                    supportingText = { Text("Tracked independently from the overall group total.") },
                    prefix = { Text("${prefs.currencySymbol} ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) { DatePickerField("Start Date", startDate) { startDate = it } }
                    Column(modifier = Modifier.weight(1f)) { DatePickerField("End Date", endDate) { endDate = it } }
                }

                // Participants with optional individual planned budgets (manage participants inside Event Detail when editing)
                if (!isEditMode) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Participants", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                    Text(
                        "You are added automatically. Add friends with an optional planned budget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = participantInput,
                            onValueChange = { participantInput = it },
                            placeholder = { Text("Friend name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = participantBudgetInput,
                            onValueChange = { participantBudgetInput = CurrencyFormatter.sanitizeDecimalInput(it) },
                            placeholder = { Text("Budget") },
                            prefix = { Text(prefs.currencySymbol) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = participantInput.trim()
                                if (clean.isNotEmpty() && participants.none { it.equals(clean, true) }) {
                                    participants.add(clean)
                                    participantBudgetInput.toDoubleOrNull()?.let { participantBudgets[clean] = it }
                                    participantInput = ""
                                    participantBudgetInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add")
                        }
                    }
                    if (participants.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            participants.forEach { p ->
                                val pb = participantBudgets[p]
                                val label = if (pb != null && pb > 0) "$p (${CurrencyFormatter.format(pb, prefs.currencySymbol)})" else p
                                InputChip(
                                    selected = false,
                                    onClick = {
                                        participants.remove(p)
                                        participantBudgets.remove(p)
                                    },
                                    label = { Text(label) },
                                    trailingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.width(16.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                (localError ?: error)?.let { err ->
                    Text(err, color = FinscheExpense, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                }
                PrimaryGradientButton(
                    text = when {
                        isEditMode -> "Save Changes"
                        isPersonalMode -> "Create Personal Budget"
                        else -> "Create Group / Event Budget"
                    },
                    icon = Icons.Rounded.Check,
                    useTealGradient = isPersonalMode,
                    onClick = {
                        localError = null
                        val overallAmt = allocatedText.toDoubleOrNull()
                        val myAmt = myPersonalAllocatedText.toDoubleOrNull() ?: 0.0
                        when {
                            name.isBlank() -> localError = "Enter a budget name"
                            overallAmt == null || overallAmt <= 0 -> localError = "Enter a valid budget amount"
                            isPersonalMode && selectedCategories.isEmpty() -> localError = "Select at least one category to track"
                            !isPersonalMode && myAmt > overallAmt -> localError = "Personal budget cannot exceed overall group budget"
                            endDate.isBefore(startDate) -> localError = "End date cannot be before start date"
                            isEditMode -> {
                                val targetId = editBudgetId ?: return@PrimaryGradientButton
                                viewModel.updateBudget(
                                    budgetId = targetId,
                                    name = name,
                                    description = description,
                                    totalAllocated = overallAmt,
                                    personalAllocated = if (isPersonalMode) overallAmt else myAmt,
                                    startDate = startDate,
                                    endDate = endDate,
                                    period = if (isPersonalMode) period else BudgetPeriod.CUSTOM,
                                    repeatEnabled = if (isPersonalMode) repeatBudget else false,
                                    categories = if (isPersonalMode) selectedCategories.toList()
                                    else editingDetail.budget?.categoryNames?.ifEmpty {
                                        listOf("Accommodation", "Food", "Transportation", "Fuel", "Activities", "Shopping", "Tickets", "Miscellaneous")
                                    } ?: listOf("Accommodation", "Food", "Transportation", "Fuel", "Activities", "Shopping", "Tickets", "Miscellaneous"),
                                    eventCategory = if (isPersonalMode) "Personal" else eventCategory.label,
                                    onSuccess = onBack
                                )
                            }
                            else -> {
                                val resolvedType = when {
                                    isPersonalMode -> BudgetType.PERSONAL
                                    eventCategory == EventCategory.TRIP -> BudgetType.TRAVEL
                                    eventCategory == EventCategory.CELEBRATION || eventCategory == EventCategory.WEDDING -> BudgetType.EVENT
                                    else -> BudgetType.GROUP
                                }
                                viewModel.createBudget(
                                    name = name,
                                    description = description,
                                    type = resolvedType,
                                    totalAllocated = overallAmt,
                                    startDate = startDate,
                                    endDate = endDate,
                                    categories = if (isPersonalMode) selectedCategories.toList()
                                    else listOf("Accommodation", "Food", "Transportation", "Fuel", "Activities", "Shopping", "Tickets", "Miscellaneous"),
                                    participants = if (isPersonalMode) emptyList() else participants.toList(),
                                    period = if (isPersonalMode) period else BudgetPeriod.CUSTOM,
                                    repeatEnabled = if (isPersonalMode) repeatBudget else false,
                                    personalAllocated = if (isPersonalMode) overallAmt else myAmt,
                                    eventCategory = if (isPersonalMode) "Personal" else eventCategory.label,
                                    participantBudgets = participantBudgets.toMap(),
                                    onSuccess = onCreated
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
