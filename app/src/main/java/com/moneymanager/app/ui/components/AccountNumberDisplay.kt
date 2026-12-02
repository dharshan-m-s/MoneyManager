package com.moneymanager.app.ui.components

import com.moneymanager.app.data.local.entity.AccountEntity
import com.moneymanager.app.domain.model.AccountType
import com.moneymanager.app.domain.model.AccountTypeMetadataCodec

/**
 * Display-safe account/card references.
 *
 * User-created accounts store the number the user actually entered in typed metadata. Generated
 * [AccountEntity.sourceAccountId] values are import/dedupe identifiers and may end in random
 * digits, so they are only a fallback for records created before metadata existed.
 */
internal object AccountNumberDisplay {
    /** Formats the last four digits of [value] without ever exposing the full value. */
    fun masked(value: String?): String? {
        val suffix = value?.filter(Char::isDigit)?.takeLast(4)?.takeIf { it.length == 4 }
            ?: return null
        return "•••• $suffix"
    }

    /** The reference the user entered for this account, with imported IDs as a fallback. */
    fun forAccount(account: AccountEntity): String? {
        val metadata = AccountTypeMetadataCodec.decode(account.metadataJson)
        val entered = when (account.accountType) {
            AccountType.BANK -> metadata.accountNumberLast4
            AccountType.CREDIT_CARD, AccountType.DEBIT_CARD, AccountType.PREPAID_CARD -> metadata.cardLast4
            else -> null
        }
        return masked(entered) ?: masked(account.sourceAccountId)
    }
}
