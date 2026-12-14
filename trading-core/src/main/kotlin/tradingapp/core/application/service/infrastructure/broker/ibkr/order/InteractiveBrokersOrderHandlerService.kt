package tradingapp.core.application.service.infrastructure.broker.ibkr.order

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder.Status
import tradingapp.core.application.service.trader.ITraderService
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.InteractiveBrokersOrderEntity
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.toEntity
import tradingapp.core.data.repository.order.ITradingOrderRepository
import tradingapp.core.data.repository.order.sql.TradingOrderEntity
import tradingapp.core.data.repository.order.sql.toEntity
import tradingapp.core.data.repository.security.toDomain
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.domain.trader.SellSecurityHolding
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

//===========================================================//
//===========================================================//

@Component
class InteractiveBrokersOrderHandlerService(
    private val traderService: ITraderService,
    private val tradingOrderRepository: ITradingOrderRepository,
    private val ibkrOrderRepository: IInteractiveBrokersOrderRepository
) {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<InteractiveBrokersOrderHandlerService>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    override fun submitOrderForUser(userId: UUID, order: TradingOrder) {
        val userEntity = userRepository.getById(userId).getOrThrow()
        val traderEntity = traderRepository.getById(order.traderId).getOrThrow()

        if (userEntity.portfolio.traders.none { it.id == traderEntity.id }) {
            throw IllegalArgumentException("Trader not found for user with ID: ${userEntity.id}")
        }

        val ibkrOrder = order.toInteractiveBrokersOrder(reserveOrderId(userId))

        val orderEntity = tradingOrderRepository.save(order.toEntity(traderEntity)).getOrThrow()
        val ibkrOrderEntity = ibkrOrderRepository.save(ibkrOrder.toEntity(orderEntity)).getOrThrow()

        try {
            val client = sessionManager.getClientSession(userId)
            val clientContract = createStockContract(ibkrOrder)
            val clientOrder = createMarketOrder(ibkrOrder)

            client.placeOrder(
                orderId = ibkrOrder.brokerOrderId,
                contract = clientContract,
                order = clientOrder
            )
        }
        catch(e: Exception) {
            ibkrOrderEntity.status = Status.CANCELLED
            ibkrOrderRepository.save(ibkrOrderEntity).getOrThrow()
            throw e
        }
    }

    //===========================================================//

    @Transactional
    fun handle(orderEvent: OrderEvent) {
        when (orderEvent) {
            is OrderEvent.Inactive      -> orderInactive(orderEvent)

            is OrderEvent.PendingSubmit -> orderPendingSubmit(orderEvent)
            is OrderEvent.PreSubmitted  -> orderPreSubmitted(orderEvent)
            is OrderEvent.Submitted     -> orderSubmitted(orderEvent)

            is OrderEvent.Filled        -> orderFilled(orderEvent)
            is OrderEvent.Execution     -> orderExecution(orderEvent)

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

    private fun orderSubmitted(event: OrderEvent.Submitted) {
        val order = getOrder(event)

        if(!canUpdateStatus(order, Status.SUBMITTED)) return
        updateStatus(order, Status.SUBMITTED)

        m_Logger.info("IBKR order submitted with ID:{${order.tradingOrder.id}}")
    }

    //===========================================================//

    private fun orderFilled(event: OrderEvent.Filled) {
        val order = getOrder(event)

        val brokerFilledQuantity = event.filled.toBigDecimal()
        val processedFilledQuantity = order.filledQuantity.ifBlank { "0" }.toBigDecimal()

        if (!canUpdateStatus(order, Status.FILLED)) return

        updateStatus(order, Status.FILLED)

        m_Logger.info("IBKR order filled with ID:{${order.tradingOrder.id}}, Quantity:{${event.filled}}, Average Fill Price:{${event.averageFillPrice}}")
    }

    //===========================================================//

    private fun orderExecution(event: OrderEvent.Execution){
        val order = getOrder(event)

        val prevFilledQuantity = order.filledQuantity.ifBlank { "0" }.toBigDecimal().intValueExact()

        val newFilledQuantity = event.cumulativeQuantity - prevFilledQuantity

        if (newFilledQuantity <= 0) return

        val requestedQuantity = when(order.tradingOrder.action) {
            TradingOrderEntity.Action.BUY -> {
                requireNotNull(order.tradingOrder.buyAmount)
            }

            TradingOrderEntity.Action.SELL -> {
                requireNotNull(order.tradingOrder.sellHoldings)
                    .sumOf { it.toDomain().sellAmount }
            }
        }

        when(order.tradingOrder.action) {
            TradingOrderEntity.Action.BUY -> {
                applyBuyFill(
                    order = order,
                    averageFillPrice = event.fillPrice,
                    filledQuantity = newFilledQuantity,
                )
            }

            TradingOrderEntity.Action.SELL -> {
                applyPartialSellFill(
                    order = order,
                    prevFilledQuantity = prevFilledQuantity,
                    filledQuantity = newFilledQuantity,
                    fillPrice = event.fillPrice,
                )
            }
        }

        order.filledQuantity = event.cumulativeQuantity.toString()
        order.averageFillPrice = event.averageFillPrice

        if (event.cumulativeQuantity == requestedQuantity && canUpdateStatus(order, Status.FILLED)){
            updateStatus(order, Status.FILLED)
        } else {
            ibkrOrderRepository.save(order).getOrThrow()
        }

        m_Logger.info(
            "IBKR order execution with ID:{${order.tradingOrder.id}}, " +
                    "ExecutionId:{${event.executionId}}, " +
                    "Quantity:{$newFilledQuantity}, " +
                    "TotalFilled:{${event.cumulativeQuantity}/$requestedQuantity}, " +
                    "FillPrice:{${event.fillPrice}}"
        )
    }

    //===========================================================//

    private fun orderPendingCancel(event: OrderEvent.PendingCancel) {
        val order = ibkrOrderRepository.getByIbkrOrderId(event.orderId).getOrThrow()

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
        return ibkrOrderRepository.getByIbkrOrderId(ibkrOrderId = event.orderId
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
            Status.PENDING_CANCEL -> currentStatus != Status.PRE_CANCELLED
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

    private fun applyPartialSellFill(order: InteractiveBrokersOrderEntity, prevFilledQuantity: Int, filledQuantity: Int, fillPrice: Double) {
        val sellHoldings = requireNotNull(order.tradingOrder.sellHoldings).map { it.toDomain() }.sortedBy { it.securityHoldingId }

        var skipQuantity = prevFilledQuantity
        var remainingQuantity = filledQuantity

        val holdingsToSell = mutableSetOf<SellSecurityHolding>()

        for (holding in sellHoldings) {
            if (remainingQuantity == 0) break

            val skippedQuantity = minOf(skipQuantity, holding.sellAmount)

            skipQuantity -= skippedQuantity

            val availableQuantity = holding.sellAmount - skippedQuantity

            if (availableQuantity == 0) continue

            val executionQuantity = minOf(availableQuantity, remainingQuantity)

            holdingsToSell.add(
                SellSecurityHolding(
                    securityHoldingId = holding.securityHoldingId,
                    sellAmount = executionQuantity,
                    fillAmount = executionQuantity
                )
            )

            remainingQuantity -= executionQuantity
        }

        applySellFill(
            order = order,
            averageFillPrice = fillPrice,
            sellHoldings = holdingsToSell
        )
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    sealed interface OrderEvent {
        val orderId: Int

        data class Inactive(override val orderId: Int) : OrderEvent

        data class PendingSubmit(override val orderId: Int): OrderEvent
        data class PreSubmitted(override val orderId: Int): OrderEvent
        data class Submitted(override val orderId: Int): OrderEvent

        data class Filled(override val orderId: Int, val filled: String, val averageFillPrice: Double): OrderEvent
        data class Execution(override val orderId: Int, val executionId: String, val filledQuantity: Int, val cumulativeQuantity: Int, val fillPrice: Double,  val averageFillPrice: Double): OrderEvent

        data class PendingCancel(override val orderId: Int): OrderEvent
        data class PreCancelled(override val orderId: Int): OrderEvent
        data class Cancelled(override val orderId: Int): OrderEvent
    }
}