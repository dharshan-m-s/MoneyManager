package com.moneymanager.app.domain.billing

import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountTypeMetadata
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec

/**
 * Scoping for a manually entered "Estimated statement".
 *
 * A card-linked estimate is only a projection: the real amount comes from the card ledger when
 * the cycle closes. A value the user typed must survive background syncs and form reopenings
 * while it still belongs to the same due date, but must not keep overriding a later cycle once
 * that occurrence has been paid or rolled forward.
 *
 * The flag lives in [AccountEntity.metadataJson] so older databases (which have no such flag)
 * read as fully auto-managed and need no schema migration.
 */
object CreditCardEstimateMetadata {

    fun isManualFor(account: AccountEntity, dueEpochMillis: Long): Boolean {
        val metadata = AccountTypeMetadataCodec.decode(account.metadataJson)
        return metadata.estimatedAmountManuallySet &&
            metadata.estimatedAmountManualForDueDateEpochMillis == dueEpochMillis
    }

    /** Metadata written by the card form, which also owns the visible last-four digits. */
    fun forCardSave(
        account: AccountEntity,
        dueEpochMillis: Long,
        estimateEdited: Boolean,
        cardLast4: String
    ): String? {
        val metadata = AccountTypeMetadataCodec.decode(account.metadataJson)
            .copy(cardLast4 = cardLast4)
        return encode(manualScope(metadata, dueEpochMillis, estimateEdited))
    }

    /** Metadata written by the bill form when a card-linked bill amount was edited. */
    fun forBillSave(
        account: AccountEntity,
        dueEpochMillis: Long,
        amountEdited: Boolean
    ): String? {
        val metadata = AccountTypeMetadataCodec.decode(account.metadataJson)
        return encode(manualScope(metadata, dueEpochMillis, amountEdited))
    }

    /** Clear an override that no longer matches the occurrence the bill is currently paying. */
    fun clearedIfStale(account: AccountEntity, activeDueEpochMillis: Long, now: Long): AccountEntity? {
        val metadata = AccountTypeMetadataCodec.decode(account.metadataJson)
        if (!metadata.estimatedAmountManuallySet ||
            metadata.estimatedAmountManualForDueDateEpochMillis == activeDueEpochMillis
        ) {
            return null
        }
        return account.copy(
            metadataJson = encode(
                metadata.copy(
                    estimatedAmountManuallySet = false,
                    estimatedAmountManualForDueDateEpochMillis = null
                )
            ),
            updatedAtEpochMillis = now
        )
    }

    private fun manualScope(
        metadata: AccountTypeMetadata,
        dueEpochMillis: Long,
        edited: Boolean
    ): AccountTypeMetadata {
        val stillScoped = metadata.estimatedAmountManuallySet &&
            metadata.estimatedAmountManualForDueDateEpochMillis == dueEpochMillis
        return if (edited) {
            metadata.copy(
                estimatedAmountManuallySet = true,
                estimatedAmountManualForDueDateEpochMillis = dueEpochMillis
            )
        } else if (stillScoped) {
            metadata
        } else {
            metadata.copy(
                estimatedAmountManuallySet = false,
                estimatedAmountManualForDueDateEpochMillis = null
            )
        }
    }

    private fun encode(metadata: AccountTypeMetadata): String? =
        AccountTypeMetadataCodec.encode(metadata)
}
