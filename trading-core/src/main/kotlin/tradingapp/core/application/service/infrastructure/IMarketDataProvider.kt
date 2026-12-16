package tradingapp.core.application.service.infrastructure

import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier

interface IMarketDataProvider {
    fun getQuote(securityIdentifier: SecurityIdentifier): Quote
}