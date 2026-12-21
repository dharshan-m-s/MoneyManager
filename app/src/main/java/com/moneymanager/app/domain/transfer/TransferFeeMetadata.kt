package com.moneymanager.app.domain.transfer

/**
 * Fee-aware transfers keep the fee as a normal expense row. The relationship is recorded in the
 * existing TransactionEntity.metadataJson column, so no schema change is required and older rows
 * (with null metadata) remain ordinary transfers. The OUT leg stores the fee row id; the fee row
 * stores the owner leg id.
 */
object TransferFeeMetadata {
    private const val FEE_ID = "transferFeeTransactionId"
    private const val OWNER_ID = "transferFeeOwnerTransactionId"

    fun forOwner(feeTransactionId: Long): String = "{\"$FEE_ID\":$feeTransactionId}"

    fun forFee(ownerTransactionId: Long): String = "{\"$OWNER_ID\":$ownerTransactionId}"

    fun feeIdOf(raw: String?): Long? = extract(raw, FEE_ID)

    fun ownerIdOf(raw: String?): Long? = extract(raw, OWNER_ID)

    /** Removes only the fee pointer, preserving any other metadata keys on the transfer leg. */
    fun withoutFeeId(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val stripped = raw.replace(Regex("\"$FEE_ID\"\\s*:\\s*\\d+"), "")
            .replace(Regex(",\\s*\\}"), "}")
            .replace(Regex("\\{\\s*,"), "{")
            .trim()
        return stripped.takeIf { it.isNotBlank() && it != "{}" }
    }

    private fun extract(raw: String?, key: String): Long? {
        if (raw.isNullOrBlank()) return null
        val marker = "\"$key\""
        val at = raw.indexOf(marker)
        if (at < 0) return null
        val colon = raw.indexOf(':', at + marker.length)
        if (colon < 0) return null
        var i = colon + 1
        while (i < raw.length && raw[i].isWhitespace()) i++
        val start = i
        while (i < raw.length && raw[i].isDigit()) i++
        if (i == start) return null
        return raw.substring(start, i).toLongOrNull()
    }
}
