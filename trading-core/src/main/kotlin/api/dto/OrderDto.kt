package api.dto

import domain.trader.TradingOrder
import java.util.*
import java.time.Instant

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
        amount = when (val orderSignal = this.signal){
            is TradingOrder.Signal.Buy -> orderSignal.amount
            /**
             * amugy mirt setbe van a sellHolding amikor 1 sellholdingot adunk el?
             * TODO fix this
             */
            is TradingOrder.Signal.Sell -> orderSignal.sellHoldings.first().amount
        },
        atPrice = atPrice,
        timestamp = createdAt
    )
}