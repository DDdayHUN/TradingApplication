package tradingapp.core.domain

object FinancialRegex {
    /**
     * ISIN identifier tradingapp.core.format, specified by ISO 6166.
     */
    val ISIN = Regex("^[A-Z]{2}[A-Z0-9]{9}[0-9]$")

    /**
     * Comprehensive global ticker tradingapp.core.format supporting equities, crypto,
     * international suffixes, indices (^), futures (=), and pairs (/).
     */
    val TICKER_SYMBOL = Regex("^[A-Z0-9.^=/-]{1,15}$")

    /**
     * Currency code tradingapp.core.format, specified by ISO 4217.
     */
    val CURRENCY = Regex("^[A-Z]{3}$")
}