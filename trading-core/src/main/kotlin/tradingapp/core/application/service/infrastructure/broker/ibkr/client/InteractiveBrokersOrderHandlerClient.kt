package tradingapp.core.application.service.infrastructure.broker.ibkr.client

import com.ib.client.Contract
import com.ib.client.Decimal
import com.ib.client.Order
import com.ib.client.protobuf.ExecutionDetailsProto
import com.ib.client.protobuf.NextValidIdProto
import com.ib.client.protobuf.OrderStatusProto
import com.ib.client.protobuf.TickPriceProto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.domain.trader.TradingOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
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
    private val m_PendingPrices = ConcurrentHashMap<Int, CompletableDeferred<Double>>()

    //===========================================================//

    private var m_State = SessionState.INACTIVE
    private val m_ObjectMutex = Mutex()

    private val m_Logger = logger<InteractiveBrokersClient>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override suspend fun start() {
        m_ObjectMutex.withLock {
            if(m_State == SessionState.ACTIVE && super.isActive()) return

            try {
                // Start base
                super.start()

                // Fetch order id
                try {
                    m_AwaitInitOrderId = CompletableDeferred()
                    withTimeout(1_000.milliseconds) {
                        m_AwaitInitOrderId.await()
                        if(m_NextOrderId.get() == -1) throw IllegalStateException("IBKR has no next order id.")
                    }
                }
                catch (_: TimeoutCancellationException) {
                    throw TimeoutException("IBKR next order id timed out.")
                }

                m_Logger.info("Successfully established connection with IBKR Gateway for order handler client with ID:{$m_ClientId}")
            }
            catch(e: Exception) {
                if(m_AwaitInitOrderId.isCompleted) m_NextOrderId.set(-1)
                if(super.isActive()) super.stop()

                m_Logger.warn("Unable to get next order id from IBKR Gateway for client with ID:{$m_ClientId}", e)
            }
        }
    }

    //===========================================================//

    override suspend fun isActive(): Boolean {
        m_ObjectMutex.withLock {
            return m_State == SessionState.ACTIVE && super.isActive()
        }
    }

    //===========================================================//

    override suspend fun stop() {
        m_ObjectMutex.withLock {
            if(m_State == SessionState.INACTIVE && super.isActive()) return

            m_NextOrderId.set(-1)
            m_PendingPrices.values.forEach { pending -> pending.cancel() }
            m_PendingPrices.clear()

            super.stop()

            m_State = SessionState.INACTIVE
            m_Logger.info("Successfully closed IBKR order handler client with ID:{${m_ClientId}}")
        }
    }

    //===========================================================//

    suspend fun placeOrder(ibkrOrder: InteractiveBrokersOrder) {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        val contract = createStockContract(ibkrOrder)
        val order = createMarketOrder(ibkrOrder)

        m_Client.placeOrder(
            ibkrOrder.brokerOrderId,
            contract,
            order
        )

        m_Logger.info(
            "IBKR order submitted to IBKR Gateway for user with: OrderId:{{}}, Symbol:{{}}, Action:{{}}, Quantity:{{}}",
            orderId,
            contract.symbol(),
            order.action(),
            order.totalQuantity()
        )
    }

    //===========================================================//

    // TODO [v1.0]: Fix this function
    suspend fun getCurrentPrice(ticker: String, currency: String): Double {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        val requestId = m_MarketDataRequestId.getAndIncrement()
        val result = CompletableDeferred<Double>()

        m_PendingPrices[requestId] = result
        val contract = Contract().apply{
            symbol(ticker)
            secType("STK")
            exchange("SMART")
            currency(currency)
        }

        m_Client.reqMarketDataType(3)

        m_Client.reqMktData(
            requestId,
            contract,
            "",
            false,
            false,
            null
        )

        return try {
            withTimeout(10_000.milliseconds){
                result.await()
            }
        }
        finally {
            m_PendingPrices.remove(requestId)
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
                m_OrderHandlerService.handle(InteractiveBrokersOrderHandlerService.OrderEvent.Inactive(userId, message.orderId))
            }
            "PendingSubmit" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingSubmit(userId, message.orderId)
                )
            }
            "PreSubmitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreSubmitted(userId, message.orderId)
                )
            }
            "Submitted" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Submitted(userId, message.orderId)
                )
            }
            "Filled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Filled(userId, message.orderId, message.filled, averageFillPrice = message.avgFillPrice)
                )
            }
            "PendingCancel" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PendingCancel(userId, message.orderId)
                )
            }
            "PreCancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.PreCancelled(userId, message.orderId)
                )
            }
            "Cancelled" -> {
                m_OrderHandlerService.handle(
                    orderEvent = InteractiveBrokersOrderHandlerService.OrderEvent.Cancelled(userId, message.orderId)
                )
            }
        }
    }

    //===========================================================//

    override fun tickPriceProtoBuf(message: TickPriceProto.TickPrice?) {
        if (message == null || message.price <= 0) {
            m_Logger.debug("Received invalid IBKR tickPriceProtoBuf message. Message: {}", message)
            return
        }

        when (message.tickType) {
            4,   // LAST
            68,  // DELAYED_LAST
            9,   // CLOSE
            75   // DELAYED_CLOSE
                -> {
                m_PendingPrices[message.reqId]
                    ?.takeIf { !it.isCompleted }
                    ?.complete(message.price)
            }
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
                userId = userId,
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
    // Private Method(s)

    private fun createStockContract(order: InteractiveBrokersOrder): Contract {
        val securityIdentifier = order.tradingOrder.securityIdentifier
        return Contract().apply {
            symbol(securityIdentifier.tickerSymbol)
            secType("STK")
            exchange("SMART")
            currency(securityIdentifier.currency)
        }
    }

    //===========================================================//

    private fun createMarketOrder(order: InteractiveBrokersOrder): Order {
        val tradingOrderSignal = order.tradingOrder.signal
        val action = if(tradingOrderSignal is TradingOrder.Signal.Buy) "BUY" else "SELL"
        val quantity = when (tradingOrderSignal) {
            is TradingOrder.Signal.Buy -> tradingOrderSignal.amount.toDouble()
            is TradingOrder.Signal.Sell -> tradingOrderSignal.sellHoldings.sumOf { (_, amount) -> amount }.toDouble()
        }

        return Order().apply {
            action(action)
            orderType("MKT")
            totalQuantity(Decimal.get(quantity))
            tif("DAY")
        }
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(clientId: Int, ibkrGateway: InteractiveBrokersGateway, orderHandlerService: InteractiveBrokersOrderHandlerService) : super(clientId, ibkrGateway) {
        m_OrderHandlerService = orderHandlerService
    }
}