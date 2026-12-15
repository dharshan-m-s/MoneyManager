package com.moneymanager.app.ui.modern.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.moneymanager.app.ui.components.LocalMmAnimatedVisibilityScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import com.moneymanager.app.ui.navigation.Destination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.moneymanager.app.ui.modern.screens.accountdetail.AccountDetailScreen
import com.moneymanager.app.ui.modern.screens.accounts.AccountsScreen
import com.moneymanager.app.ui.accounts.AccountsTab
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeFormSpec
import com.moneymanager.app.ui.modern.screens.accounts.AccountCreateScreen
import com.moneymanager.app.ui.modern.screens.accounts.BankLinkingScreen
import com.moneymanager.app.ui.modern.screens.accounts.BankSelectionScreen
import com.moneymanager.app.ui.modern.screens.accounts.AccountSelectionScreen
import com.moneymanager.app.ui.addtransaction.AddTransactionEntryPoint
import com.moneymanager.app.ui.modern.screens.addtransaction.AddTransactionScreen
import com.moneymanager.app.ui.modern.screens.billform.BillFormScreen
import com.moneymanager.app.ui.modern.screens.bills.BillsScreen
import com.moneymanager.app.ui.modern.screens.bills.BillHistoryScreen
import com.moneymanager.app.ui.modern.screens.bills.BillTypeSelectionScreen
import com.moneymanager.app.ui.modern.screens.budget.BudgetScreen
import com.moneymanager.app.ui.modern.screens.cash.CashScreen
import com.moneymanager.app.ui.modern.screens.creditcardform.CreditCardFormScreen
import com.moneymanager.app.ui.dashboard.DashboardBreakdownKind
import com.moneymanager.app.ui.modern.screens.dashboard.DashboardBreakdownScreen
import com.moneymanager.app.ui.modern.screens.dashboard.DashboardScreen
import com.moneymanager.app.ui.modern.screens.importer.ImportScreen
import com.moneymanager.app.ui.modern.screens.income.IncomeScreen
import com.moneymanager.app.ui.modern.screens.reimbursements.ReimbursementsScreen
import com.moneymanager.app.ui.modern.screens.search.SearchScreen
import com.moneymanager.app.ui.modern.screens.settings.AboutScreen
import com.moneymanager.app.ui.modern.screens.settings.AppearanceSettingsScreen
import com.moneymanager.app.ui.modern.screens.settings.FeedbackScreen
import com.moneymanager.app.ui.modern.screens.settings.OpenSourceScreen
import com.moneymanager.app.ui.modern.screens.settings.SettingsScreen
import com.moneymanager.app.ui.modern.screens.updater.AppUpdatesScreen
import com.moneymanager.app.ui.modern.screens.spendsummary.SpendSummaryScreen
import com.moneymanager.app.ui.modern.screens.spendsummary.CategoryTransactionsScreen
import com.moneymanager.app.ui.modern.screens.categories.CategoryEditorScreen
import com.moneymanager.app.ui.modern.screens.categories.CATEGORY_PICKER_CURRENT_KEY
import com.moneymanager.app.ui.modern.screens.categories.CATEGORY_SELECTION_KEY
import com.moneymanager.app.ui.modern.screens.categories.CategoryManagerScreen
import com.moneymanager.app.ui.modern.screens.categories.categorySelectionResult
import com.moneymanager.app.ui.modern.screens.transfer.TransferScreen
import com.moneymanager.app.ui.modern.screens.transactions.TransactionsScreen
import com.moneymanager.app.ui.modern.screens.transactiondetail.TransactionDetailScreen
import com.moneymanager.app.ui.modern.screens.transactionedit.TransactionEditScreen
import com.moneymanager.app.ui.modern.screens.accountedit.AccountEditScreen
import com.moneymanager.app.data.local.entity.BillerType
import com.moneymanager.app.ui.theme.MmColors

// Switching between primary sections should feel like changing workspaces, not
// pushing another page onto a stack. Detail flows retain the directional motion.
private val SHEET_ROUTES = setOf(
    Destination.AddTransaction.route,
    Destination.Transfer.route,
    Destination.BillForm.route,
    Destination.CreditCardForm.route,
    Destination.AccountEdit.route,
    Destination.AccountCreate.route,
    Destination.TransactionEdit.route,
    Destination.CategoryEditor.route,
    Destination.AccountSelection.route,
    Destination.BankSelection.route,
    Destination.BankLinking.route,
    Destination.BillTypeSelection.route
)

internal fun isSheetRoute(route: String): Boolean =
    SHEET_ROUTES.any { route.startsWith(it.substringBefore("?").substringBefore("/{")) }

@Composable
fun ModernNavHost(
    navController: NavHostController,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Back removes exactly one destination. A missing previous entry is a no-op, never a
    // jump to Home or Spend Summary.
    fun safeBack() {
        val currentRoute = navController.currentDestination?.route
        if (currentRoute == Destination.Dashboard.route) return
        navController.popBackStack()
    }

    fun go(route: String) {
        // launchSingleTop guards against duplicate navigations from a double tap.
        if (route == navController.currentDestination?.route) return
        navController.navigate(route) { launchSingleTop = true }
    }

    /**
     * Opens [route] in place of the current screen. The generic account editor uses this when
     * handing a credit card to the dedicated card form, so Back returns to the account instead
     * of the editor that would immediately redirect again.
     */
    fun replaceWith(route: String) {
        navController.popBackStack()
        if (route != navController.currentDestination?.route) {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    // Deleting an account/credit card is an intentional completed operation, not a Back: it must
    // return to the Accounts list rather than leave the stack on a detail/editor screen that now
    // references a deleted row. Everything above the list (the editor, and any stale detail) is
    // popped in one step. If the list is not on the stack (deep link), we open it.
    fun returnToAccountsAfterDelete() {
        val returned = navController.popBackStack(
            route = Destination.Accounts.route,
            inclusive = false
        )
        if (!returned) {
            navController.navigate(Destination.Accounts.route) { launchSingleTop = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Destination.Dashboard.route,
        // Preserve the parent sizing/inset policy, but do not shrink the destination viewport
        // for the floating dock. Its material overlays live page pixels; only scrollable content
        // receives bottom clearance.
        // Every destination starts on a real opaque page surface. This prevents an outgoing
        // route or the ambient root wash from showing through transparent screen layouts,
        // while glass chrome above the destination can still sample the live scrolling content.
        modifier = modifier.background(MmColors.background),
        // Keep navigation changes intentionally shallow. The page is also recorded once
        // for Liquid Glass; stacked scale/shared-element RenderNodes during a destination
        // switch are unnecessary and have caused HWUI prepareTree recursion on some devices.
        // No outgoing page is blended into the next destination's captured glass backdrop.
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {

        composable(Destination.Dashboard.route) {
            DashboardScreen(
                onOpenMore = onOpenMore,
                onSeeAllTransactions = { go(Destination.Transactions.route) },
                onSeeAllSpendAreas = { go(Destination.SpendSummary.route) },
                onSeeAllBills = { go(Destination.Bills.route) },
                onImportPrompt = { go(Destination.Import.route) },
                onOpenBudget = { go(Destination.Budget.route) },
                onOpenSearch = { go(Destination.Search.route) },
                onAddAccountIncome = {
                    go(Destination.AccountSelection.route("ACCOUNT_INCOME"))
                },
                onAddAccountSpend = {
                    go(Destination.AccountSelection.route("ACCOUNT_SPEND"))
                },
                onAddCashIncome = {
                    go(Destination.Cash.route)
                },
                onAddCashSpend = {
                    go(Destination.Cash.route)
                },
                onOpenCash = { go(Destination.Cash.route) },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) },
                onOpenBreakdown = { kind -> go(Destination.DashboardBreakdown.route(kind)) }
            )
        }

        composable(
            Destination.DashboardBreakdown.route,
            arguments = listOf(navArgument("kind") { type = NavType.StringType })
        ) { entry ->
            val kind = entry.arguments?.getString("kind")?.let { raw ->
                runCatching { DashboardBreakdownKind.valueOf(raw) }.getOrNull()
            } ?: DashboardBreakdownKind.BALANCE
            DashboardBreakdownScreen(
                kind = kind,
                onBack = { safeBack() },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) }
            )
        }

        composable(Destination.PersonalLoan.route) {
            CompositionLocalProvider(LocalMmAnimatedVisibilityScope provides this) {
                AccountsScreen(
                onBack = { safeBack() },
                initialTab = AccountsTab.LOANS,
                onAccountClick = { id -> go(Destination.AccountDetail.route(id)) },
                onAddType = { type -> go(Destination.AccountCreate.route(type)) }
            )
            }
        }
        composable(Destination.Accounts.route) {
            CompositionLocalProvider(LocalMmAnimatedVisibilityScope provides this) {
                AccountsScreen(
                onBack = { safeBack() },
                onAccountClick = { id -> go(Destination.AccountDetail.route(id)) },
                onAddType = { type ->
                    if (type == AccountType.CREDIT_CARD) {
                        go(Destination.CreditCardForm.route(null))
                    } else {
                        go(Destination.AccountCreate.route(type))
                    }
                },
                onAccountSettings = { go(Destination.Settings.route) },
                onEditAccount = { id -> go(Destination.AccountEdit.route(id)) },
                onEditCreditCard = { id -> go(Destination.CreditCardForm.route(id)) },
                // The central dock Add creates transactions only, so account creation lives
                // in the Accounts top bar and each empty state.
                showInlineAdd = true
                )
            }
        }
        composable(Destination.Bills.route) {
            BillsScreen(
                onBack = { safeBack() },
                // The "Bill & EMI Type" picker runs first so the form opens on the right template.
                onAddBiller = { go(Destination.BillTypeSelection.route) },
                onOpenBillHistory = { id, name -> go(Destination.BillHistory.route(id, name)) },
                onEditBiller = { id -> go(Destination.BillForm.route(id)) },
                onAddAccountIncome = {
                    go(Destination.AccountSelection.route("ACCOUNT_INCOME"))
                },
                onAddAccountSpend = {
                    go(Destination.AccountSelection.route("ACCOUNT_SPEND"))
                },
                onAddCashIncome = {
                    go(Destination.AddTransaction.route("CASH_INCOME", null))
                },
                onAddCashSpend = {
                    go(Destination.AddTransaction.route("CASH_SPEND", null))
                }
            )
        }
        composable(Destination.Transactions.route) {
            TransactionsScreen(
                onBack = { safeBack() },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) }
            )
        }

        composable(Destination.Income.route) {
            IncomeScreen(
                onBack = { safeBack() },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) }
            )
        }

        composable(
            route = Destination.TransactionDetail.route,
            arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getLong("transactionId") ?: return@composable
            TransactionDetailScreen(
                transactionId = transactionId,
                onBack = { safeBack() },
                onEdit = { id -> go(Destination.TransactionEdit.route(id)) },
                onDeleted = { safeBack() }
            )
        }

        composable(
            route = Destination.TransactionEdit.route,
            arguments = listOf(navArgument("transactionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val transactionId = backStackEntry.arguments?.getLong("transactionId") ?: return@composable
            val selection by backStackEntry.savedStateHandle
                .getStateFlow<android.os.Bundle?>(CATEGORY_SELECTION_KEY, null)
                .collectAsState()
            TransactionEditScreen(
                transactionId = transactionId,
                onBack = { safeBack() },
                onSaved = { safeBack() },
                onMoreCategories = { currentId ->
                    // Remember the current choice so the browser can highlight it and offer Clear.
                    backStackEntry.savedStateHandle[CATEGORY_PICKER_CURRENT_KEY] = currentId
                    // Editing a transfer's category must not bounce to the Transfer flow and lose edits.
                    backStackEntry.savedStateHandle["categoryPickerAllowTransferNav"] = false
                    go(Destination.CategoryPicker.route)
                },
                categorySelection = selection,
                onConsumeCategorySelection = {
                    backStackEntry.savedStateHandle[CATEGORY_SELECTION_KEY] = null
                }
            )
        }

        composable(
            route = Destination.AccountCreate.route,
            arguments = listOf(navArgument("accountType") { type = NavType.StringType })
        ) { backStackEntry ->
            val rawType = backStackEntry.arguments?.getString("accountType").orEmpty()
            val accountType = runCatching { AccountType.valueOf(rawType) }.getOrNull()
            if (accountType == null || !AccountTypeFormSpec.supportsCreation(accountType)) {
                LaunchedEffect(Unit) { safeBack() }
            } else {
                CompositionLocalProvider(LocalMmAnimatedVisibilityScope provides this) {
                    AccountCreateScreen(
                        accountType = accountType,
                        onBack = { safeBack() },
                        onSaved = { safeBack() }
                    )
                }
            }
        }

        composable(
            route = Destination.AccountEdit.route,
            arguments = listOf(navArgument("accountId") { type = NavType.LongType })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getLong("accountId") ?: return@composable
            AccountEditScreen(
                accountId = accountId,
                onBack = { safeBack() },
                onSaved = { safeBack() },
                onDeleted = { returnToAccountsAfterDelete() },
                onCreditCard = { id -> replaceWith(Destination.CreditCardForm.route(id)) }
            )
        }

        composable(Destination.Cash.route) {
            CashScreen(
                onBack = { safeBack() },
                onEditCash = { id -> go(Destination.AccountEdit.route(id)) },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) },
                onTransferToCash = { cashAccountId -> go(Destination.Transfer.route(cashAccountId)) }
            )
        }
        composable(Destination.SpendSummary.route) {
            SpendSummaryScreen(
                onBack = { safeBack() },
                onCategoryClick = { id -> go(Destination.CategoryTransactions.route(id)) },
                onRawCategoryClick = { name -> go(Destination.CategoryTransactions.route(-1L, name)) }
            )
        }
        composable(Destination.Categories.route) {
            CategoryManagerScreen(
                onBack = { safeBack() },
                onCreateCategory = { go(Destination.CategoryEditor.route()) },
                onEditCategory = { id -> go(Destination.CategoryEditor.route(id)) }
            )
        }
        composable(Destination.CategoryPicker.route) { pickerEntry ->
            val previous = navController.previousBackStackEntry?.savedStateHandle
            val currentId = previous?.get<Long?>(CATEGORY_PICKER_CURRENT_KEY)
            val allowTransferNav = previous?.get<Boolean>("categoryPickerAllowTransferNav") != false
            CategoryManagerScreen(
                onBack = { safeBack() },
                onCategorySelected = { id ->
                    previous?.set(CATEGORY_SELECTION_KEY, categorySelectionResult(id))
                    safeBack()
                },
                transferAction = if (allowTransferNav) {
                    com.moneymanager.app.ui.modern.screens.categories.TransferPickerAction.ADD_FLOW
                } else {
                    com.moneymanager.app.ui.modern.screens.categories.TransferPickerAction.EDIT_DISABLED
                },
                onTransferSelected = { _ ->
                    if (allowTransferNav) {
                        // Add flow: choosing the transfer category means "start a transfer" instead.
                        // Clear any stale selection so returning doesn't re-apply an old category.
                        previous?.set(CATEGORY_SELECTION_KEY, categorySelectionResult(null))
                        safeBack()
                        go(Destination.Transfer.route())
                    }
                    // Edit flow: Transfer is rendered disabled; no-op/callback not reachable.
                },
                selectedCategoryId = currentId,
                onClearSelection = {
                    previous?.set(CATEGORY_SELECTION_KEY, categorySelectionResult(null))
                    safeBack()
                },
                onCreateCategory = { go(Destination.CategoryEditor.route()) }
            )
        }
        composable(
            Destination.CategoryEditor.route,
            arguments = listOf(
                navArgument("categoryId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { entry ->
            val id = entry.arguments?.getLong("categoryId") ?: -1L
            CategoryEditorScreen(
                categoryId = id.takeIf { it > 0L },
                onBack = { safeBack() },
                onSaved = { safeBack() }
            )
        }
        composable(
            Destination.CategoryTransactions.route,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.LongType },
                navArgument("rawName") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { entry ->
            val id = entry.arguments?.getLong("categoryId") ?: -1L
            val rawName = entry.arguments?.getString("rawName")
            CategoryTransactionsScreen(
                categoryId = id,
                rawCategoryName = rawName,
                onBack = { safeBack() },
                onTransactionClick = { tx -> go(Destination.TransactionDetail.route(tx)) }
            )
        }
        composable(Destination.Reimbursements.route) {
            ReimbursementsScreen(
                onBack = { safeBack() },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) }
            )
        }
        composable(Destination.Settings.route) {
            SettingsScreen(
                onBack = { safeBack() },
                onImportStatement = { go(Destination.Import.route) },
                onBudget = { go(Destination.Budget.route) },
                onAppUpdates = { go(Destination.AppUpdates.route) },
                onAppearance = { go(Destination.Appearance.route) }
            )
        }
        composable(Destination.Appearance.route) {
            AppearanceSettingsScreen(onBack = { safeBack() })
        }
        composable(Destination.AppUpdates.route) { AppUpdatesScreen(onBack = { safeBack() }) }

        composable(Destination.Feedback.route) { FeedbackScreen(onBack = { safeBack() }) }
        composable(Destination.OpenSource.route) { OpenSourceScreen(onBack = { safeBack() }) }
        composable(Destination.About.route) { AboutScreen(onBack = { safeBack() }) }

        composable(Destination.Import.route) {
            ImportScreen(
                onBack = { safeBack() },
                onImportComplete = {
                    navController.navigate(Destination.Dashboard.route) {
                        popUpTo(Destination.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Destination.Search.route) {
            SearchScreen(
                onBack = { safeBack() },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) }
            )
        }

        composable(Destination.Budget.route) {
            BudgetScreen(onClose = { safeBack() })
        }

        composable(
            route = Destination.Transfer.route,
            arguments = listOf(navArgument("toAccountId") { type = NavType.LongType; defaultValue = -1L })
        ) { backStackEntry ->
            val toAccountId = backStackEntry.arguments?.getLong("toAccountId") ?: -1L
            TransferScreen(
                onBack = { safeBack() },
                onSaved = { safeBack() },
                preselectToAccountId = toAccountId.takeIf { it >= 0 }
            )
        }

        composable(Destination.BankSelection.route) {
            BankSelectionScreen(
                onBack = { safeBack() },
                onBankSelected = { bankName ->
                    go(Destination.BankLinking.route(bankName, AccountType.BANK))
                }
            )
        }

        composable(
            route = Destination.BankLinking.route,
            arguments = listOf(
                navArgument("bankName") { type = NavType.StringType },
                navArgument("accountType") { type = NavType.StringType; defaultValue = AccountType.BANK.name }
            )
        ) { backStackEntry ->
            val bankName = backStackEntry.arguments?.getString("bankName") ?: "Bank"
            val accountType = runCatching {
                AccountType.valueOf(backStackEntry.arguments?.getString("accountType").orEmpty())
            }.getOrNull() ?: AccountType.BANK
            BankLinkingScreen(
                bankName = bankName,
                accountType = accountType,
                onBack = { safeBack() },
                onSaved = {
                    safeBack()
                }
            )
        }

        composable(
            route = Destination.BillHistory.route,
            arguments = listOf(
                navArgument("billId") { type = NavType.LongType },
                navArgument("billName") { type = NavType.StringType; defaultValue = "Bill" }
            )
        ) { entry ->
            val billId = entry.arguments?.getLong("billId") ?: return@composable
            val billName = entry.arguments?.getString("billName") ?: "Bill"
            BillHistoryScreen(
                billId = billId,
                billName = billName,
                onBack = { safeBack() },
                onEdit = { id -> go(Destination.BillForm.route(id)) }
            )
        }

        composable(Destination.BillTypeSelection.route) {
            BillTypeSelectionScreen(
                onBack = { safeBack() },
                onBillTypeSelected = { billerType ->
                    go(Destination.BillForm.route(null, billerType.name))
                }
            )
        }

        composable(
            route = Destination.AccountDetail.route,
            arguments = listOf(navArgument("accountId") { type = NavType.LongType })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getLong("accountId") ?: return@composable
            CompositionLocalProvider(LocalMmAnimatedVisibilityScope provides this) {
                AccountDetailScreen(
                accountId = accountId,
                onBack = { safeBack() },
                onEditAccount = { id -> go(Destination.AccountEdit.route(id)) },
                onEditCreditCard = { id -> go(Destination.CreditCardForm.route(id)) },
                onTransactionClick = { id -> go(Destination.TransactionDetail.route(id)) },
                onAddAccountIncome = {
                    go(Destination.AddTransaction.route("ACCOUNT_INCOME", accountId))
                },
                onAddAccountSpend = {
                    go(Destination.AddTransaction.route("ACCOUNT_SPEND", accountId))
                },
                onAddCashIncome = {
                    go(Destination.AddTransaction.route("CASH_INCOME", null))
                },
                onAddCashSpend = {
                    go(Destination.AddTransaction.route("CASH_SPEND", null))
                },
                onPayCard = {
                    go(Destination.Transfer.route(accountId))
                },
                onTransferIn = {
                    go(Destination.Transfer.route(accountId))
                }
                )
            }
        }

        composable(
            route = Destination.CreditCardForm.route,
            arguments = listOf(navArgument("accountId") { type = NavType.LongType; defaultValue = -1L })
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getLong("accountId") ?: -1L
            CreditCardFormScreen(
                editingAccountId = accountId.takeIf { it >= 0 },
                onBack = { safeBack() },
                onSaved = { safeBack() },
                onDeleted = { returnToAccountsAfterDelete() }
            )
        }

        composable(
            route = Destination.BillForm.route,
            arguments = listOf(
                navArgument("billId") { type = NavType.LongType; defaultValue = -1L },
                navArgument("billType") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val billId = backStackEntry.arguments?.getLong("billId") ?: -1L
            val billType = backStackEntry.arguments?.getString("billType").orEmpty()
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { BillerType.valueOf(it) }.getOrNull() }
            BillFormScreen(
                editingBillId = billId.takeIf { it >= 0 },
                initialBillerType = billType,
                onBack = { safeBack() },
                onSaved = { safeBack() }
            )
        }

        composable(
            route = Destination.AccountSelection.route,
            arguments = listOf(navArgument("entryPoint") { type = NavType.StringType })
        ) { backStackEntry ->
            val entryPoint = backStackEntry.arguments?.getString("entryPoint") ?: "ACCOUNT_SPEND"
            val title = if (entryPoint == "ACCOUNT_INCOME") "Choose Account for Income" else "Choose Account for Spend"
            AccountSelectionScreen(
                title = title,
                onBack = { safeBack() },
                onAccountSelected = { accountId ->
                    navController.navigate(Destination.AddTransaction.route(entryPoint, accountId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Destination.AddTransaction.route,
            arguments = listOf(
                navArgument("entryPoint") { type = NavType.StringType },
                navArgument("accountId") { type = NavType.LongType; defaultValue = -1L }
            )
        ) { backStackEntry ->
            val entryPointArg = backStackEntry.arguments?.getString("entryPoint") ?: "ACCOUNT_SPEND"
            val accountIdArg = backStackEntry.arguments?.getLong("accountId") ?: -1L
            val entryPoint = when (entryPointArg) {
                "ACCOUNT_INCOME" -> AddTransactionEntryPoint.ACCOUNT_INCOME
                "ACCOUNT_SPEND" -> AddTransactionEntryPoint.ACCOUNT_SPEND
                "CASH_INCOME" -> AddTransactionEntryPoint.CASH_INCOME
                "CASH_SPEND" -> AddTransactionEntryPoint.CASH_SPEND
                else -> AddTransactionEntryPoint.ACCOUNT_SPEND
            }
            val selection by backStackEntry.savedStateHandle
                .getStateFlow<android.os.Bundle?>(CATEGORY_SELECTION_KEY, null)
                .collectAsState()
            AddTransactionScreen(
                entryPoint = entryPoint,
                preselectedAccountId = accountIdArg.takeIf { it >= 0 },
                onBack = { safeBack() },
                onSaved = {
                    val chooserRoute = Destination.AccountSelection.route(entryPointArg)
                    if (navController.previousBackStackEntry?.destination?.route == chooserRoute) {
                        navController.popBackStack(chooserRoute, inclusive = true)
                    } else {
                        safeBack()
                    }
                },
                onNavigateToTransfer = { go(Destination.Transfer.route()) },
                onMoreCategories = { currentId ->
                    backStackEntry.savedStateHandle[CATEGORY_PICKER_CURRENT_KEY] = currentId
                    backStackEntry.savedStateHandle["categoryPickerAllowTransferNav"] = true
                    go(Destination.CategoryPicker.route)
                },
                categorySelection = selection,
                onConsumeCategorySelection = {
                    backStackEntry.savedStateHandle[CATEGORY_SELECTION_KEY] = null
                }
            )
        }
    }
}
