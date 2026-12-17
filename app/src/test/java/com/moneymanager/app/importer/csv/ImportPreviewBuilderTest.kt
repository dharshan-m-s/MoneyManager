package com.moneymanager.app.importer.csv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ImportPreviewBuilderTest {

    @Test
    fun `identical financial rows on different source lines are grouped for review but remain importable`() {
        val preview = preview(
            "2026/Jan/01 10:00:00,debit-transaction,expense,regular,upi,personal,Merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false",
            "2026/Jan/01 10:00:00,debit-transaction,expense,regular,upi,personal,Merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false",
            "2026/Jan/01 10:00:00,debit-transaction,expense,regular,upi,personal,Merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false"
        )

        assertEquals(3, preview.totalRows)
        assertEquals(3, preview.semanticallyValidRows)
        assertTrue(preview.problemRows.isEmpty())
        assertEquals(listOf(listOf(2, 3, 4)), preview.withinFileMatchGroups)
        assertEquals(3, preview.withinFileMatchRowCount)
        assertEquals(3, preview.validCandidates.map { it.rowNumber }.toSet().size)
        assertEquals(3, preview.validCandidates.map { it.dedupeFingerprint }.toSet().size)
    }

    @Test
    fun `different source rows do not create a match group`() {
        val preview = preview(
            "2026/Jan/01 10:00:00,debit-transaction,expense,regular,upi,personal,Merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false",
            "2026/Jan/02 10:00:00,debit-transaction,expense,regular,upi,personal,Merchant,Food,Test Bank,acc-1,bank,0,100,100000,null,null,,false,false"
        )

        assertEquals(2, preview.semanticallyValidRows)
        assertTrue(preview.withinFileMatchGroups.isEmpty())
        assertEquals(0, preview.withinFileMatchRowCount)
    }

    private fun preview(vararg rows: String): ImportPreview {
        val header = "Date,Type,SubType,Txn Type,Payment Type,Business/Personal," +
            "Merchant/Receiver/Sender,Category,Bank Name,Account Id,Account Type,Credit,Debit," +
            "Balance,Outstanding,Available Limit,Notes,Reimbursable,Reimbursed"
        val csv = buildString {
            appendLine(header)
            rows.forEach { appendLine(it) }
        }
        return ImportPreviewBuilder.build(ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)))
    }
}
