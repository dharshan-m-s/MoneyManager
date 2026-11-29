package com.moneymanager.app.domain.model

import com.google.gson.Gson

/**
 * Type-specific account form metadata.
 *
 * The schema deliberately keeps one structured [AccountEntity.metadataJson] bucket instead of
 * adding nullable columns for every possible product. These fields are typed: they are only read
 * and written by the form for the account's own [AccountType], and never inferred from a bank or
 * issuer name.
 */
data class AccountTypeMetadata(
    val cardLast4: String = "",
    val expiry: String = "",
    val holding: String = "",
    val loanReference: String = "",
    val interestRate: String = "",
    val dueDateLabel: String = ""
)

object AccountTypeMetadataCodec {
    private val gson = Gson()

    fun decode(raw: String?): AccountTypeMetadata = when {
        raw.isNullOrBlank() -> AccountTypeMetadata()
        else -> runCatching { gson.fromJson(raw, AccountTypeMetadata::class.java) }
            .getOrNull() ?: AccountTypeMetadata()
    }

    fun encode(metadata: AccountTypeMetadata): String? =
        if (metadata == AccountTypeMetadata()) null else gson.toJson(metadata)
}

/** A form field that only appears for the account types where it has meaning. */
data class AccountMetadataField(
    val key: String,
    val label: String,
    val placeholder: String,
    val digitsOnly: Boolean = false,
    val maxLength: Int = 40
)

/** Labels and field visibility for the typed account creation/edit forms. */
object AccountTypeFormSpec {

    fun showInstitution(type: AccountType): Boolean = type != AccountType.CASH

    fun institutionLabel(type: AccountType): String = when (type) {
        AccountType.BANK -> "Bank name"
        AccountType.DEBIT_CARD -> "Card issuer"
        AccountType.CREDIT_CARD -> "Card issuer"
        AccountType.PREPAID_CARD -> "Card provider"
        AccountType.WALLET -> "Wallet provider"
        AccountType.INVESTMENT -> "Broker / institution"
        AccountType.LOAN -> "Lender"
        AccountType.CASH -> "Cash label"
        AccountType.UNKNOWN -> "Institution"
    }

    fun showReference(type: AccountType): Boolean = type != AccountType.CASH

    fun referenceLabel(type: AccountType): String = when (type) {
        AccountType.BANK -> "Account number"
        AccountType.DEBIT_CARD -> "Card number / reference"
        AccountType.CREDIT_CARD -> "Card number / reference"
        AccountType.PREPAID_CARD -> "Card number / reference"
        AccountType.WALLET -> "Wallet reference"
        AccountType.INVESTMENT -> "Holding reference"
        AccountType.LOAN -> "Loan account number"
        AccountType.CASH -> "Reference"
        AccountType.UNKNOWN -> "Reference"
    }

    fun referenceRequired(type: AccountType): Boolean = when (type) {
        AccountType.BANK,
        AccountType.DEBIT_CARD,
        AccountType.PREPAID_CARD,
        AccountType.INVESTMENT,
        AccountType.LOAN -> true
        else -> false
    }

    fun balanceLabel(type: AccountType): String = when (type) {
        AccountType.CREDIT_CARD, AccountType.LOAN -> "Amount outstanding"
        AccountType.INVESTMENT -> "Current value"
        else -> "Opening balance"
    }

    fun balanceSupportingText(type: AccountType): String = when (type) {
        AccountType.LOAN -> "How much you still owe. This is a liability, not spendable cash."
        AccountType.INVESTMENT -> "Current holding value. Investments are tracked in net worth, not spendable balance."
        AccountType.CREDIT_CARD -> "What the card currently owes. Handled by the dedicated card form."
        else -> "Starting balance for this account. Later transactions are applied on top."
    }

    fun fields(type: AccountType): List<AccountMetadataField> = when (type) {
        AccountType.DEBIT_CARD, AccountType.PREPAID_CARD -> listOf(
            AccountMetadataField("cardLast4", "Card last 4 digits", "1234", digitsOnly = true, maxLength = 4),
            AccountMetadataField("expiry", "Expiry", "MM/YY", maxLength = 5)
        )
        AccountType.INVESTMENT -> listOf(
            AccountMetadataField("holding", "Holding", "e.g. Nifty 50 index fund")
        )
        AccountType.LOAN -> listOf(
            AccountMetadataField("loanReference", "Loan reference", "Agreement or loan ID"),
            AccountMetadataField("interestRate", "Interest rate", "e.g. 8.5"),
            AccountMetadataField("dueDateLabel", "Next due date", "e.g. 05 Dec 2026")
        )
        else -> emptyList()
    }

    fun supportsCreation(type: AccountType): Boolean =
        type != AccountType.UNKNOWN && type != AccountType.CREDIT_CARD

    fun typePrefix(type: AccountType): String = when (type) {
        AccountType.BANK -> "BANK"
        AccountType.DEBIT_CARD -> "DEBIT"
        AccountType.CREDIT_CARD -> "CC"
        AccountType.PREPAID_CARD -> "PREPAID"
        AccountType.WALLET -> "WALLET"
        AccountType.CASH -> "CASH"
        AccountType.INVESTMENT -> "INV"
        AccountType.LOAN -> "LOAN"
        AccountType.UNKNOWN -> "OTHER"
    }
}
