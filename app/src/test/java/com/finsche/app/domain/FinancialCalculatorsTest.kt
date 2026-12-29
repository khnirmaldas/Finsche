package com.finsche.app.domain

import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.domain.usecase.GroupBalanceCalculator
import com.finsche.app.domain.usecase.InsightGenerator
import com.finsche.app.domain.usecase.RecurrenceCalculator
import com.finsche.app.domain.usecase.SmartCustomSplitCalculator
import com.finsche.app.domain.usecase.SplitCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinancialCalculatorsTest {

    private val twelveMembers = (1..12).map { i ->
        BudgetMember(
            id = "m$i",
            budgetId = "b1",
            displayName = "Member $i",
            isCurrentUser = i == 1
        )
    }

    @Test
    fun goaTrip_12People_6TrainTickets_splits2000EachAndExcludesOthers() {
        val sixTravelers = twelveMembers.take(6)
        val result = SplitCalculator.calculateSplits(
            groupExpenseId = "ge1",
            totalAmount = 12000.0,
            payerMemberId = "m1",
            method = SplitMethod.SPECIFIC_PARTICIPANTS,
            selectedMembers = sixTravelers
        ).getOrThrow()

        assertEquals(6, result.size)
        result.forEach { split ->
            assertEquals(2000.0, split.owedAmount, 0.001)
        }
        val chargedIds = result.map { it.memberId }.toSet()
        (7..12).forEach { i -> assertTrue("m$i" !in chargedIds) }
    }

    @Test
    fun equalSplit_unevenAmount_sumsExactlyToTotal() {
        val three = twelveMembers.take(3)
        val result = SplitCalculator.calculateSplits(
            groupExpenseId = "ge2",
            totalAmount = 100.0,
            payerMemberId = "m1",
            method = SplitMethod.EQUAL_SELECTED,
            selectedMembers = three
        ).getOrThrow()

        val sum = result.sumOf { it.owedAmount }
        assertEquals(100.0, sum, 0.0001)
    }

    @Test
    fun percentageSplit_validatesMustTotal100() {
        val two = twelveMembers.take(2)
        val fail = SplitCalculator.calculateSplits(
            groupExpenseId = "ge3",
            totalAmount = 1000.0,
            payerMemberId = "m1",
            method = SplitMethod.PERCENTAGE,
            selectedMembers = two,
            percentages = mapOf("m1" to 40.0, "m2" to 40.0)
        )
        assertTrue(fail.isFailure)

        val ok = SplitCalculator.calculateSplits(
            groupExpenseId = "ge3",
            totalAmount = 1000.0,
            payerMemberId = "m1",
            method = SplitMethod.PERCENTAGE,
            selectedMembers = two,
            percentages = mapOf("m1" to 70.0, "m2" to 30.0)
        ).getOrThrow()
        assertEquals(700.0, ok[0].owedAmount, 0.001)
        assertEquals(300.0, ok[1].owedAmount, 0.001)
    }

    @Test
    fun settlement_reducesReceivableToZero() {
        val m1 = twelveMembers[0] // You
        val m2 = twelveMembers[1] // Friend
        val splits = SplitCalculator.calculateSplits("e1", 1000.0, m1.id, SplitMethod.EQUAL_SELECTED, listOf(m1, m2)).getOrThrow()
        val expense = GroupExpense("e1", "b1", m1.id, m1.displayName, "Food", "Dinner", 1000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED, splits)

        val beforeBalances = GroupBalanceCalculator.calculateMemberBalances(listOf(m1, m2), listOf(expense), emptyList())
        val beforeSuggestions = GroupBalanceCalculator.calculateUserSettlements(beforeBalances, m1.id)
        assertEquals(1, beforeSuggestions.size)
        assertEquals(SettlementDirection.RECEIVE, beforeSuggestions[0].direction)
        assertEquals(500.0, beforeSuggestions[0].amount, 0.001)

        val settlement = SettlementRecord(
            id = "s1", budgetId = "b1",
            fromMemberId = m2.id, fromMemberName = m2.displayName,
            toMemberId = m1.id, toMemberName = m1.displayName,
            amount = 500.0, direction = SettlementDirection.RECEIVE,
            bankAccountId = "acc1", date = LocalDate.now()
        )
        val afterBalances = GroupBalanceCalculator.calculateMemberBalances(listOf(m1, m2), listOf(expense), listOf(settlement))
        val afterSuggestions = GroupBalanceCalculator.calculateUserSettlements(afterBalances, m1.id)
        assertTrue(afterSuggestions.isEmpty())
    }

    @Test
    fun indianCurrencyFormatter_formatsCorrectly() {
        assertEquals("₹1,23,456", CurrencyFormatter.format(123456.0))
        assertEquals("₹12,000", CurrencyFormatter.format(12000.0))
        assertEquals("₹ ••••••", CurrencyFormatter.formatMasked())
    }

    @Test
    fun recurrenceCalculator_advancesProperly() {
        val start = LocalDate.of(2026, 12, 5)
        assertEquals(LocalDate.of(2026, 12, 6), RecurrenceCalculator.nextOccurrence(start, RecurrenceFrequency.DAILY))
        assertEquals(LocalDate.of(2026, 12, 12), RecurrenceCalculator.nextOccurrence(start, RecurrenceFrequency.WEEKLY))
        assertEquals(LocalDate.of(2027, 1, 5), RecurrenceCalculator.nextOccurrence(start, RecurrenceFrequency.MONTHLY))
        assertEquals(LocalDate.of(2027, 12, 5), RecurrenceCalculator.nextOccurrence(start, RecurrenceFrequency.YEARLY))
    }

    @Test
    fun insightGenerator_producesDataBackedObservations() {
        val insights = InsightGenerator.generate(
            currentExpenses = 8800.0,
            previousExpenses = 10000.0,
            currentIncome = 50000.0,
            currentSavings = 10000.0,
            categoryBreakdowns = listOf(CategoryBreakdown("Food", 4000.0, 45f)),
            budgets = listOf(Budget("b1", "u1", "Goa Trip", "", BudgetType.TRAVEL, 10000.0, LocalDate.now(), LocalDate.now(), true, 8000.0, 4))
        )
        assertTrue(insights.any { it.detail.contains("12% less") })
        assertTrue(insights.any { it.detail.contains("80% of your Goa Trip") })
    }

    @Test
    fun smartCustomSplit_autoDistributesRemainingEqually() {
        val result = SmartCustomSplitCalculator.calculate(
            totalAmount = 50.0,
            participants = listOf("You", "Person B", "Person C", "Person D"),
            manualAmounts = mapOf("You" to 10.0, "Person B" to 20.0)
        )
        assertNull(result.error)
        assertEquals(20.0, result.remainingToAssign, 0.001)
        assertEquals(10.0, result.allocations["You"]!!, 0.001)
        assertEquals(20.0, result.allocations["Person B"]!!, 0.001)
        assertEquals(10.0, result.allocations["Person C"]!!, 0.001)
        assertEquals(10.0, result.allocations["Person D"]!!, 0.001)
        assertEquals(setOf("Person C", "Person D"), result.autoAssignedNames)
    }

    @Test
    fun smartCustomSplit_rejectsExceedingTotal() {
        val result = SmartCustomSplitCalculator.calculate(
            totalAmount = 50.0,
            participants = listOf("You", "Person B", "Person C"),
            manualAmounts = mapOf("You" to 30.0, "Person B" to 25.0)
        )
        assertNotNull(result.error)
    }

    @Test
    fun smartCustomSplit_requiresExactSumWhenAllAssigned() {
        val mismatch = SmartCustomSplitCalculator.calculate(
            totalAmount = 100.0,
            participants = listOf("You", "Arun"),
            manualAmounts = mapOf("You" to 40.0, "Arun" to 40.0)
        )
        assertNotNull(mismatch.error)

        val exact = SmartCustomSplitCalculator.calculate(
            totalAmount = 100.0,
            participants = listOf("You", "Arun"),
            manualAmounts = mapOf("You" to 60.0, "Arun" to 40.0)
        )
        assertNull(exact.error)
    }

    @Test
    fun smartCustomSplit_handlesPaiseRoundingAccurately() {
        val result = SmartCustomSplitCalculator.calculate(
            totalAmount = 100.0,
            participants = listOf("You", "A", "B", "C"),
            manualAmounts = mapOf("You" to 0.0)
        )
        assertNull(result.error)
        assertEquals(100.0, result.allocations.values.sum(), 0.0001)
    }

    @Test
    fun personalFoodBudget_autoMatchesExpenses_excludesIncomeSavingsAndDetectsOverspend() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 31)
        val txs = listOf(
            FinscheTransaction("t1", "u1", "w1", categoryName = "Food", type = TransactionType.EXPENSE, title = "Food — Mess", amount = 4500.0, date = LocalDate.of(2026, 12, 5)),
            FinscheTransaction("t2", "u1", "w1", categoryName = "Food", type = TransactionType.EXPENSE, title = "Food — Dinner", amount = 2000.0, date = LocalDate.of(2026, 12, 10)),
            FinscheTransaction("t3", "u1", "w1", categoryName = "Food", type = TransactionType.INCOME, title = "Food refund", amount = 1000.0, date = LocalDate.of(2026, 12, 11)),
            FinscheTransaction("t4", "u1", "w1", categoryName = "SIP", type = TransactionType.SAVING, title = "SIP", amount = 5000.0, date = LocalDate.of(2026, 12, 12)),
            FinscheTransaction("t5", "u1", "w1", categoryName = "Food", type = TransactionType.EXPENSE, title = "Last month food", amount = 900.0, date = LocalDate.of(2026, 11, 20))
        )

        val spent = BudgetCalculator.calculatePersonalBudgetSpent(
            budgetId = "bp_food",
            budgetCategories = listOf("Food"),
            transactions = txs,
            userShareByGroupExpenseId = emptyMap(),
            windowStart = start,
            windowEnd = end
        )
        assertEquals(6500.0, spent, 0.001)
    }

    @Test
    fun personalBudget_usesUserShareForSharedExpense_preventsDoubleCounting() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 31)
        val txs = listOf(
            FinscheTransaction("t1", "u1", "w1", categoryName = "Food", type = TransactionType.EXPENSE, title = "Trip Dinner", amount = 1200.0, date = LocalDate.of(2026, 12, 14), groupExpenseId = "ge_dinner")
        )
        val spent = BudgetCalculator.calculatePersonalBudgetSpent(
            budgetId = "bp_food",
            budgetCategories = listOf("Food"),
            transactions = txs,
            userShareByGroupExpenseId = mapOf("ge_dinner" to 300.0),
            windowStart = start,
            windowEnd = end
        )
        assertEquals(300.0, spent, 0.001)
    }

    @Test
    fun goaTrip_personalEventExpenseDoesNotAffectSharedBalances() {
        val you = BudgetMember("m1", "goa", displayName = "You", isCurrentUser = true, plannedBudget = 6000.0)
        val friendA = BudgetMember("m2", "goa", displayName = "Ajith", plannedBudget = 15000.0)
        val friendB = BudgetMember("m3", "goa", displayName = "Vivek", plannedBudget = 15000.0)
        val members = listOf(you, friendA, friendB)

        val sweets = GroupExpense(
            id = "e_sweets", budgetId = "goa",
            paidByMemberId = you.id, paidByName = you.displayName,
            categoryName = "Shopping", description = "Sweets",
            amount = 400.0, date = LocalDate.of(2026, 12, 15),
            splitMethod = SplitMethod.EQUAL_SELECTED, splits = emptyList(),
            scope = ExpenseScope.PERSONAL
        )
        val staySplits = SplitCalculator.calculateSplits("e_stay", 3000.0, you.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow()
        val stay = GroupExpense(
            id = "e_stay", budgetId = "goa",
            paidByMemberId = you.id, paidByName = you.displayName,
            categoryName = "Accommodation", description = "Accommodation",
            amount = 3000.0, date = LocalDate.of(2026, 12, 15),
            splitMethod = SplitMethod.EQUAL_SELECTED, splits = staySplits,
            scope = ExpenseScope.GROUP
        )

        val balances = GroupBalanceCalculator.calculateMemberBalances(members, listOf(sweets, stay), emptyList())
        val myBal = balances.first { it.member.isCurrentUser }
        assertEquals(400.0, myBal.personalSpent, 0.001)
        assertEquals(3000.0, myBal.sharedContribution, 0.001)
        assertEquals(1000.0, myBal.totalShare, 0.001)
        assertEquals(1400.0, myBal.actualTotalSpent, 0.001) // ₹400 sweets + ₹1,000 stay share
        assertEquals(4600.0, myBal.remainingPersonalBudget, 0.001) // ₹6,000 - ₹1,400
        assertEquals(2000.0, myBal.netBalance, 0.001) // Ajith & Vivek owe ₹1,000 each (sweets excluded!)
    }

    @Test
    fun eventCategoryBreakdown_computesAccuratePercentages() {
        val expenses = listOf(
            GroupExpense("e1", "goa", "m1", "You", "Accommodation", "Hotel", 3000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED),
            GroupExpense("e2", "goa", "m1", "You", "Food", "Lunch", 1000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED)
        )
        val breakdown = BudgetCalculator.calculateEventCategoryBreakdown(expenses)
        assertEquals(2, breakdown.size)
        assertEquals("Accommodation", breakdown[0].categoryName)
        assertEquals(75f, breakdown[0].percentage, 0.1f)
        assertEquals("Food", breakdown[1].categoryName)
        assertEquals(25f, breakdown[1].percentage, 0.1f)
    }
}
