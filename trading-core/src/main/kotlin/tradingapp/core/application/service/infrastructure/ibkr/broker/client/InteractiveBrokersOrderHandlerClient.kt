package tradingapp.core.application.service.infrastructure.ibkr.broker.client

import com.ib.client.Contract
import com.ib.client.Decimal
import com.ib.client.protobuf.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersUser
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.trader.TradingOrder
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalAtomicApi::class)
class InteractiveBrokersOrderHandlerClient : InteractiveBrokersClient {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_OrderHandlerService: InteractiveBrokersOrderHandlerService

    private var m_AwaitInitOrderId = CompletableDeferred<Unit>()
    private val m_NextOrderId = AtomicInteger(-1)

    private val m_MarketDataRequestId = AtomicInteger(0)
    private val m_PendingQuote = AtomicReference<Pair<Int, CompletableDeferred<Quote>>?>(null)

    //===========================================================//

    private var m_State = State.INACTIVE
    private val m_ObjectMutex = Mutex()

    private val m_Logger = logger<InteractiveBrokersClient>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    suspend fun submitOrder(ibkrUser: InteractiveBrokersUser, ibkrOrder: InteractiveBrokersOrder) {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        val contract = createStockContract(ibkrOrder.tradingOrder.securityIdentifier)
        val order = createMarketOrder(ibkrUser.accountId, ibkrOrder)

        m_Client.placeOrderProtoBuf(
            PlaceOrderRequestProto.PlaceOrderRequest.newBuilder()
                .setOrderId(ibkrOrder.brokerOrderId)
                .setContract(contract)
                .setOrder(order)
                .build()
        )

        m_Logger.info(
            "IBKR order sent to IBKR Gateway for user with ID:{{}}, OrderId:{{}}, Symbol:{{}}, Action:{{}}, Quantity:{{}}",
            ibkrUser.userId,
            ibkrOrder.brokerOrderId,
            contract.symbol,
            order.action,
            order.totalQuantity
        )
    }

    //===========================================================//

    suspend fun cancelOrder(ibkrUser: InteractiveBrokersUser, ibkrOrder: InteractiveBrokersOrder) {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        m_Client.cancelOrderProtoBuf(
            CancelOrderRequestProto.CancelOrderRequest.newBuilder()
                .setOrderId(ibkrOrder.brokerOrderId)
                .setOrderCancel(OrderCancelProto.OrderCancel.newBuilder().build())
                .build()
        )

        m_Logger.info(
            "IBKR order cancellation sent to IBKR Gateway for user with ID:{{}}, OrderId:{{}}",
            ibkrUser.userId,
            ibkrOrder.brokerOrderId
        )
    }

    //===========================================================//

    suspend fun getQuote(securityIdentifier: SecurityIdentifier): Quote {
        val requestId = m_MarketDataRequestId.getAndIncrement()
        val result = CompletableDeferred<Quote>()
        val pending = requestId to result

        val contract = Contract().apply {
          symbol(securityIdentifier.tickerSymbol)
          secType("STK")
          exchange("SMART")
          currency(securityIdentifier.currency)
        }

        try {
            m_Client.reqMarketDataTypeProtoBuf(MarketDataTypeRequestProto.MarketDataTypeRequest.newBuilder().setMarketDataType(3).build())
            m_PendingQuote.set(pending)
            m_Client.reqMktData(requestId, contract, "", false, false, null)

            return result.await()
        }
        finally {
            m_PendingQuote.compareAndSet(pending, null)
            m_Client.cancelMktData(requestId)
        }
    }

    //===========================================================//

    suspend fun reserveOrderId(): Int {
        check(isActive()) { "IBKR client is not active with ID:{${m_ClientId}}" }

        val orderId = m_NextOrderId.getAndIncrement()
        check(orderId >= 0) { "IBKR Gateway has not provided a valid order id for client with ID:{${m_ClientId}}" }

        return orderId
    }

    //===========================================================//
    //===========================================================//
    // IBKR Method(s)

    override fun nextValidIdProtoBuf(p0: NextValidIdProto.NextValidId?) {
        if(p0 == null) {
            m_Logger.debug("Received invalid IBKR nextValidIdProtoBuf() message. Message: {}", p0)
            return
        }

        m_NextOrderId.updateAndGet { current ->
            maxOf(current, p0.orderId)
        }

        m_AwaitInitOrderId.complete(Unit)
    }

    //===========================================================//

    override fun orderStatusProtoBuf(p0: OrderStatusProto.OrderStatus?) {
        if (p0 == null) {
            m_Logger.debug("Received invalid IBKR orderStatusProtoBuf() message. Message: {}", p0)
            return
        }

        when(p0.status) {
            "Inactive" -> {
                m_OrderHandlerService.handle(InteractiveBrokersOrderHandlerService.OrderEvent.Inactive(p0.orderId))
            }
            "PendingSubmit" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingSubmit(p0.orderId)
                )
            }
            "PreSubmitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreSubmitted(p0.orderId)
                )
            }
            "Submitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Submitted(p0.orderId)
                )
            }
            "Filled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Filled(p0.orderId)
                )
            }
            "PendingCancel" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingCancel(p0.orderId)
                )
            }
            "PreCancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreCancelled(p0.orderId)
                )
            }
            "Cancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Cancelled(p0.orderId)
                )
            }
        }
    }

    //===========================================================//

    override fun tickPriceProtoBuf(p0: TickPriceProto.TickPrice?) {
        if (p0 == null || !p0.price.isFinite() || p0.price <= 0)  {
            m_Logger.debug("Received invalid IBKR tickPriceProtoBuf() message. Message: {}", p0)
            return
        }

        val (requestId, result) = m_PendingQuote.get() ?: return
        if (requestId != p0.reqId) return

        when (p0.tickType) {
            4, 68, 9, 75 -> result.complete(Quote(currentPrice = p0.price))
        }
    }

    //===========================================================//

    override fun execDetailsProtoBuf(p0: ExecutionDetailsProto.ExecutionDetails?) {
        if(
            p0 == null ||
            !p0.hasExecution() ||
            p0.execution.clientId != m_ClientId ||
            p0.execution.execId.isBlank() ||
            p0.execution.shares.toBigDecimal().signum() <= 0 ||
            p0.execution.price.isInfinite() ||
            p0.execution.price.isNaN() ||
            p0.execution.price <= 0.0
        ) {
            m_Logger.debug("Received invalid IBKR execDetailsProtoBuf() message. Message: {}", p0)
            return
        }

        val execution = p0.execution

        m_OrderHandlerService.handle(
            orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Execution(
                orderId = execution.orderId,
                executionId = execution.execId,
                cumulativeQuantity = execution.cumQty.toBigDecimal().intValueExact(),
                filledQuantity = execution.shares.toBigDecimal().intValueExact(),
                fillPrice = execution.price,
                averageFillPrice = execution.avgPrice
            )
        )
    }

    //===========================================================//

    override fun errorProtoBuf(p0: ErrorMessageProto.ErrorMessage?) {
        if(p0 == null) {
            m_Logger.debug("Received invalid IBKR errorProtoBuf() message. Message: {}", p0)
            return
        }

        val originalErrorMsg = "Original error message sent by IBKR Gateway: Code:{${p0.errorCode}}, Message: ${p0.errorMsg}"

        when(p0.errorCode) {
            161 -> m_Logger.warn("Order cancellation rejected. Reason: The given order was not in a cancellable state. $originalErrorMsg")
            399 -> m_Logger.warn("Stock market closed. $originalErrorMsg")
            10147 -> m_Logger.error("Order cancellation rejected. Reason: No order was found with the given ID. This may indicate an order synchronisation problem. $originalErrorMsg")
            10167 -> m_Logger.warn("IBKR market data subscription is not active. $originalErrorMsg")
            else -> super.errorProtoBuf(p0)
        }
    }

    //===========================================================//
    //===========================================================//
    // Lifecycle Method(s)

    override suspend fun isActive(): Boolean {
        m_ObjectMutex.withLock {
            return m_State == State.ACTIVE && super.state() == State.ACTIVE
        }
    }

    //===========================================================//

    override suspend fun start() {
        m_ObjectMutex.withLock {
            startWithoutLock()
        }
    }

    //===========================================================//

    override suspend fun stop() {
        m_ObjectMutex.withLock {
            stopWithoutLock()
        }
    }

    //===========================================================//

    override suspend fun restart() {
        m_ObjectMutex.withLock {
            stopWithoutLock()
            startWithoutLock()
        }
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private suspend fun startWithoutLock() {
        if(m_State == State.ACTIVE && super.state() == State.ACTIVE) return

        try {
            m_AwaitInitOrderId = CompletableDeferred()

            // Start base
            super.start()

            // Fetch order id - we get this by default on startup
            try {
                withTimeout(3_000.milliseconds) {
                    m_AwaitInitOrderId.await()
                    if (m_NextOrderId.get() == -1) throw IllegalStateException("IBKR has no next order id.")
                }
            }
            catch (_: TimeoutCancellationException) {
                throw TimeoutException("IBKR next order id timed out.")
            }

            m_State = State.ACTIVE
            m_Logger.info("Successfully established connection with IBKR Gateway for order handler client with ID:{$m_ClientId}")
        }
        catch(e: Exception) {
            m_NextOrderId.set(-1)
            super.stop()

            m_Logger.warn("Unable to establish connection with IBKR Gateway for order handler client with ID:{$m_ClientId}", e)
        }
    }

    //===========================================================//

    private suspend fun stopWithoutLock() {
        if(m_State == State.INACTIVE && super.state() == State.INACTIVE) return

        m_NextOrderId.set(-1)
        m_PendingQuote.getAndSet(null)?.second?.cancel()

        super.stop()

        m_State = State.INACTIVE
        m_Logger.info("Successfully closed IBKR order handler client with ID:{${m_ClientId}}")
    }

    //===========================================================//

    private fun createStockContract(securityIdentifier: SecurityIdentifier): ContractProto.Contract {
        return ContractProto.Contract.newBuilder()
            .setSymbol(securityIdentifier.tickerSymbol)
            .setSecType("STK")
            .setExchange("SMART")
            .setCurrency(securityIdentifier.currency)
            .build()
    }

    //===========================================================//

    private fun createMarketOrder(accountId: String, order: InteractiveBrokersOrder): OrderProto.Order {
        val tradingOrderSignal = order.tradingOrder.signal
        val action = if(tradingOrderSignal is TradingOrder.Signal.Buy) "BUY" else "SELL"
        val quantity = when (tradingOrderSignal) {
            is TradingOrder.Signal.Buy -> tradingOrderSignal.amount.toDouble()
            is TradingOrder.Signal.Sell -> tradingOrderSignal.sellHoldings.sumOf { (_, amount) -> amount }.toDouble()
        }

        return OrderProto.Order.newBuilder()
            .setAccount(accountId)
            .setAction(action)
            .setOrderType("MKT")
            .setTotalQuantity((Decimal.get(quantity)).toString())
            .setTif("DAY")
            .setOrderId(order.brokerOrderId)
            .setTransmit(true)
            .build()
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(clientId: Int, ibkrGateway: InteractiveBrokersGatewayService, orderHandlerService: InteractiveBrokersOrderHandlerService) : super(clientId, ibkrGateway) {
        m_OrderHandlerService = orderHandlerService
    }
}