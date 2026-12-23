package tradingapp.core.api.dto

import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
import tradingapp.core.application.service.user.User
import tradingapp.core.domain.trader.TradingOrder
import java.time.Instant
import java.util.*

//===========================================================//
//===========================================================//
// Requests(s)

// TODO [v1.0] : Remove this or validate.
data class IbkrUserRequest(
    val accountId: String,
)

//===========================================================//
//===========================================================//
// Response(s)

data class IbkrAccountSummaryResponse(
    val availableFunds: Double?,
    val netLiquidation: Double?,
    val dailyPnL: Double?,
    val realizedPnL: Double?,
    val unrealizedPnL: Double?
)

//===========================================================//

data class IbkrOrderResponse(
    val id: UUID,
    val securityIdentifier: SecurityIdentifierResponse,
    val signal: String,
    val amount: Int,
    val atPrice: Double,
    val timestamp: Instant,
    val status: InteractiveBrokersOrder.Status,
    val filledQuantity: String? = null,
    val averageFillPrice: Double? = null
)

//===========================================================//

fun User.AccountSummary.toResponse(): IbkrAccountSummaryResponse {
    return IbkrAccountSummaryResponse(
        availableFunds = this.availableCapital,
        netLiquidation = this.netLiquidation,
        dailyPnL = this.dailyPnL,
        realizedPnL = this.realizedPnL,
        unrealizedPnL = this.unrealizedPnL
    )
}

//===========================================================//

fun InteractiveBrokersOrder.toResponse(): IbkrOrderResponse {
    return IbkrOrderResponse(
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
        atPrice = tradingOrder.signalPrice,
        timestamp = tradingOrder.createdAt,
        status = status,
        filledQuantity = filledQuantity,
        averageFillPrice = averageFillPrice
    )
}