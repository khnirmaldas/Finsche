package com.finsche.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.finsche.app.ui.components.BottomNavTab
import com.finsche.app.ui.components.FinscheBottomBar
import com.finsche.app.ui.screens.accounts.BankAccountsScreen
import com.finsche.app.ui.screens.auth.AuthScreen
import com.finsche.app.ui.screens.auth.AuthViewModel
import com.finsche.app.ui.screens.auth.OnboardingScreen
import com.finsche.app.ui.screens.auth.OpeningBalanceScreen
import com.finsche.app.ui.screens.auth.SplashScreen
import com.finsche.app.ui.screens.budget.AddGroupExpenseScreen
import com.finsche.app.ui.screens.budget.BudgetDetailScreen
import com.finsche.app.ui.screens.budget.BudgetScreen
import com.finsche.app.ui.screens.budget.BudgetViewModel
import com.finsche.app.ui.screens.budget.CreateBudgetScreen
import com.finsche.app.ui.screens.home.FinanceViewModel
import com.finsche.app.ui.screens.home.HomeScreen
import com.finsche.app.ui.screens.insights.InsightsScreen
import com.finsche.app.ui.screens.insights.InsightsViewModel
import com.finsche.app.ui.screens.profile.CustomiseHomeScreen
import com.finsche.app.ui.screens.profile.MyMoneyScreen
import com.finsche.app.ui.screens.profile.ProfileScreen
import com.finsche.app.ui.screens.profile.ProfileViewModel
import com.finsche.app.ui.screens.recurring.RecurringScreen
import com.finsche.app.ui.screens.transactions.AddExpenseScreen
import com.finsche.app.ui.screens.transactions.AddIncomeScreen
import com.finsche.app.ui.screens.transactions.AddOption
import com.finsche.app.ui.screens.transactions.AddSavingTransferScreen
import com.finsche.app.ui.screens.transactions.AddTransactionBottomSheet
import com.finsche.app.ui.screens.transactions.AddTransactionScreen
import com.finsche.app.ui.screens.transactions.TransactionsScreen

@Composable
fun FinscheNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Shared ViewModels keep state reactive across tabs without redundant DB queries
    val authViewModel: AuthViewModel = hiltViewModel()
    val financeViewModel: FinanceViewModel = hiltViewModel()
    val budgetViewModel: BudgetViewModel = hiltViewModel()
    val insightsViewModel: InsightsViewModel = hiltViewModel()
    val profileViewModel: ProfileViewModel = hiltViewModel()

    var showAddSheet by remember { mutableStateOf(false) }
    var wentToBackground by remember { mutableStateOf(false) }
    val showBottomBar = currentRoute in setOf("home", "budget", "insights", "profile")
    val latestRoute by rememberUpdatedState(currentRoute)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Whenever the app is reopened from background on another top-level tab, always return to Home
    // so the quick-add (+) button is immediately accessible.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> wentToBackground = true
                Lifecycle.Event.ON_START -> {
                    if (wentToBackground) {
                        wentToBackground = false
                        val route = navController.currentDestination?.route ?: latestRoute
                        if (route in setOf("transactions", "budget", "insights", "profile")) {
                            navController.navigate("home") {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                FinscheBottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = { tab: BottomNavTab -> navigateToTab(tab.route) },
                    onAddClick = { navController.navigate("add_transaction") }
                )
            }
        }
    ) { scaffoldPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = "splash",
                modifier = Modifier.fillMaxSize()
            ) {
            composable("splash") {
                SplashScreen(
                        viewModel = authViewModel,
                        onNavigate = { destination ->
                            navController.navigate(destination) {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                )
            }

            composable("onboarding") {
                OnboardingScreen(
                        onFinished = {
                            authViewModel.completeOnboarding()
                            navController.navigate("auth") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                )
            }

            composable("auth") {
                AuthScreen(
                        viewModel = authViewModel,
                        onAuthenticated = {
                            val needsOpening = !authViewModel.preferences.value.openingBalanceSet &&
                                financeViewModel.accounts.value.isEmpty()
                            val target = if (needsOpening) "opening_balance" else "home"
                            navController.navigate(target) {
                                popUpTo("auth") { inclusive = true }
                            }
                        }
                )
            }

            composable("opening_balance") {
                OpeningBalanceScreen(
                        viewModel = financeViewModel,
                        onCompleted = {
                            navController.navigate("home") {
                                popUpTo("opening_balance") { inclusive = true }
                            }
                        }
                )
            }

            composable("home") {
                HomeScreen(
                        viewModel = financeViewModel,
                        bottomPadding = scaffoldPadding.calculateBottomPadding(),
                        onSeeAllTransactions = { navController.navigate("transactions") },
                        onOpenBudgets = { navigateToTab("budget") },
                        onOpenInsights = { navigateToTab("insights") },
                        onOpenProfile = { navigateToTab("profile") },
                        onOpenAddTransaction = { navController.navigate("add_transaction") },
                        onOpenLent = { navController.navigate("transactions?tab=LEND_OWE&filter=LENT") },
                        onOpenBorrowed = { navController.navigate("transactions?tab=LEND_OWE&filter=OWE") }
                )
            }

            composable("budget") {
                BudgetScreen(
                        viewModel = budgetViewModel,
                        onCreateBudget = { mode -> navController.navigate("create_budget?mode=$mode") },
                        onOpenBudgetDetail = { id -> navController.navigate("budget_detail/$id") },
                        onEditBudget = { id, mode -> navController.navigate("create_budget?mode=$mode&editId=$id") }
                )
            }

            composable("insights") {
                InsightsScreen(
                        viewModel = insightsViewModel,
                        onOpenBudgetDetail = { id -> navController.navigate("budget_detail/$id") }
                )
            }

            composable("profile") {
                ProfileScreen(
                        viewModel = profileViewModel,
                        onOpenMyMoney = { navController.navigate("my_money") },
                        onOpenRecurring = { navController.navigate("recurring") },
                        onLoggedOut = {
                            navController.navigate("auth") { popUpTo(0) { inclusive = true } }
                        }
                )
            }

            composable("my_money") {
                MyMoneyScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() }
                )
            }

            composable("customise_home") {
                CustomiseHomeScreen(
                        viewModel = profileViewModel,
                        onBack = { navController.popBackStack() }
                )
            }

            composable(
                    route = "transactions?tab={tab}&filter={filter}",
                    arguments = listOf(
                        navArgument("tab") { type = NavType.StringType; defaultValue = "" },
                        navArgument("filter") { type = NavType.StringType; defaultValue = "" }
                    )
            ) { entry ->
                val tab = entry.arguments?.getString("tab").orEmpty().ifBlank { null }
                val filter = entry.arguments?.getString("filter").orEmpty().ifBlank { null }
                TransactionsScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() },
                        showBackButton = true,
                        showFab = true,
                        initialTabName = tab,
                        initialLendFilterName = filter,
                        onOpenAddTransaction = { navController.navigate("add_transaction") },
                        onOpenAddLendOwe = { navController.navigate("add_transaction?tab=LEND_OWE") },
                        onEditTransaction = { tx ->
                            val geParam = tx.groupExpenseId.orEmpty()
                            navController.navigate("add_transaction?editTxId=${tx.id}&editGroupId=$geParam")
                        },
                        onEditLendOwe = { item ->
                            val txParam = item.linkedTransactionId.orEmpty()
                            navController.navigate("add_transaction?tab=LEND_OWE&editTxId=$txParam&editGroupId=${item.groupExpenseId}")
                        }
                )
            }

            composable(
                    route = "add_transaction?tab={tab}&editTxId={editTxId}&editGroupId={editGroupId}",
                    arguments = listOf(
                        navArgument("tab") { type = NavType.StringType; defaultValue = "" },
                        navArgument("editTxId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("editGroupId") { type = NavType.StringType; defaultValue = "" }
                    )
            ) { entry ->
                val tab = entry.arguments?.getString("tab").orEmpty().ifBlank { null }
                val editTxId = entry.arguments?.getString("editTxId").orEmpty().ifBlank { null }
                val editGroupId = entry.arguments?.getString("editGroupId").orEmpty().ifBlank { null }
                AddTransactionScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") },
                        initialTabName = tab,
                        editTransactionId = editTxId,
                        editGroupExpenseId = editGroupId
                )
            }

            composable("add_expense") {
                AddExpenseScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") }
                )
            }

            composable("add_income") {
                AddIncomeScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") }
                )
            }

            composable("add_saving_transfer") {
                AddSavingTransferScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") }
                )
            }

            composable("bank_accounts") {
                BankAccountsScreen(
                        viewModel = financeViewModel,
                        onBack = { navController.popBackStack() }
                )
            }

            composable(
                    route = "create_budget?mode={mode}&editId={editId}",
                    arguments = listOf(
                        navArgument("mode") { type = NavType.StringType; defaultValue = "GROUP" },
                        navArgument("editId") { type = NavType.StringType; defaultValue = "" }
                    )
            ) { entry ->
                val mode = entry.arguments?.getString("mode").orEmpty().ifBlank { "GROUP" }
                val editId = entry.arguments?.getString("editId").orEmpty().ifBlank { null }
                CreateBudgetScreen(
                        viewModel = budgetViewModel,
                        initialMode = mode,
                        editBudgetId = editId,
                        onBack = { navController.popBackStack() },
                        onCreated = { id ->
                            navController.popBackStack()
                            navController.navigate("budget_detail/$id")
                        }
                )
            }

            composable(
                    route = "budget_detail/{budgetId}",
                    arguments = listOf(navArgument("budgetId") { type = NavType.StringType })
            ) { entry ->
                val budgetId = entry.arguments?.getString("budgetId").orEmpty()
                BudgetDetailScreen(
                        budgetId = budgetId,
                        viewModel = budgetViewModel,
                        onBack = { navController.popBackStack() },
                        onAddGroupExpense = { id ->
                            navController.navigate("add_group_expense/$id")
                        },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") },
                        onOpenAddTransaction = { navController.navigate("add_transaction") },
                        onEditBudget = { id, mode ->
                            navController.navigate("create_budget?mode=$mode&editId=$id")
                        }
                )
            }

            composable(
                    route = "add_group_expense/{budgetId}",
                    arguments = listOf(navArgument("budgetId") { type = NavType.StringType })
            ) { entry ->
                val budgetId = entry.arguments?.getString("budgetId").orEmpty()
                AddGroupExpenseScreen(
                        budgetId = budgetId,
                        viewModel = budgetViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenBankAccounts = { navController.navigate("bank_accounts") }
                )
            }

            composable("recurring") {
                RecurringScreen(
                        viewModel = profileViewModel,
                        onBack = { navController.popBackStack() }
                )
            }
            }
        }
    }

    if (showAddSheet) {
        AddTransactionBottomSheet(
                onDismiss = { showAddSheet = false },
                onSelect = { option ->
                    showAddSheet = false
                    when (option) {
                        AddOption.EXPENSE -> navController.navigate("add_expense")
                        AddOption.INCOME -> navController.navigate("add_income")
                        AddOption.SAVING_TRANSFER -> navController.navigate("add_saving_transfer")
                    }
                }
        )
    }
}
