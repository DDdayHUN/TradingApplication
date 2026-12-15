package tradingapp.core.data.network.ibkr

import org.springframework.stereotype.Component
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersGatewayService
import tradingapp.core.data.network.IMarketDataProvider
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.util.*

@Component
class IbkrMarketDataProvider(
    private val gateway: InteractiveBrokersGatewayService
): IMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun getQuote(userId: UUID, identifier: SecurityIdentifier): Result<Quote> {
        return runCatching {
            val price = gateway.getCurrentPrice(identifier)

            Quote(
                currentPrice = price
            )
        }
    }
}