package tradingapp.core.data.network.finnhub

import org.springframework.stereotype.Component
import tradingapp.core.data.network.IMarketDataProvider
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.util.*

//===========================================================//
/**
 * Provider implementation that gets quote data from Finnhub.
 */
//===========================================================//
@Component
class FinnhubMarketDataProvider(
    private val client: FinnhubClient
) : IMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    // NOTE : Itt nincsen használva a UserId?
    override fun getQuote(userId: UUID, identifier: SecurityIdentifier): Result<Quote> {
        try {
            val ret = client.getQuote(identifier)
                .getOrThrow()
                .toDomain()

            return Result.success(ret)
        }
        catch (e: Exception) {
            return Result.failure(e)
        }
    }
}
