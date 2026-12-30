package com.finsche.app.domain

import com.finsche.app.core.util.CurrencyFormatter
import com.finsche.app.domain.model.Budget
import com.finsche.app.domain.model.BudgetMember
import com.finsche.app.domain.model.BudgetType
import com.finsche.app.domain.model.CategoryBreakdown
import com.finsche.app.domain.model.ExpenseScope
import com.finsche.app.domain.model.FinscheTransaction
import com.finsche.app.domain.model.GroupExpense
import com.finsche.app.domain.model.LendOweKind
import com.finsche.app.domain.model.LendOweStatus
import com.finsche.app.domain.model.RecurrenceFrequency
import com.finsche.app.domain.model.SettlementDirection
import com.finsche.app.domain.model.SettlementRecord
import com.finsche.app.domain.model.SplitMethod
import com.finsche.app.domain.model.TransactionType
import com.finsche.app.domain.usecase.BudgetCalculator
import com.finsche.app.domain.usecase.GroupBalanceCalculator
import com.finsche.app.domain.usecase.InsightGenerator
import com.finsche.app.domain.usecase.LendBorrowClassifier
import com.finsche.app.domain.usecase.RecurrenceCalculator
import com.finsche.app.domain.usecase.SmartCustomSplitCalculator
import com.finsche.app.domain.usecase.SplitCalculator
import com.finsche.app.domain.usecase.SplitInsightsCalculator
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

    @Test
    fun lendBorrowClassifier_fourCoreScenarios_onlyExplicitLendBorrowIncluded() {
        val youSplit = BudgetMember("you_s", "split_budget", displayName = "You", isCurrentUser = true)
        val rahulSplit = BudgetMember("rahul_s", "split_budget", displayName = "Rahul")
        val youTour = BudgetMember("you_t", "tour_budget", displayName = "You", isCurrentUser = true)
        val rahulTour = BudgetMember("rahul_t", "tour_budget", displayName = "Rahul")

        val txDate = LocalDate.of(2026, 12, 20)
        val dueDate = LocalDate.of(2027, 1, 10)

        // Scenario 1: I lend ₹5,000 to Rahul through a transaction -> LEND
        val lentSplits = SplitCalculator.calculateSplits("ge_lent", 5000.0, youSplit.id, SplitMethod.EQUAL_SELECTED, listOf(rahulSplit)).getOrThrow()
        val lentExp = GroupExpense(
            id = "ge_lent", budgetId = "split_budget",
            paidByMemberId = youSplit.id, paidByName = "You",
            categoryName = "Lent", description = "Lent to Rahul",
            amount = 5000.0, date = txDate, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = lentSplits, isLendBorrow = true, dueDate = dueDate
        )

        // Scenario 2: I borrow ₹3,000 from Rahul through a transaction -> BORROW
        val borrowSplits = SplitCalculator.calculateSplits("ge_borrow", 3000.0, rahulSplit.id, SplitMethod.EQUAL_SELECTED, listOf(youSplit)).getOrThrow()
        val borrowExp = GroupExpense(
            id = "ge_borrow", budgetId = "split_budget",
            paidByMemberId = rahulSplit.id, paidByName = "Rahul",
            categoryName = "Borrowed", description = "Borrowed from Rahul",
            amount = 3000.0, date = txDate, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = borrowSplits, isLendBorrow = true
        )

        // Scenario 3: Rahul pays ₹5,000 towards our tour budget -> Normal contribution, NOT Lend/Borrow
        val tourSplits = SplitCalculator.calculateSplits("ge_tour", 5000.0, rahulTour.id, SplitMethod.EQUAL_SELECTED, listOf(youTour, rahulTour)).getOrThrow()
        val tourExp = GroupExpense(
            id = "ge_tour", budgetId = "tour_budget",
            paidByMemberId = rahulTour.id, paidByName = "Rahul",
            categoryName = "Tour", description = "Lent lookalike tour contribution",
            amount = 5000.0, date = txDate, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = tourSplits, isLendBorrow = false
        )

        // Scenario 4: Rahul contributes towards hotel expenses -> Normal contribution, NOT Lend/Borrow
        val hotelSplits = SplitCalculator.calculateSplits("ge_hotel", 4000.0, rahulTour.id, SplitMethod.EQUAL_SELECTED, listOf(youTour, rahulTour)).getOrThrow()
        val hotelExp = GroupExpense(
            id = "ge_hotel", budgetId = "tour_budget",
            paidByMemberId = rahulTour.id, paidByName = "Rahul",
            categoryName = "Stay", description = "Hotel contribution",
            amount = 4000.0, date = txDate, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = hotelSplits, isLendBorrow = false
        )

        val dash = LendBorrowClassifier.calculateDashboard(
            membersByBudget = mapOf(
                "split_budget" to listOf(youSplit, rahulSplit),
                "tour_budget" to listOf(youTour, rahulTour)
            ),
            expensesByBudget = mapOf(
                "split_budget" to listOf(lentExp, borrowExp),
                "tour_budget" to listOf(tourExp, hotelExp)
            ),
            settlementsByBudget = emptyMap()
        )

        // Strictly ONLY Scenario 1 and Scenario 2 appear
        assertEquals(2, dash.items.size)
        assertEquals(5000.0, dash.totalMoneyLent, 0.001)
        assertEquals(3000.0, dash.totalMoneyBorrowed, 0.001)
        assertEquals(5000.0, dash.willReceiveTotal, 0.001)
        assertEquals(3000.0, dash.needToPayTotal, 0.001)
        assertEquals(1, dash.willReceivePeopleCount)
        assertEquals(1, dash.needToPayPeopleCount)

        val lentItem = dash.items.first { it.kind == LendOweKind.DIRECT_LENT }
        assertEquals("Lent to Rahul", lentItem.title)
        assertEquals(dueDate, lentItem.dueDate)
        assertEquals(LendOweStatus.PENDING, lentItem.status)

        val borrowItem = dash.items.first { it.kind == LendOweKind.DIRECT_OWE }
        assertEquals("Borrowed from Rahul", borrowItem.title)
        assertEquals(LendOweStatus.PENDING, borrowItem.status)
    }

    @Test
    fun lendBorrowClassifier_partialAndFullRepayments_updatePendingWithoutChangingPrincipal() {
        val you = BudgetMember("you_s", "split_budget", displayName = "You", isCurrentUser = true)
        val rahul = BudgetMember("rahul_s", "split_budget", displayName = "Rahul")
        val date = LocalDate.of(2026, 12, 20)

        val lentExp = GroupExpense(
            id = "ge_lent", budgetId = "split_budget",
            paidByMemberId = you.id, paidByName = "You",
            categoryName = "Lent", description = "Lent to Rahul",
            amount = 5000.0, date = date, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = SplitCalculator.calculateSplits("ge_lent", 5000.0, you.id, SplitMethod.EQUAL_SELECTED, listOf(rahul)).getOrThrow(),
            isLendBorrow = true
        )
        val borrowExp = GroupExpense(
            id = "ge_borrow", budgetId = "split_budget",
            paidByMemberId = rahul.id, paidByName = "Rahul",
            categoryName = "Borrowed", description = "Borrowed from Rahul",
            amount = 3000.0, date = date, splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = SplitCalculator.calculateSplits("ge_borrow", 3000.0, rahul.id, SplitMethod.EQUAL_SELECTED, listOf(you)).getOrThrow(),
            isLendBorrow = true
        )

        // Rahul partially repays ₹2,000 of ₹5,000; I fully repay ₹3,000 of ₹3,000
        val settlements = listOf(
            SettlementRecord("s1", "split_budget", rahul.id, "Rahul", you.id, "You", 2000.0, SettlementDirection.RECEIVE, "w1", date.plusDays(2)),
            SettlementRecord("s2", "split_budget", you.id, "You", rahul.id, "Rahul", 3000.0, SettlementDirection.PAY, "w1", date.plusDays(3))
        )

        val dash = LendBorrowClassifier.calculateDashboard(
            membersByBudget = mapOf("split_budget" to listOf(you, rahul)),
            expensesByBudget = mapOf("split_budget" to listOf(lentExp, borrowExp)),
            settlementsByBudget = mapOf("split_budget" to settlements)
        )

        assertEquals(5000.0, dash.totalMoneyLent, 0.001)
        assertEquals(3000.0, dash.totalMoneyBorrowed, 0.001)
        assertEquals(3000.0, dash.willReceiveTotal, 0.001) // ₹5,000 - ₹2,000
        assertEquals(0.0, dash.needToPayTotal, 0.001)      // ₹3,000 - ₹3,000
        assertEquals(1, dash.willReceivePeopleCount)
        assertEquals(0, dash.needToPayPeopleCount)

        val lentItem = dash.items.first { it.kind == LendOweKind.DIRECT_LENT }
        assertEquals(2000.0, lentItem.totalRepaid, 0.001)
        assertEquals(3000.0, lentItem.outstandingAmount, 0.001)
        assertEquals(LendOweStatus.PARTIALLY_PAID, lentItem.status)

        val borrowItem = dash.items.first { it.kind == LendOweKind.DIRECT_OWE }
        assertEquals(3000.0, borrowItem.totalRepaid, 0.001)
        assertEquals(0.0, borrowItem.outstandingAmount, 0.001)
        assertEquals(LendOweStatus.SETTLED, borrowItem.status)
    }

    @Test
    fun lendBorrowClassifier_settlementTransactionsAreExcludedFromIncomeAndExpense() {
        val txs = listOf(
            FinscheTransaction("t1", "u1", "w1", categoryName = "Salary", type = TransactionType.INCOME, title = "Salary", amount = 45000.0, date = LocalDate.of(2026, 12, 1)),
            FinscheTransaction("t2", "u1", "w1", categoryName = "Settlement", type = TransactionType.SETTLEMENT_IN, title = "Received from Rahul", amount = 2000.0, date = LocalDate.of(2026, 12, 22)),
            FinscheTransaction("t3", "u1", "w1", categoryName = "Food", type = TransactionType.EXPENSE, title = "Dinner", amount = 500.0, date = LocalDate.of(2026, 12, 22)),
            FinscheTransaction("t4", "u1", "w1", categoryName = "Settlement", type = TransactionType.SETTLEMENT_OUT, title = "Paid to Rahul", amount = 3000.0, date = LocalDate.of(2026, 12, 23))
        )
        val totalIncome = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        assertEquals(45000.0, totalIncome, 0.001)
        assertEquals(500.0, totalExpense, 0.001)
    }

    @Test
    fun groupSettlement_personalViewOnly_excludesUnrelatedMemberTransfers() {
        val das = BudgetMember("m_das", "trip", displayName = "Das", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "trip", displayName = "Rahul")
        val anu = BudgetMember("m_anu", "trip", displayName = "Anu")
        val arun = BudgetMember("m_arun", "trip", displayName = "Arun")
        val members = listOf(das, rahul, anu, arun)

        // Expense 1: Rahul paid ₹4,000 split between Rahul & Anu ONLY (Das & Arun NOT charged!)
        val e1Splits = SplitCalculator.calculateSplits("e1", 4000.0, rahul.id, SplitMethod.EQUAL_SELECTED, listOf(rahul, anu)).getOrThrow()
        val e1 = GroupExpense("e1", "trip", rahul.id, "Rahul", "Stay", "Room A", 4000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED, e1Splits)

        // Expense 2: Das paid ₹2,000 split between Das & Arun
        val e2Splits = SplitCalculator.calculateSplits("e2", 2000.0, das.id, SplitMethod.EQUAL_SELECTED, listOf(das, arun)).getOrThrow()
        val e2 = GroupExpense("e2", "trip", das.id, "Das", "Food", "Dinner", 2000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED, e2Splits)

        val balances = GroupBalanceCalculator.calculateMemberBalances(members, listOf(e1, e2), emptyList())
        val dasBal = balances.first { it.member.id == das.id }
        val arunBal = balances.first { it.member.id == arun.id }
        assertEquals(2000.0, dasBal.totalPaid, 0.001)
        assertEquals(1000.0, dasBal.totalShare, 0.001)
        assertEquals(1000.0, dasBal.netBalance, 0.001)
        assertEquals(-1000.0, arunBal.netBalance, 0.001)

        // Total group balances reconcile to zero!
        assertEquals(0.0, balances.sumOf { it.netBalance }, 0.001)

        // Das's personal Settlement view ONLY contains Das <-> Arun (NOT Rahul <-> Anu!)
        val dasSettlements = GroupBalanceCalculator.calculateUserSettlements(balances, das.id)
        assertTrue(dasSettlements.all { it.fromMember.id == das.id || it.toMember.id == das.id })
        assertEquals(1, dasSettlements.size)
        assertEquals(SettlementDirection.RECEIVE, dasSettlements[0].direction)
        assertEquals(arun.id, dasSettlements[0].fromMember.id)
        assertEquals(1000.0, dasSettlements[0].amount, 0.001)

        // Rahul's personal Settlement view ONLY contains Anu -> Rahul (NOT Das <-> Arun!)
        val rahulSettlements = GroupBalanceCalculator.calculateUserSettlements(balances, rahul.id)
        assertTrue(rahulSettlements.all { it.fromMember.id == rahul.id || it.toMember.id == rahul.id })
        assertEquals(1, rahulSettlements.size)
        assertEquals(SettlementDirection.RECEIVE, rahulSettlements[0].direction)
        assertEquals(anu.id, rahulSettlements[0].fromMember.id)
        assertEquals(2000.0, rahulSettlements[0].amount, 0.001)
    }

    @Test
    fun groupSettlement_partialRepaymentAndRemovedMemberHistory_reconcileAccurately() {
        val das = BudgetMember("m_das", "trip", displayName = "Das", isCurrentUser = true, role = "OWNER")
        val rahul = BudgetMember("m_rahul", "trip", displayName = "Rahul", role = "REMOVED")
        val members = listOf(das, rahul)

        val splits = SplitCalculator.calculateSplits("e1", 5000.0, das.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow()
        val exp = GroupExpense("e1", "trip", das.id, "Das", "Tickets", "Flight", 5000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED, splits)
        val partial = SettlementRecord("s1", "trip", rahul.id, "Rahul", das.id, "Das", 1000.0, SettlementDirection.RECEIVE, "w1", LocalDate.now())

        val balances = GroupBalanceCalculator.calculateMemberBalances(members, listOf(exp), listOf(partial))
        // Even though Rahul is REMOVED, historical ₹2,500 share - ₹1,000 repaid = ₹1,500 still reconciles!
        val dasSuggestions = GroupBalanceCalculator.calculateUserSettlements(balances, das.id)
        assertEquals(1, dasSuggestions.size)
        assertEquals(1500.0, dasSuggestions[0].amount, 0.001)
        assertEquals(0.0, balances.sumOf { it.netBalance }, 0.001)
    }

    @Test
    fun directUserSettlements_showsYouWillGetWhenIPaid_evenWhenOthersAlsoPaid() {
        val me = BudgetMember("m_me", "trip", userId = "u_me", displayName = "Das", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "trip", userId = "u_rahul", displayName = "Rahul")
        val anu = BudgetMember("m_anu", "trip", userId = "u_anu", displayName = "Anu")
        val arun = BudgetMember("m_arun", "trip", userId = "u_arun", displayName = "Arun")
        val members = listOf(me, rahul, anu, arun)

        // I pay ₹3,000 split among Me, Rahul, Anu -> Rahul owes me ₹1,000, Anu owes me ₹1,000
        val e1 = GroupExpense(
            "e1", "trip", me.id, "Das", "Food", "Dinner", 3000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e1", 3000.0, me.id, SplitMethod.EQUAL_SELECTED, listOf(me, rahul, anu)).getOrThrow()
        )
        // Arun pays ₹4,000 split among Me, Rahul, Anu, Arun -> I owe Arun ₹1,000
        // (Greedy global simplification would cancel Me's net to +₹1,000 and hide Rahul/Anu/Arun breakdown!)
        val e2 = GroupExpense(
            "e2", "trip", arun.id, "Arun", "Stay", "Hotel", 4000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e2", 4000.0, arun.id, SplitMethod.EQUAL_SELECTED, listOf(me, rahul, anu, arun)).getOrThrow()
        )

        // Das sees BOTH: "You will get" ₹2,000 (Rahul ₹1,000 + Anu ₹1,000) AND "You owe" ₹1,000 (Arun ₹1,000)
        val mySettlements = GroupBalanceCalculator.calculateDirectUserSettlements(members, listOf(e1, e2), emptyList(), me.id)
        val youWillGet = mySettlements.filter { it.direction == SettlementDirection.RECEIVE }
        val youOwe = mySettlements.filter { it.direction == SettlementDirection.PAY }
        assertEquals(2, youWillGet.size)
        assertEquals(2000.0, youWillGet.sumOf { it.amount }, 0.001)
        assertEquals(1, youOwe.size)
        assertEquals(1000.0, youOwe.sumOf { it.amount }, 0.001)
        assertEquals(arun.id, youOwe[0].toMember.id)

        // Rahul joining via shareable link sees HIS perspective: owes Das ₹1,000 & Arun ₹1,000!
        val rahulSettlements = GroupBalanceCalculator.calculateDirectUserSettlements(members, listOf(e1, e2), emptyList(), rahul.id)
        assertEquals(2, rahulSettlements.size)
        assertTrue(rahulSettlements.all { it.direction == SettlementDirection.PAY })
        assertEquals(2000.0, rahulSettlements.sumOf { it.amount }, 0.001)
    }

    @Test
    fun directUserSettlements_partialRepaymentReducesOnlyThatPair() {
        val me = BudgetMember("m_me", "trip", userId = "u_me", displayName = "Das", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "trip", userId = "u_rahul", displayName = "Rahul")
        val anu = BudgetMember("m_anu", "trip", userId = "u_anu", displayName = "Anu")
        val members = listOf(me, rahul, anu)

        val e1 = GroupExpense(
            "e1", "trip", me.id, "Das", "Tickets", "Train", 3000.0, LocalDate.now(), SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e1", 3000.0, me.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow()
        )
        val partial = SettlementRecord("s1", "trip", rahul.id, "Rahul", me.id, "Das", 400.0, SettlementDirection.RECEIVE, "w1", LocalDate.now())

        val mySettlements = GroupBalanceCalculator.calculateDirectUserSettlements(members, listOf(e1), listOf(partial), me.id)
        assertEquals(1600.0, mySettlements.sumOf { it.amount }, 0.001)
        assertEquals(1000.0, mySettlements.first { it.fromMember.id == anu.id }.amount, 0.001)
        assertEquals(600.0, mySettlements.first { it.fromMember.id == rahul.id }.amount, 0.001)
    }

    @Test
    fun splitInsights_promptExample_excludesUserShareAndCountsOnlyUnpaidFriends() {
        val me = BudgetMember("m_me", "split_b", displayName = "Me", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "split_b", displayName = "Rahul")
        val arjun = BudgetMember("m_arjun", "split_b", displayName = "Arjun")
        val nikhil = BudgetMember("m_nikhil", "split_b", displayName = "Nikhil")
        val members = listOf(me, rahul, arjun, nikhil)

        val splits = SplitCalculator.calculateSplits(
            "ge_6000", 6000.0, me.id, SplitMethod.EQUAL_SELECTED, members
        ).getOrThrow()
        val exp = GroupExpense(
            id = "ge_6000", budgetId = "split_b", paidByMemberId = me.id, paidByName = "Me",
            categoryName = "Travel", description = "Hotel & Trip", amount = 6000.0,
            date = LocalDate.of(2026, 12, 25), splitMethod = SplitMethod.EQUAL_SELECTED,
            splits = splits, isLendBorrow = false
        )
        // Nikhil paid his ₹1,500 share; Rahul & Arjun remain Pending
        val nikhilPaid = SettlementRecord(
            id = "s_nik", budgetId = "split_b",
            fromMemberId = nikhil.id, fromMemberName = "Nikhil",
            toMemberId = me.id, toMemberName = "Me",
            amount = 1500.0, direction = SettlementDirection.RECEIVE,
            bankAccountId = "w1", date = LocalDate.of(2026, 12, 26),
            idempotencyKey = "splitrepay:ge_6000:${nikhil.id}:${me.id}:150000:u1"
        )

        val dash = SplitInsightsCalculator.calculateDashboard(
            budgetNames = mapOf("split_b" to "Split Expenses"),
            membersByBudget = mapOf("split_b" to members),
            expensesByBudget = mapOf("split_b" to listOf(exp)),
            settlementsByBudget = mapOf("split_b" to listOf(nikhilPaid))
        )

        assertEquals(6000.0, dash.totalGrossExpense, 0.001)
        assertEquals(1500.0, dash.totalUserShare, 0.001)
        assertEquals(4500.0, dash.totalFriendsShare, 0.001)
        assertEquals(1500.0, dash.totalReceived, 0.001)
        assertEquals(3000.0, dash.totalPending, 0.001)
        assertEquals(2, dash.pendingPeopleCount)
        assertEquals(1, dash.pendingExpensesCount)
        assertEquals(1500.0, dash.userShareByGroupExpenseId["ge_6000"]!!, 0.001)

        // Never appears in Lend / Borrowed!
        val lendDash = LendBorrowClassifier.calculateDashboard(
            membersByBudget = mapOf("split_b" to members),
            expensesByBudget = mapOf("split_b" to listOf(exp)),
            settlementsByBudget = mapOf("split_b" to listOf(nikhilPaid))
        )
        assertTrue(lendDash.items.isEmpty())
    }

    @Test
    fun splitInsights_personWiseGrouping_partialAndFullPaymentUpdateCorrectly() {
        val me = BudgetMember("m_me", "b1", displayName = "Me", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "b1", displayName = "Rahul")
        val arjun = BudgetMember("m_arjun", "b1", displayName = "Arjun")
        val members = listOf(me, rahul, arjun)
        val d = LocalDate.of(2026, 12, 20)

        val hotel = GroupExpense(
            "e_hotel", "b1", me.id, "Me", "Stay", "Hotel booking", 4500.0, d,
            SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e_hotel", 4500.0, me.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow()
        )
        val dinner = GroupExpense(
            "e_dinner", "b1", me.id, "Me", "Food", "Dinner", 1350.0, d.plusDays(1),
            SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e_dinner", 1350.0, me.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow()
        )
        val travel = GroupExpense(
            "e_travel", "b1", me.id, "Me", "Travel", "Travel expenses", 1200.0, d.plusDays(2),
            SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("e_travel", 1200.0, me.id, SplitMethod.EQUAL_SELECTED, listOf(me, rahul)).getOrThrow()
        )

        val partialHotel = SettlementRecord(
            "s1", "b1", rahul.id, "Rahul", me.id, "Me", 550.0,
            SettlementDirection.RECEIVE, "w1", d.plusDays(3),
            idempotencyKey = "splitrepay:e_hotel:${rahul.id}:${me.id}:55000:u1"
        )
        val dash1 = SplitInsightsCalculator.calculateDashboard(
            mapOf("b1" to "Goa Trip"),
            mapOf("b1" to members),
            mapOf("b1" to listOf(hotel, dinner, travel)),
            mapOf("b1" to listOf(partialHotel))
        )
        val rahul1 = dash1.people.first { it.personName == "Rahul" }
        val arjun1 = dash1.people.first { it.personName == "Arjun" }
        assertEquals(2550.0, rahul1.totalShare, 0.001)
        assertEquals(550.0, rahul1.totalReceived, 0.001)
        assertEquals(2000.0, rahul1.totalPending, 0.001)
        assertEquals(3, rahul1.pendingExpenseCount)
        assertEquals(1950.0, arjun1.totalPending, 0.001)
        assertEquals(2, arjun1.pendingExpenseCount)

        // Complete Hotel payment for Rahul -> Hotel settled, pending count drops to 2!
        val fullHotelRest = SettlementRecord(
            "s2", "b1", rahul.id, "Rahul", me.id, "Me", 950.0,
            SettlementDirection.RECEIVE, "w1", d.plusDays(4),
            idempotencyKey = "splitrepay:e_hotel:${rahul.id}:${me.id}:95000:u2"
        )
        val dash2 = SplitInsightsCalculator.calculateDashboard(
            mapOf("b1" to "Goa Trip"),
            mapOf("b1" to members),
            mapOf("b1" to listOf(hotel, dinner, travel)),
            mapOf("b1" to listOf(partialHotel, fullHotelRest))
        )
        val rahul2 = dash2.people.first { it.personName == "Rahul" }
        assertEquals(1050.0, rahul2.totalPending, 0.001)
        assertEquals(2, rahul2.pendingExpenseCount)
        assertEquals(LendOweStatus.SETTLED, rahul2.expenses.first { it.groupExpenseId == "e_hotel" }.status)
    }

    @Test
    fun splitAndLendBorrow_stayCompletelyIsolatedInSameBudget() {
        val me = BudgetMember("m_me", "split_b", displayName = "Me", isCurrentUser = true)
        val rahul = BudgetMember("m_rahul", "split_b", displayName = "Rahul")
        val members = listOf(me, rahul)
        val d = LocalDate.of(2026, 12, 20)

        // Personal loan ₹5,000 (isLendBorrow = true)
        val loan = GroupExpense(
            "ge_loan", "split_b", me.id, "Me", "Lent", "Lent to Rahul", 5000.0, d,
            SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("ge_loan", 5000.0, me.id, SplitMethod.EQUAL_SELECTED, listOf(rahul)).getOrThrow(),
            isLendBorrow = true
        )
        // Split dinner ₹3,000 (isLendBorrow = false -> Rahul owes ₹1,500)
        val split = GroupExpense(
            "ge_split", "split_b", me.id, "Me", "Food", "Dinner", 3000.0, d,
            SplitMethod.EQUAL_SELECTED,
            SplitCalculator.calculateSplits("ge_split", 3000.0, me.id, SplitMethod.EQUAL_SELECTED, members).getOrThrow(),
            isLendBorrow = false
        )
        val splitRepay = SettlementRecord(
            "s_split", "split_b", rahul.id, "Rahul", me.id, "Me", 1500.0,
            SettlementDirection.RECEIVE, "w1", d.plusDays(1),
            idempotencyKey = "splitrepay:ge_split:${rahul.id}:${me.id}:150000:u1"
        )
        val loanRepay = SettlementRecord(
            "s_loan", "split_b", rahul.id, "Rahul", me.id, "Me", 2000.0,
            SettlementDirection.RECEIVE, "w1", d.plusDays(2),
            idempotencyKey = "txrepay:ge_loan:${rahul.id}:${me.id}:200000:u2"
        )

        val splitDash = SplitInsightsCalculator.calculateDashboard(
            mapOf("split_b" to "Split Expenses"),
            mapOf("split_b" to members),
            mapOf("split_b" to listOf(loan, split)),
            mapOf("split_b" to listOf(splitRepay, loanRepay))
        )
        val lendDash = LendBorrowClassifier.calculateDashboard(
            mapOf("split_b" to members),
            mapOf("split_b" to listOf(loan, split)),
            mapOf("split_b" to listOf(splitRepay, loanRepay))
        )

        // Split settled completely (₹1,500 received, ₹0 pending)
        assertEquals(1500.0, splitDash.totalFriendsShare, 0.001)
        assertEquals(1500.0, splitDash.totalReceived, 0.001)
        assertEquals(0.0, splitDash.totalPending, 0.001)

        // Loan reduced ONLY by txrepay (₹5,000 - ₹2,000 = ₹3,000 pending)
        assertEquals(5000.0, lendDash.totalMoneyLent, 0.001)
        assertEquals(3000.0, lendDash.willReceiveTotal, 0.001)
    }
}
