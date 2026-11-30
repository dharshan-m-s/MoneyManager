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
}
