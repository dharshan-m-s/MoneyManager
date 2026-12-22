package com.moneymanager.app.domain.reporting

import com.moneymanager.app.data.local.entity.TransactionEntity
import com.moneymanager.app.domain.model.TxnKind
import com.moneymanager.app.domain.model.TxnSubType

/**
 * A logical transfer presentation groups the two linked ledger legs (TRANSFER_OUT + TRANSFER_IN)
 * into one user-facing item for global histories. Both underlying records remain intact.
 */
data class LogicalTransfer(
    val outgoing: TransactionEntity,
    val incoming: TransactionEntity,
    /** Canonical id used for stable list keys / navigation. */
    val canonicalId: Long = outgoing.id,
    val occurredAtEpochMillis: Long = outgoing.occurredAtEpochMillis,
    val amountMinorUnits: Long = kotlin.math.abs(outgoing.debitMinorUnits).takeIf { it != 0L }
        ?: kotlin.math.abs(incoming.creditMinorUnits),
    val notes: String? = outgoing.notes?.takeIf { it.isNotBlank() } ?: incoming.notes?.takeIf { it.isNotBlank() },
    val fromAccountId: Long = outgoing.accountId,
    val toAccountId: Long = incoming.accountId
)

sealed interface TransactionListEntry {
    val key: String
    val occurredAtEpochMillis: Long
    val id: Long

    data class Single(val txn: TransactionEntity) : TransactionListEntry {
        override val key: String = "txn-${txn.id}"
        override val occurredAtEpochMillis: Long = txn.occurredAtEpochMillis
        override val id: Long = txn.id
    }

    data class Transfer(val transfer: LogicalTransfer) : TransactionListEntry {
        override val key: String = "transfer-${transfer.canonicalId}-${transfer.outgoing.id}-${transfer.incoming.id}"
        override val occurredAtEpochMillis: Long = transfer.occurredAtEpochMillis
        override val id: Long = transfer.canonicalId
    }
}

/** Principal movements (investment/loan/top-up) use transfer subtypes for their ledger effect,
 *  but they are single-sided account events, NOT linked transfer pairs. Never pair or edit them as
 *  transfers, and never let a "Not a spend" or category choice reclassify them into a transfer. */
fun isPrincipalMovement(txn: TransactionEntity): Boolean =
    txn.txnKind == TxnKind.INVESTMENT_CONTRIBUTION ||
        txn.txnKind == TxnKind.INVESTMENT_WITHDRAWAL ||
        txn.txnKind == TxnKind.LOAN_DISBURSEMENT ||
        txn.txnKind == TxnKind.LOAN_REPAYMENT ||
        txn.txnKind == TxnKind.STORED_VALUE_TOPUP

/** True only for a genuine linked transfer leg (not an investment/loan principal movement). */
fun isTransferLeg(txn: TransactionEntity): Boolean =
    (txn.txnSubType == TxnSubType.TRANSFER_IN || txn.txnSubType == TxnSubType.TRANSFER_OUT) &&
        !isPrincipalMovement(txn) &&
        (txn.linkedTransferTransactionId != null ||
            txn.isCreditCardBillPayment || txn.paysOffAccountId != null)

/**
 * Collapses linked transfer legs into one logical item. Unlinked/legacy transfer rows are kept
 * as single entries (so they never disappear). Non-transfer rows pass through unchanged.
 *
 * Deterministic canonicalization: prefer the TRANSFER_OUT leg as canonical; if both same subtype
 * or missing, use the lower id.
 */
fun collapseLinkedTransfers(rows: List<TransactionEntity>): List<TransactionListEntry> {
    if (rows.isEmpty()) return emptyList()
    val byId = rows.associateBy { it.id }
    val consumed = HashSet<Long>(rows.size * 2)
    val out = ArrayList<TransactionListEntry>(rows.size)

    for (txn in rows) {
        if (txn.id in consumed) continue
        if (!isTransferLeg(txn)) {
            consumed.add(txn.id)
            out.add(TransactionListEntry.Single(txn))
            continue
        }
        val peerId = txn.linkedTransferTransactionId
        val peer = peerId?.let { byId[it] }
        if (peer == null || !isTransferLeg(peer) || peer.id in consumed) {
            // Legacy/unlinked/missing counterpart: show as-is (single).
            consumed.add(txn.id)
            out.add(TransactionListEntry.Single(txn))
            continue
        }
        // Only pair when they point to each other or at least form a valid out/in pair.
        val validPair = (txn.linkedTransferTransactionId == peer.id && peer.linkedTransferTransactionId == txn.id) ||
            (txn.txnSubType != peer.txnSubType)
        if (!validPair) {
            consumed.add(txn.id)
            out.add(TransactionListEntry.Single(txn))
            continue
        }
        val outgoing = when {
            txn.txnSubType == TxnSubType.TRANSFER_OUT && peer.txnSubType == TxnSubType.TRANSFER_IN -> txn
            txn.txnSubType == TxnSubType.TRANSFER_IN && peer.txnSubType == TxnSubType.TRANSFER_OUT -> peer
            else -> if (txn.id <= peer.id) txn else peer
        }
        val incoming = if (outgoing.id == txn.id) peer else txn
        consumed.add(txn.id)
        consumed.add(peer.id)
        out.add(TransactionListEntry.Transfer(LogicalTransfer(outgoing = outgoing, incoming = incoming)))
    }
    return out
}

/** Convenience for screens that need only the canonical transaction for filtering/sorting. */
fun TransactionListEntry.asTransaction(): TransactionEntity = when (this) {
    is TransactionListEntry.Single -> txn
    is TransactionListEntry.Transfer -> transfer.outgoing
}

fun TransactionListEntry.matchesAccountFilter(accountId: Long?): Boolean {
    if (accountId == null) return true
    return when (this) {
        is TransactionListEntry.Single -> txn.accountId == accountId
        is TransactionListEntry.Transfer -> transfer.fromAccountId == accountId || transfer.toAccountId == accountId
    }
}
