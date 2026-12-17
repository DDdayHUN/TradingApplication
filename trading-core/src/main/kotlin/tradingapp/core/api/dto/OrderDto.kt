package tradingapp.core.api.dto

import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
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
    val timestamp: Instant,
    val status: InteractiveBrokersOrder.Status,
    val filledQuantity: String? = null,
    val averageFillPrice: Double? = null,
)

//===========================================================//

fun InteractiveBrokersOrder.toResponse(): OrderResponse {
    return OrderResponse(
        id = tradingOrder.id,
        securityIdentifier = SecurityIdentifierResponse(
            isin = tradingOrder.securityIdentifier.isin,
            tickerSymbol = tradingOrder.securityIdentifier.tickerSymbol,
            currency = tradingOrder.securityIdentifier.currency,
        ),
        signal = when (this.tradingOrder.signal){
            is TradingOrder.Signal.Buy -> "Buy"
            is TradingOrder.Signal.Sell -> "Sell"
        },
        amount = when (val orderSignal = this.tradingOrder.signal) {
            is TradingOrder.Signal.Buy -> orderSignal.amount
            is TradingOrder.Signal.Sell -> orderSignal.sellHoldings.sumOf { it.sellAmount }
        },
        atPrice = tradingOrder.atPrice,
        timestamp = tradingOrder.createdAt,
        status = status,
        filledQuantity = filledQuantity,
        averageFillPrice = averageFillPrice
    )
}