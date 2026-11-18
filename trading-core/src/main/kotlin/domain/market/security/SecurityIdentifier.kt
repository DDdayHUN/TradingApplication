package domain.market.security

import domain.FinancialRegexPattern

//===========================================================//
/**
 * Represents a financial instrument identifier consisting of an ISIN,
 * an exchange code, and a ticker symbol.
 * 
 * The ISIN provides a globally unique identifier for the security,
 * while the exchange and symbol define its specific listing context.
 *
 * @param isin the 12-character International Securities Identification Number (ISIN).
 * @param tickerSymbol the ticker-symbol of the given security. (i.e: AAPL).
 * @param currency the currency in which the security is traded in. (i.e: USD).
 */
//===========================================================//

data class SecurityIdentifier(
    val isin: String,
    val tickerSymbol: String,
    val currency: String
) {
    init {
        require(isin.matches(Regex(FinancialRegexPattern.ISIN))) { "ISIN" }
        require(tickerSymbol.matches(Regex(FinancialRegexPattern.TICKER_SYMBOL))) { "TickerSymbol" }
        require(currency.matches(Regex(FinancialRegexPattern.CURRENCY))) { "Currency" }
    }
}