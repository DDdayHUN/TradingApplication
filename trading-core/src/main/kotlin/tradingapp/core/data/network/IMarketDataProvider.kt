package tradingapp.core.data.network

import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.util.*

interface IMarketDataProvider {
    fun getQuote(userId: UUID, identifier: SecurityIdentifier): Result<Quote>
}