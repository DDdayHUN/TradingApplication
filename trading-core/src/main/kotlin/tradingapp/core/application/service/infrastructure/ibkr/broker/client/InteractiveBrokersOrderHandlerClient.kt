package tradingapp.core.application.service.infrastructure.ibkr.broker.client

import com.ib.client.Contract
import com.ib.client.Decimal
import com.ib.client.Order
import com.ib.client.protobuf.ContractProto
import com.ib.client.protobuf.ExecutionDetailsProto
import com.ib.client.protobuf.MarketDataTypeProto
import com.ib.client.protobuf.MarketDataTypeRequestProto
import com.ib.client.protobuf.NextValidIdProto
import com.ib.client.protobuf.OrderProto
import com.ib.client.protobuf.OrderStatusProto
import com.ib.client.protobuf.PlaceOrderRequestProto
import com.ib.client.protobuf.TickPriceProto
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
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

    suspend fun placeOrder(ibkrOrder: InteractiveBrokersOrder) {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        val contract = createStockContract(ibkrOrder.tradingOrder.securityIdentifier)
        val order = createMarketOrder(ibkrOrder)

        m_Client.placeOrderProtoBuf(
            PlaceOrderRequestProto.PlaceOrderRequest.newBuilder()
                .setOrderId(ibkrOrder.brokerOrderId)
                .setContract(contract)
                .setOrder(order)
                .build()
        )

        m_Logger.info(
            "IBKR order sent to IBKR Gateway for user with: OrderId:{{}}, Symbol:{{}}, Action:{{}}, Quantity:{{}}",
            ibkrOrder.brokerOrderId,
            contract.symbol,
            order.action,
            order.totalQuantity
        )
    }

    //===========================================================//

    suspend fun getQuote(securityIdentifier: SecurityIdentifier): Quote {
        val requestId = m_MarketDataRequestId.getAndIncrement()
        val result = CompletableDeferred<Quote>()
        val pending = requestId to result

        val contract = Contract().apply {
          symbol(securityIdentifier.tickerSymbol)
          secType("MKT")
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
            if (m_PendingQuote.compareAndSet(pending, null)) {
                m_Client.cancelMktData(requestId)
            }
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
    // Ibkr Method(s)

    override fun nextValidIdProtoBuf(message: NextValidIdProto.NextValidId?) {
        if(message == null) {
            m_Logger.debug("Received invalid IBKR nextValidIdProtoBuf message. Message: {}", message)
            return
        }

        m_NextOrderId.updateAndGet { current ->
            maxOf(current, message.orderId)
        }

        m_AwaitInitOrderId.complete(Unit)
    }

    //===========================================================//

    override fun orderStatusProtoBuf(message: OrderStatusProto.OrderStatus?) {
        if (message == null                     ||
            message.status != "Inactive"        ||
            message.status != "PendingSubmit"   ||
            message.status != "PreSubmitted"    ||
            message.status != "Submitted"       ||
            message.status != "Filled"          ||
            message.status != "PendingCancel"   ||
            message.status != "PreCancelled"    ||
            message.status != "Cancelled"
        ) {
            m_Logger.debug("Received invalid IBKR orderStatusProtobuf message. Message: {}", message)
            return
        }

        when(message.status) {
            "Inactive" -> {
                m_OrderHandlerService.handle(InteractiveBrokersOrderHandlerService.OrderEvent.Inactive(message.orderId))
            }
            "PendingSubmit" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingSubmit(message.orderId)
                )
            }
            "PreSubmitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreSubmitted(message.orderId)
                )
            }
            "Submitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Submitted(message.orderId)
                )
            }
            "Filled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Filled(message.orderId, message.filled, averageFillPrice = message.avgFillPrice)
                )
            }
            "PendingCancel" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingCancel(message.orderId)
                )
            }
            "PreCancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreCancelled(message.orderId)
                )
            }
            "Cancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Cancelled(message.orderId)
                )
            }
        }
    }

    //===========================================================//

    override fun tickPriceProtoBuf(message: TickPriceProto.TickPrice?) {
        if (message == null || !message.price.isFinite() || message.price <= 0) return

        val (requestId, result) = m_PendingQuote.get() ?: return
        if (requestId != message.reqId) return

        when (message.tickType) {
            4, 68, 9, 75 -> result.complete(Quote(currentPrice = message.price))
        }
    }

    //===========================================================//

    override fun execDetailsProtoBuf(message: ExecutionDetailsProto.ExecutionDetails?) {
        if(message == null || !message.hasExecution() || message.execution.clientId != m_ClientId) {
            m_Logger.debug("Received invalid IBKR execution details message. Message: {}", message)
            return
        }

        val execution = message.execution

        val quantity = execution.shares.toBigDecimal()

        if( execution.execId.isBlank() ||
            quantity.signum() <= 0 ||
            !execution.price.isFinite() ||
            execution.price <= 0)
        {
            m_Logger.debug("Received invalid IBKR execution details message: {}", message)
            return
        }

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
            // Start base
            super.start()

            // Fetch order id
            try {
                m_AwaitInitOrderId = CompletableDeferred()
                withTimeout(1_000.milliseconds) {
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

    private fun createMarketOrder(order: InteractiveBrokersOrder): OrderProto.Order {
        val tradingOrderSignal = order.tradingOrder.signal
        val action = if(tradingOrderSignal is TradingOrder.Signal.Buy) "BUY" else "SELL"
        val quantity = when (tradingOrderSignal) {
            is TradingOrder.Signal.Buy -> tradingOrderSignal.amount.toDouble()
            is TradingOrder.Signal.Sell -> tradingOrderSignal.sellHoldings.sumOf { (_, amount) -> amount }.toDouble()
        }
        return OrderProto.Order.newBuilder()
            //.setAccount() TODO [v1.0] add account to domain order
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