package tradingapp.core.api.dto

import tradingapp.core.domain.trader.TradingOrder
import java.time.Instant
import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class OrderResponse(
    val id: UUID,
    val securityIdentifier: SecurityIdentifierResponse,
    val signal: String,
    val amount: Int,
    val atPrice: Double,
    val timestamp: Instant
)

//===========================================================//

fun TradingOrder.toResponse(): OrderResponse {
    return OrderResponse(
        id = id,
        securityIdentifier = SecurityIdentifierResponse(
            isin = securityIdentifier.isin,
            tickerSymbol = securityIdentifier.tickerSymbol,
            currency = securityIdentifier.currency,
        ),
        signal = when (this.signal){
            is TradingOrder.Signal.Buy -> "Buy"
            is TradingOrder.Signal.Sell -> "Sell"
        },
        amount = when (val orderSignal = this.signal) {
            is TradingOrder.Signal.Buy -> orderSignal.amount
            is TradingOrder.Signal.Sell -> orderSignal.sellHoldings.sumOf { it.sellAmount }
        },
        atPrice = atPrice,
        timestamp = createdAt
    )
}