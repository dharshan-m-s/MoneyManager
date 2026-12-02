package com.moneymanager.app.ui.components

import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeMetadata
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec
import com.moneymanager.app.domain.model.BusinessPersonal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WalletCardMaskingTest {
    @Test fun fullPanIsReducedToLastFourDigits() {
        assertEquals("•••• 1234", maskedCardNumberFromSourceId("4111111111111234"))
    }
    @Test fun accountReferenceKeepsOnlyLastFourDigits() {
        assertEquals("•••• 6058", maskedCardNumberFromSourceId("ICIC-x6058"))
    }
    @Test fun shortOrMissingIdentifiersDoNotLeak() {
        assertNull(maskedCardNumberFromSourceId(null))
        assertNull(maskedCardNumberFromSourceId(""))
        assertNull(maskedCardNumberFromSourceId("123"))
    }

    @Test fun pickerSubtitleShowsBankAndMaskedNumberForEachAccount() {
        fun account(last4: String) = AccountEntity(
            sourceAccountId = "BANK-$last4-ABCD1234",
            institutionName = "HDFC Bank",
            nickname = "Salary account",
            accountType = AccountType.BANK,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = 0,
            currentBalanceMinorUnits = 0,
            metadataJson = AccountTypeMetadataCodec.encode(
                AccountTypeMetadata(accountNumberLast4 = last4)
            ),
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )

        assertEquals("HDFC Bank  ·  •••• 1234", accountPickerSubtitle(account("1234")))
        assertEquals("HDFC Bank  ·  •••• 9876", accountPickerSubtitle(account("9876")))
    }

    @Test fun enteredMetadataWinsOverGeneratedSourceId() {
        fun account(
            type: AccountType,
            metadata: AccountTypeMetadata
        ) = AccountEntity(
            sourceAccountId = "GENERATED-4541-ABCD1234",
            institutionName = "State Bank of India",
            nickname = "SBI Savings",
            accountType = type,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = 0,
            currentBalanceMinorUnits = 0,
            metadataJson = AccountTypeMetadataCodec.encode(metadata),
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )

        assertEquals(
            "•••• 8901",
            AccountNumberDisplay.forAccount(
                account(AccountType.BANK, AccountTypeMetadata(accountNumberLast4 = "8901"))
            )
        )
        assertEquals(
            "•••• 6789",
            AccountNumberDisplay.forAccount(
                account(
                    AccountType.DEBIT_CARD,
                    AccountTypeMetadata(cardLast4 = "6789", accountNumberLast4 = "4541")
                )
            )
        )
        assertEquals(
            "•••• 2468",
            AccountNumberDisplay.forAccount(
                account(AccountType.PREPAID_CARD, AccountTypeMetadata(cardLast4 = "2468"))
            )
        )
    }

    @Test fun genericPickerSubtitleIncludesTypeAndMaskedNumber() {
        val account = AccountEntity(
            sourceAccountId = "BANK-GENERATED-4541",
            institutionName = "HDFC Bank",
            nickname = "Salary account",
            accountType = AccountType.BANK,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = 0,
            currentBalanceMinorUnits = 0,
            metadataJson = AccountTypeMetadataCodec.encode(
                AccountTypeMetadata(accountNumberLast4 = "1234")
            ),
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        assertEquals(
            "Bank  ·  HDFC Bank  ·  •••• 1234",
            accountTypePickerSubtitle(account)
        )
    }

    @Test fun selectedBankFieldIncludesBalanceAlongsideBankAndMaskedNumber() {
        val account = AccountEntity(
            sourceAccountId = "BANK-8901-ABCD1234",
            institutionName = "State Bank of India",
            nickname = "SBI Savings",
            accountType = AccountType.BANK,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = 0,
            currentBalanceMinorUnits = 250_000L,
            metadataJson = AccountTypeMetadataCodec.encode(
                AccountTypeMetadata(accountNumberLast4 = "8901")
            ),
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        assertEquals(
            "SBI Savings  ·  State Bank of India  ·  •••• 8901  ·  ₹2,500",
            bankAccountPickerValue(account)
        )
        assertEquals(
            "SBI Savings  ·  State Bank of India  ·  •••• 8901  ·  ••••",
            bankAccountPickerValue(account, hideAmounts = true)
        )
    }

    @Test fun importedAccountsKeepSourceIdFallback() {
        val imported = AccountEntity(
            sourceAccountId = "IMPORT-ABCD1234-4541",
            institutionName = "HDFC Bank",
            nickname = "Imported",
            accountType = AccountType.BANK,
            businessPersonal = BusinessPersonal.PERSONAL,
            openingBalanceMinorUnits = 0,
            currentBalanceMinorUnits = 0,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        assertEquals("•••• 4541", AccountNumberDisplay.forAccount(imported))
    }
}
