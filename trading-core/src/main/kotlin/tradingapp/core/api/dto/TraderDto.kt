package tradingapp.core.api.dto

import tradingapp.core.domain.algorithm.TradingAlgorithm
import tradingapp.core.domain.trader.Trader
import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class TraderResponse(
    val id: UUID,
    val securityIdentifier: SecurityIdentifierResponse,
    val availableCapital: Double,
    val reservedCapital: Double,
    val capital: Double,
    val holdings: List<SecurityHoldingResponse>,
    val algorithmType: String
)

//===========================================================//

fun Trader.toResponse(): TraderResponse {
    return TraderResponse(
        id = id,
        securityIdentifier = SecurityIdentifierResponse(
            isin = securityIdentifier.isin,
            tickerSymbol = securityIdentifier.tickerSymbol,
            currency = securityIdentifier.currency
        ),
        availableCapital = availableCapital,
        holdings = holdings.map { holding ->
            SecurityHoldingResponse(
                id = holding.id,
                entryPrice = holding.purchasePrice,
                amount = holding.amount
            )
        },
        algorithmType = TradingAlgorithm.typeTagOf(algorithm).getOrThrow(),
        reservedCapital = reservedCapital,
        capital = capital
    )
}