package tradingapp.core.application.service.infrastructure.broker.ibkr.order

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.trader.ITraderService
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.InteractiveBrokersOrderEntity
import tradingapp.core.data.repository.order.sql.TradingOrderEntity
import tradingapp.core.data.repository.security.toDomain
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.domain.trader.SellSecurityHolding
import  tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder.Status
import java.util.*

//===========================================================//
//===========================================================//

@Component
class InteractiveBrokersOrderHandlerService(
    private val traderService: ITraderService,
    private val ibkrOrderRepository: IInteractiveBrokersOrderRepository
) {
    // TODO : Redo this class's event handlers, because they are half implemented.
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<InteractiveBrokersOrderHandlerService>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    fun handle(orderEvent: OrderEvent) {
        when (orderEvent) {
            is OrderEvent.Inactive      -> orderInactive(orderEvent)

            is OrderEvent.PendingSubmit -> orderPendingSubmit(orderEvent)
            is OrderEvent.PreSubmitted  -> orderPreSubmitted(orderEvent)
            is OrderEvent.Submitted     -> orderSubmitted(orderEvent)

            is OrderEvent.Filled        -> orderFilled(orderEvent)

            is OrderEvent.PendingCancel -> orderPendingCancel(orderEvent)
            is OrderEvent.PreCancelled  -> orderPreCancelled(orderEvent)
            is OrderEvent.Cancelled     -> orderCancelled(orderEvent)
        }
    }

    //===========================================================//
    //===========================================================//
    // Callback(s)

    private fun orderInactive(event: OrderEvent.Inactive) {
       val order = getOrder(event)

        if(!canUpdateStatus(order, Status.INACTIVE)) return

        updateStatus(order, Status.INACTIVE)

        m_Logger.info("IBKR order inactive with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderPendingSubmit(event: OrderEvent.PendingSubmit) {
        val order = getOrder(event)

        if(!canUpdateStatus(order, Status.PENDING_SUBMIT)) return

        updateStatus(order, Status.PENDING_SUBMIT)

        m_Logger.info("IBKR order pending submit with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderPreSubmitted(event: OrderEvent.PreSubmitted) {
        val order = getOrder(event)

        if(!canUpdateStatus(order, Status.PRE_SUBMITTED)) return

        updateStatus(order, Status.PRE_SUBMITTED)

        m_Logger.info("IBKR order pre submitted with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    // TODO [v1.0]: Handle partially filled orders. Basically do apply buy fill here as well.
    private fun orderSubmitted(event: OrderEvent.Submitted) {
        val order = getOrder(event)

        if(!canUpdateStatus(order, Status.SUBMITTED)) return
        updateStatus(order, Status.SUBMITTED)

        m_Logger.info("IBKR order submitted with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderFilled(event: OrderEvent.Filled) {
        val order = getOrder(event)

        if (!canUpdateStatus(order, Status.FILLED)) return

        val filledQuantity = event.filled.toBigDecimal().intValueExact()

        when (order.tradingOrder.action) {
            TradingOrderEntity.Action.BUY -> {
                applyBuyFill(
                    order = order,
                    averageFillPrice = event.averageFillPrice,
                    filledQuantity = event.filled.toInt()
                )
            }
            TradingOrderEntity.Action.SELL -> {

                val sellHoldings = requireNotNull(order.tradingOrder.sellHoldings) {
                    "Sell holdings must not be null."
                }

                applySellFill(
                    order = order,
                    averageFillPrice = event.averageFillPrice,
                    sellHoldings = sellHoldings.map{ it.toDomain() }.toSet(),
                )
            }
        }

        order.filledQuantity = event.filled
        order.averageFillPrice = event.averageFillPrice
        updateStatus(order, Status.FILLED)

        m_Logger.info("IBKR order filled with ID:{${order.tradingOrder.id}}, Quantity:{${event.filled}}, Average Fill Price:{${event.averageFillPrice}}")
    }

    //===========================================================//

    private fun orderPendingCancel(event: OrderEvent.PendingCancel) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()

        if (!canUpdateStatus(order, Status.PENDING_CANCEL)) return
        updateStatus(order, Status.PENDING_CANCEL)

        m_Logger.info("IBKR order pending cancellation with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderPreCancelled(event: OrderEvent.PreCancelled) {
        val order = getOrder(event)

        if (!canUpdateStatus(order, Status.PRE_CANCELLED)) return
        updateStatus(order, Status.PRE_CANCELLED)

        m_Logger.info("IBKR order pre cancelled with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderCancelled(event: OrderEvent.Cancelled) {
        val order = getOrder(event)

        if (!canUpdateStatus(order, Status.CANCELLED)) return
        updateStatus(order, Status.CANCELLED)

        m_Logger.info("IBKR order cancelled with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun getOrder(event: OrderEvent): InteractiveBrokersOrderEntity{
        return ibkrOrderRepository.getByIbkrOrderId(
            userId = event.userId,
            ibkrOrderId = event.orderId
        ).getOrThrow()
    }

    //===========================================================//

    private fun canUpdateStatus(order: InteractiveBrokersOrderEntity, newStatus: Status): Boolean {
        val currentStatus = order.status

        if(currentStatus == newStatus) return false
        if(currentStatus == Status.FILLED || currentStatus == Status.CANCELLED) return false

        return when (newStatus) {
            Status.INACTIVE -> true
            Status.PENDING_SUBMIT -> currentStatus == Status.INACTIVE
            Status.PRE_SUBMITTED -> currentStatus == Status.INACTIVE || currentStatus == Status.PENDING_SUBMIT
            Status.SUBMITTED -> currentStatus == Status.INACTIVE || currentStatus == Status.PENDING_SUBMIT || currentStatus == Status.PRE_SUBMITTED
            Status.FILLED -> true
            Status.PENDING_CANCEL -> currentStatus != Status.PRE_SUBMITTED
            Status.PRE_CANCELLED -> true
            Status.CANCELLED -> true
        }
    }

    //===========================================================//

    private fun updateStatus(order: InteractiveBrokersOrderEntity, newStatus: Status) {
        order.status = newStatus
        ibkrOrderRepository.save(order).getOrThrow()
    }

    //===========================================================//

    private fun applyBuyFill(order: InteractiveBrokersOrderEntity, averageFillPrice: Double, filledQuantity: Int, ) {
        val traderDomain = order.tradingOrder.trader.toDomain()

        traderDomain.applyBuyFill(
            price = averageFillPrice,
            amount = filledQuantity
        )

        traderService.updateTrader(traderDomain)
    }

    //===========================================================//

    // TODO : Redo this one as well saddly ://
    private fun applySellFill(order: InteractiveBrokersOrderEntity, averageFillPrice: Double, sellHoldings: Set<SellSecurityHolding>) {
        val traderDomain = order.tradingOrder.trader.toDomain()

        traderDomain.applySellFill(
            price = averageFillPrice,
            holdingsToSell = sellHoldings
        )

        traderService.updateTrader(traderDomain)
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    sealed interface OrderEvent {
        val userId: UUID
        val orderId: Int

        data class Inactive(override val userId: UUID, override val orderId: Int) : OrderEvent

        data class PendingSubmit(override val userId: UUID, override val orderId: Int): OrderEvent
        data class PreSubmitted(override val userId: UUID, override val orderId: Int): OrderEvent
        data class Submitted(override val userId: UUID, override val orderId: Int): OrderEvent

        data class Filled(override val userId: UUID, override val orderId: Int, val filled: String, val averageFillPrice: Double): OrderEvent

        data class PendingCancel(override val userId: UUID, override val orderId: Int): OrderEvent
        data class PreCancelled(override val userId: UUID, override val orderId: Int): OrderEvent
        data class Cancelled(override val userId: UUID, override val orderId: Int): OrderEvent
    }
}