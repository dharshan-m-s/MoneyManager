package com.moneymanager.app.ui.accounts

import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.BusinessPersonal
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountsTabTotalTest {

    private fun account(
        id: Long,
        type: AccountType,
        balance: Long,
        parentId: Long? = null,
        active: Boolean = true
    ) = AccountEntity(
        id = id,
        sourceAccountId = "tab-total-$id",
        institutionName = "Bank",
        nickname = "Account $id",
        accountType = type,
        businessPersonal = BusinessPersonal.PERSONAL,
        openingBalanceMinorUnits = 0,
        currentBalanceMinorUnits = balance,
        parentAccountId = parentId,
        active = active,
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0
    )

    @Test
    fun debitCardTabCountsLinkedCardsInsteadOfDroppingThemAsChildren() {
        val bank = account(id = 1, type = AccountType.BANK, balance = 50_000L)
        val card = account(
            id = 2,
            type = AccountType.DEBIT_CARD,
            balance = 50_000L,
            parentId = bank.id
        )
        val accounts = listOf(bank, card)

        assertEquals(
            "the Debit cards page must show the balance of the cards it actually lists",
            50_000L,
            totalMinorForTab(accounts, AccountsTab.DEBIT_CARDS, inactive = false)
        )
        assertEquals(
            "ALL must still deduplicate the mirrored parent/child pair",
            50_000L,
            totalMinorForTab(accounts, AccountsTab.ALL, inactive = false)
        )
        assertEquals(
            "Bank tab still counts only the parent",
            50_000L,
            totalMinorForTab(accounts, AccountsTab.BANK, inactive = false)
        )
    }

    @Test
    fun inactiveDebitCardTabStillCountsItsLinkedCards() {
        val bank = account(id = 1, type = AccountType.BANK, balance = 20_000L, active = false)
        val card = account(
            id = 2,
            type = AccountType.DEBIT_CARD,
            balance = 20_000L,
            parentId = bank.id,
            active = false
        )
        val accounts = listOf(bank, card)

        assertEquals(
            20_000L,
            totalMinorForTab(accounts, AccountsTab.DEBIT_CARDS, inactive = true)
        )
        assertEquals(
            "ALL must still avoid counting an archived parent and child twice",
            20_000L,
            totalMinorForTab(accounts, AccountsTab.ALL, inactive = true)
        )
    }
}
