package com.moneymanager.app.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moneymanager.app.data.local.dao.AccountDao
import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The account-type browser is an in-screen drill-down. Its Back action should return to
 * the All-types browser before the enclosing Accounts destination is popped.
 */
internal fun accountsBackTarget(
    selectedTab: AccountsTab,
    enteredFromAll: Boolean
): AccountsTab? = if (enteredFromAll && selectedTab != AccountsTab.ALL) AccountsTab.ALL else null

/**
 * One tab per supported [AccountType] (UNKNOWN is the importer's fallback bucket, not a type a
 * user can choose), plus an [ALL] overview. The Accounts screen shows only a compact subset of
 * these as chips; the full set lives behind the All account types browser.
 */
enum class AccountsTab(val label: String, val types: Set<AccountType>) {
    BANK("Bank accounts", setOf(AccountType.BANK)),
    DEBIT_CARDS("Debit cards", setOf(AccountType.DEBIT_CARD)),
    CREDIT_CARDS("Credit cards", setOf(AccountType.CREDIT_CARD)),
    WALLETS("Wallets", setOf(AccountType.WALLET)),
    PREPAID_CARDS("Prepaid cards", setOf(AccountType.PREPAID_CARD)),
    CASH("Cash", setOf(AccountType.CASH)),
    INVESTMENTS("Investments", setOf(AccountType.INVESTMENT)),
    LOANS("Loans and dues", setOf(AccountType.LOAN)),
    ALL("All account types", AccountType.entries.filter { it != AccountType.UNKNOWN }.toSet());

    companion object {
        /** Tabs offered directly on the Accounts screen. */
        val primary: List<AccountsTab> = listOf(
            AccountsTab.BANK,
            AccountsTab.CREDIT_CARDS,
            AccountsTab.WALLETS,
            AccountsTab.PREPAID_CARDS
        )

        /** The tab that owns an account type. Exactly one per supported type. */
        fun forType(type: AccountType): AccountsTab =
            entries.firstOrNull { it != ALL && type in it.types } ?: ALL
    }
}

/**
 * Total for one Accounts tab only. `FinancialSummary.isIncluded` is intentionally global: it
 * hides linked children because their parent already represents the same money there. On a
 * scoped tab such as Debit Cards, those children are the rows actually shown, so excluding them
 * made the overview read zero. Only the ALL tab still deduplicates children through parents.
 */
internal fun totalMinorForTab(
    accounts: List<AccountEntity>,
    tab: AccountsTab,
    inactive: Boolean
): Long {
    val candidates = accounts.filter { account ->
        account.accountType in tab.types &&
            !account.deleted &&
            if (inactive) {
                !account.active && !account.hide
            } else {
                account.active && !account.hide && !account.hideAccountTxns
            }
    }
    val counted = if (tab == AccountsTab.ALL) {
        candidates.filter { it.parentAccountId == null }
    } else {
        candidates
    }
    return counted.sumOf { account ->
        if (account.accountType == AccountType.CREDIT_CARD) {
            account.outstandingMinorUnits ?: 0L
        } else {
            account.currentBalanceMinorUnits
        }
    }
}

@HiltViewModel
class AccountsViewModel @Inject constructor(
    accountDao: AccountDao
) : ViewModel() {
    val accounts: StateFlow<List<AccountEntity>> = accountDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
