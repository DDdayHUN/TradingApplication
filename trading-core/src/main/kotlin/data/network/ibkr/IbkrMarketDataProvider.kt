package data.network.ibkr

import data.network.IMarketDataProvider
import domain.market.Quote
import domain.market.security.SecurityIdentifier
import application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import org.springframework.stereotype.Component
import java.util.UUID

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