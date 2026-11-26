package tradingapp.core.data.network.ibkr

import org.springframework.stereotype.Component
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import tradingapp.core.data.network.IMarketDataProvider
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.util.*

@Component
class IbkrMarketDataProvider(
    private val session: InteractiveBrokersSessionManager
): IMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun getQuote(userId: UUID, identifier: SecurityIdentifier): Result<Quote> {
        return runCatching {
            val client = session.getClientSession(userId)

            val price = client.getCurrentPrice(
                ticker = identifier.tickerSymbol,
                currency = identifier.currency
            )

            Quote(
                currentPrice = price
            )
        }
    }
}