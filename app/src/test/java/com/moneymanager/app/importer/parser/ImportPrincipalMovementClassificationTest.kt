package com.moneymanager.app.importer.parser

import com.moneymanager.app.domain.model.Money
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType
import com.moneymanager.app.domain.model.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.math.BigDecimal

class ImportPrincipalMovementClassificationTest {

    @Test
    fun principalAndStoredValueMovementsAreNotImportedAsTransfers() {
        val cases = listOf(
            TxnKind.INVESTMENT_CONTRIBUTION to TxnSubType.TRANSFER_IN,
            TxnKind.INVESTMENT_WITHDRAWAL to TxnSubType.TRANSFER_OUT,
            TxnKind.LOAN_DISBURSEMENT to TxnSubType.TRANSFER_IN,
            TxnKind.LOAN_REPAYMENT to TxnSubType.TRANSFER_OUT,
            TxnKind.STORED_VALUE_TOPUP to TxnSubType.TRANSFER_IN
        )

        cases.forEach { (kind, subtype) ->
            val result = ImportClassifier.classify(
                type = if (subtype == TxnSubType.TRANSFER_IN) {
                    TxnType.CREDIT_TRANSACTION
                } else {
                    TxnType.DEBIT_TRANSACTION
                },
                subType = subtype,
                kind = kind,
                credit = if (subtype == TxnSubType.TRANSFER_IN) Money.fromRupees(BigDecimal("100")) else Money.fromRupees(BigDecimal.ZERO),
                debit = if (subtype == TxnSubType.TRANSFER_OUT) Money.fromRupees(BigDecimal("100")) else Money.fromRupees(BigDecimal.ZERO)
            )

            assertEquals("$kind", ImportClassification.NOT_A_SPEND, result.classification)
            assertFalse("$kind must not count in statistics", result.classification.countsInStatistics)
        }
    }

    @Test
    fun actualCardBillPaymentRemainsATransfer() {
        val result = ImportClassifier.classify(
            type = TxnType.DEBIT_TRANSACTION,
            subType = TxnSubType.EXPENSE,
            kind = TxnKind.CC_BILL_PAYMENT,
            credit = Money.fromRupees(BigDecimal.ZERO),
            debit = Money.fromRupees(BigDecimal("100"))
        )

        assertEquals(ImportClassification.TRANSFER, result.classification)
    }
}
