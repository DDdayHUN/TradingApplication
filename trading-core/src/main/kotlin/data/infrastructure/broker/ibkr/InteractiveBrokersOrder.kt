package data.infrastructure.broker.ibkr

import data.infrastructure.broker.ibkr.InteractiveBrokersOrder.Status
import domain.trader.TradingOrder

data class InteractiveBrokersOrder(
    val tradingOrder: TradingOrder,
    val brokerOrderId: Int,
    val status: Status = Status.INACTIVE,
    val filledQuantity: String = "",
    val averageFillPrice: Double? = null
) {
    enum class Status {
        /**
         * Indicates that you are in the process of creating an order,
         * and you have not yet activated or transmitted it.
         */
        INACTIVE,

        /**
         * Indicates that you have transmitted your order,
         * but have not yet received confirmation that it has been accepted by the order destination.
         */
        PENDING_SUBMIT,

        /**
         * Indicates that an order have been received by an appropriate exchange,
         * but is waiting for a conditional to be met.
         * (i.e: waiting for a price to be hit, or market to be open)
         */
        PRE_SUBMITTED,

        /**
         * Indicates that the order has been accepted by an appropriate exchange
         * and is waiting to be matched with a buyer or a seller.
         * This can be partially accepted orders as well
         * (i.e: A buyer bought half of our order)
         */
        SUBMITTED,

        /**
         * The order has been completely filled.
         */
        FILLED,

        /**
         * Indicates that you have sent a request to cancel the order
         * but have not yet received cancel confirmation from the order destination.
         */
        PENDING_CANCEL,

        /**
         * Indicates that a cancellation request has been accepted by the system but that currently
         * the request is not being recognized, due to system, exchange or other issues.
         */
        PRE_CANCELLED,

        /**
         * Indicates that the balance of your order has been confirmed canceled by the system or destination.
         */
        CANCELLED
    }
}

fun TradingOrder.toInteractiveBrokersOrder(ibkrOrderId: Int): InteractiveBrokersOrder {
    return InteractiveBrokersOrder(
        tradingOrder = this,
        brokerOrderId = ibkrOrderId,
        status = Status.INACTIVE,
    )
}