package tradingapp.core.application.service.infrastructure.finnhub

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import tradingapp.core.application.service.infrastructure.IMarketDataProvider
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier

//===========================================================//
/**
 * Provider implementation that gets quote data from Finnhub.
 */
//===========================================================//

@Qualifier(value = "finnhub")
@Component
class FinnhubMarketDataProvider(
    private val client: FinnhubClient
) : IMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun getQuote(securityIdentifier: SecurityIdentifier): Quote {
        return client.getQuote(securityIdentifier)
            .getOrThrow()
            .toDomain()
    }
}
