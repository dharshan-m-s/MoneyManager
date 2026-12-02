package com.moneymanager.app.domain.model

/**
 * Curated, typed institution directory used by account and card creation.
 *
 * Selection is always explicit: a user picks one of these identities (or deliberately enters a
 * custom one from the picker). No account type, issuer or bank relationship is ever inferred from
 * the text of an institution name.
 */
enum class InstitutionKind {
    BANK,
    CARD_ISSUER,
    WALLET,
    INVESTMENT,
    LENDER,
    TRANSIT
}

data class Institution(
    val name: String,
    val kind: InstitutionKind = InstitutionKind.BANK,
    val aliases: List<String> = emptyList(),
    val popular: Boolean = false
) {
    fun matches(raw: String?): Boolean {
        val normalized = normalizeInstitution(raw)
        if (normalized.isBlank()) return false
        return normalized == normalizeInstitution(name) ||
            aliases.any { normalizeInstitution(it) == normalized }
    }
}

internal fun normalizeInstitution(raw: String?): String =
    raw.orEmpty().trim().lowercase()
        .replace("&", "and")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

object InstitutionCatalog {

    private fun bank(
        name: String,
        aliases: List<String> = emptyList(),
        popular: Boolean = false
    ) = Institution(name, InstitutionKind.BANK, aliases, popular)

    private fun provider(
        name: String,
        kind: InstitutionKind,
        aliases: List<String> = emptyList()
    ) = Institution(name, kind, aliases)

    val banks: List<Institution> = listOf(
        bank(
            "State Bank of India",
            listOf(
                "SBI", "SBI Group Bank", "State Bank of Bikaner & Jaipur",
                "State Bank of Hyderabad", "State Bank of Mysore",
                "State Bank of Patiala", "State Bank of Travancore"
            ),
            popular = true
        ),
        bank("HDFC Bank", listOf("HDFC", "HDFC Bank Ltd"), popular = true),
        bank("ICICI Bank", listOf("ICICI", "ICICI Bank Ltd"), popular = true),
        bank("Axis Bank", listOf("Axis", "Axis Bank Ltd"), popular = true),
        bank("Akola Urban Cooperative Bank"),
        bank("The Nawanagar Co-operative Bank"),
        bank("Andhra Bank", listOf("Andhra Bank Ltd")),
        bank("Bandhan Bank"),
        bank("Bank of Baroda"),
        bank("Bank of India"),
        bank("Bank of Maharashtra"),
        bank("Canara Bank"),
        bank("Central Bank of India"),
        bank("City Union Bank"),
        bank("Corporation Bank"),
        bank("DBS Bank"),
        bank("DCB Bank"),
        bank("Deutsche Bank"),
        bank("Dhanlaxmi Bank", listOf("Dhanalakshmi Bank")),
        bank("Equitas Small Finance Bank"),
        bank("Federal Bank"),
        bank("IDBI Bank"),
        bank("IDFC FIRST Bank", listOf("IDFC First Bank")),
        bank("Indian Bank"),
        bank("Indian Overseas Bank"),
        bank("IndusInd Bank"),
        bank("ING Vysya Bank"),
        bank("Jammu & Kashmir Bank"),
        bank("Karnataka Bank"),
        bank("Karur Vysya Bank"),
        bank("Kotak Mahindra Bank", listOf("Kotak", "Kotak Mahindra")),
        bank("Lakshmi Vilas Bank"),
        bank("Nainital Bank"),
        bank("Oriental Bank of Commerce"),
        bank("Punjab & Sind Bank"),
        bank("Punjab National Bank", listOf("PNB")),
        bank("RBL Bank"),
        bank("South Indian Bank"),
        bank("Syndicate Bank"),
        bank("Tamilnad Mercantile Bank"),
        bank("AU Small Finance Bank", listOf("AU Small Finance")),
        bank("UCO Bank"),
        bank("Union Bank of India"),
        bank("United Bank of India"),
        bank("Vijaya Bank"),
        bank("YES Bank", listOf("Yes Bank"))
    )

    val popularBanks: List<Institution> = banks.filter { it.popular }

    private val cardIssuers = listOf(
        provider("SBI Card", InstitutionKind.CARD_ISSUER, listOf("SBI Cards")),
        provider("Bajaj Finance", InstitutionKind.CARD_ISSUER),
        provider("IDFC FIRST Bank Credit Card", InstitutionKind.CARD_ISSUER),
        provider("IndusInd Bank Credit Card", InstitutionKind.CARD_ISSUER)
    )

    private val prepaidProviders = listOf(
        provider("SBI Metro Card", InstitutionKind.TRANSIT, listOf("SBI Metro")),
        provider("Delhi Metro Rail Corporation", InstitutionKind.TRANSIT, listOf("DMRC")),
        provider("Namma Metro", InstitutionKind.TRANSIT),
        provider("Mumbai Metro", InstitutionKind.TRANSIT),
        provider("IRCTC", InstitutionKind.TRANSIT),
        provider("Paytm", InstitutionKind.WALLET),
        provider("PhonePe", InstitutionKind.WALLET),
        provider("Amazon Pay", InstitutionKind.WALLET),
        provider("Mobikwik", InstitutionKind.WALLET),
        provider("Freecharge", InstitutionKind.WALLET)
    )

    private val walletProviders = listOf(
        provider("Paytm", InstitutionKind.WALLET),
        provider("PhonePe", InstitutionKind.WALLET),
        provider("Google Pay", InstitutionKind.WALLET, listOf("GPay")),
        provider("Amazon Pay", InstitutionKind.WALLET),
        provider("Mobikwik", InstitutionKind.WALLET),
        provider("Freecharge", InstitutionKind.WALLET),
        provider("Airtel Money", InstitutionKind.WALLET),
        provider("JioMoney", InstitutionKind.WALLET, listOf("Jio Money"))
    )

    private val investmentProviders = listOf(
        provider("Zerodha", InstitutionKind.INVESTMENT),
        provider("Groww", InstitutionKind.INVESTMENT),
        provider("Upstox", InstitutionKind.INVESTMENT),
        provider("Angel One", InstitutionKind.INVESTMENT),
        provider("ICICI Direct", InstitutionKind.INVESTMENT),
        provider("HDFC Securities", InstitutionKind.INVESTMENT),
        provider("Kotak Securities", InstitutionKind.INVESTMENT),
        provider("SBI Securities", InstitutionKind.INVESTMENT),
        provider("Mutual Funds", InstitutionKind.INVESTMENT),
        provider("EPFO", InstitutionKind.INVESTMENT),
        provider("National Pension System", InstitutionKind.INVESTMENT, listOf("NPS"))
    )

    private val loanProviders = listOf(
        provider("Bajaj Finance", InstitutionKind.LENDER),
        provider("LIC Housing Finance", InstitutionKind.LENDER),
        provider("PNB Housing Finance", InstitutionKind.LENDER),
        provider("Home First Finance", InstitutionKind.LENDER)
    )

    /** The directory a given account type is allowed to choose from. */
    fun forType(type: AccountType): List<Institution> = when (type) {
        AccountType.BANK, AccountType.DEBIT_CARD -> banks
        AccountType.CREDIT_CARD -> dedupe(banks + cardIssuers)
        AccountType.PREPAID_CARD -> dedupe(banks + prepaidProviders)
        AccountType.WALLET -> walletProviders
        AccountType.INVESTMENT -> dedupe(banks + investmentProviders)
        AccountType.LOAN -> dedupe(banks + loanProviders)
        AccountType.CASH, AccountType.UNKNOWN -> emptyList()
    }

    /** Converts a legacy/imported name to the canonical directory name when it has an alias. */
    fun resolve(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isBlank()) return ""
        return banks.firstOrNull { it.matches(value) }?.name
            ?: (cardIssuers + prepaidProviders + walletProviders + investmentProviders + loanProviders)
                .firstOrNull { it.matches(value) }?.name
            ?: value
    }

    /** Whether two stored institution names refer to the same real-world issuer family. */
    fun sameFamily(first: String?, second: String?): Boolean {
        val a = first?.trim().orEmpty()
        val b = second?.trim().orEmpty()
        if (a.isBlank() || b.isBlank()) return false
        if (normalizeInstitution(a) == normalizeInstitution(b)) return true
        return banks.firstOrNull { it.matches(a) }?.matches(b) == true ||
            banks.firstOrNull { it.matches(b) }?.matches(a) == true ||
            (cardIssuers + prepaidProviders + walletProviders + investmentProviders + loanProviders)
                .any { it.matches(a) && it.matches(b) }
    }

    /** Short human label for a directory row. */
    fun kindLabel(institution: Institution): String = when (institution.kind) {
        InstitutionKind.BANK -> "Bank"
        InstitutionKind.CARD_ISSUER -> "Card issuer"
        InstitutionKind.WALLET -> "Wallet provider"
        InstitutionKind.INVESTMENT -> "Investment provider"
        InstitutionKind.LENDER -> "Lender"
        InstitutionKind.TRANSIT -> "Transit / stored value"
    }

    private fun dedupe(items: List<Institution>): List<Institution> {
        val seen = mutableSetOf<String>()
        return items.filter { seen.add(normalizeInstitution(it.name)) }
    }
}
