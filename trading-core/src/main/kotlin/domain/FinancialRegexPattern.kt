package domain

object FinancialRegexPattern {
    /**
     * ISIN identifier format, specified by ISO 6166.
     */
    const val ISIN: String = """^[A-Z]{2}[A-Z0-9]{9}[0-9]$"""

    /**
     * Comprehensive global ticker format supporting equities, crypto,
     * international suffixes, indices (^), futures (=), and pairs (/).
     */
    const val TICKER_SYMBOL: String = """^[A-Z0-9.^=/\-]{1,15}$"""

    /**
     * Currency code format, specified by ISO 4217.
     */
    const val CURRENCY: String = """^[A-Z]{3}$"""
}