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
        m_Logger.info("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA ${event.orderId}")
        // Purposefully left empty, maybe we need to implement this later
    }

    //===========================================================//

    private fun orderPendingSubmit(event: OrderEvent.PendingSubmit) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        /*if (order.status != Status.INACTIVE) {
            m_Logger.debug("IBKR order pending submit failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }*/

        order.status = InteractiveBrokersOrder.Status.PENDING_SUBMIT
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order pending submit with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderPreSubmitted(event: OrderEvent.PreSubmitted) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        /*if (order.status != Status.PENDING_SUBMIT) {
            m_Logger.debug("IBKR order pre submitted failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }*/
        if(order.status == InteractiveBrokersOrder.Status.PRE_SUBMITTED) return

        order.status = InteractiveBrokersOrder.Status.PRE_SUBMITTED
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order pre submitted with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    // TODO [v1.0]: Handle partially filled orders. Basically do apply buy fill here as well.
    private fun orderSubmitted(event: OrderEvent.Submitted) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        if( order.status == InteractiveBrokersOrder.Status.FILLED ||
            order.status == InteractiveBrokersOrder.Status.CANCELLED ||
            order.status == InteractiveBrokersOrder.Status.SUBMITTED
        ) return

        order.status = InteractiveBrokersOrder.Status.SUBMITTED
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order submitted with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderFilled(event: OrderEvent.Filled) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        /*if (order.status != Status.SUBMITTED) {
            m_Logger.debug("IBKR order filled failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }*/
        if( order.status == InteractiveBrokersOrder.Status.FILLED) return

        when (order.tradingOrder.action) {
            TradingOrderEntity.Action.BUY -> {
                applyBuyFill(
                    order = order,
                    averageFillPrice = event.averageFillPrice,
                    filledQuantity = event.filled.toInt()
                )
            }
            TradingOrderEntity.Action.SELL -> {
                applySellFill(
                    order = order,
                    averageFillPrice = event.averageFillPrice,
                    sellHoldings = order.tradingOrder.sellHoldings!!.map{ it.toDomain() }.toSet(),
                )
            }
        }

        order.filledQuantity = event.filled
        order.averageFillPrice = event.averageFillPrice
        order.status = InteractiveBrokersOrder.Status.FILLED

        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order filled with ID:{${order.tradingOrder.id}}, Quantity:{${event.filled}}, Average Fill Price:{${event.averageFillPrice}}")
    }

    //===========================================================//

    private fun orderPendingCancel(event: OrderEvent.PendingCancel) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        if (order.status == InteractiveBrokersOrder.Status.FILLED           ||
            order.status == InteractiveBrokersOrder.Status.PENDING_CANCEL   ||
            order.status == InteractiveBrokersOrder.Status.PRE_CANCELLED    ||
            order.status == InteractiveBrokersOrder.Status.CANCELLED
        ) {
            m_Logger.debug("IBKR order pending cancelled failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }

        order.status = InteractiveBrokersOrder.Status.PENDING_CANCEL
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order pending cancellation with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderPreCancelled(event: OrderEvent.PreCancelled) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        if (order.status == InteractiveBrokersOrder.Status.FILLED           ||
            order.status == InteractiveBrokersOrder.Status.PRE_CANCELLED    ||
            order.status == InteractiveBrokersOrder.Status.CANCELLED
        ) {
            m_Logger.debug("IBKR order pre cancelled failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }

        order.status = InteractiveBrokersOrder.Status.PRE_CANCELLED
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order pre cancelled with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderCancelled(event: OrderEvent.Cancelled) {
        val order = ibkrOrderRepository.getByIbkrOrderId(userId = event.userId, ibkrOrderId = event.orderId).getOrThrow()
        if (order.status == InteractiveBrokersOrder.Status.FILLED           ||
            order.status == InteractiveBrokersOrder.Status.PENDING_CANCEL    ||
            order.status == InteractiveBrokersOrder.Status.CANCELLED
        ) {
            m_Logger.debug("IBKR order cancelled failed with ID:{${order.tradingOrder.id}}, Status:{${order.status}}")
            return
        }

        order.status = InteractiveBrokersOrder.Status.CANCELLED
        ibkrOrderRepository.save(order).getOrThrow()

        m_Logger.info("IBKR order cancelled with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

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