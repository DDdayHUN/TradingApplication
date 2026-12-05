package tradingapp.core.application.service.infrastructure.broker.ibkr.client

import com.ib.client.*
import com.ib.client.protobuf.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.IbkrHistoricalBar
import tradingapp.core.application.service.infrastructure.broker.ibkr.IbkrHistoricalDataRequest
import tradingapp.core.application.service.infrastructure.broker.ibkr.IbkrPortfolioAccountSummary
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.properties.Delegates
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

//===========================================================//
//===========================================================//

@OptIn(ExperimentalAtomicApi::class)
class InteractiveBrokersClientSession : InteractiveBrokersClientInterfaceWrapper {
    //===========================================================//
    //===========================================================//
    // Public Field(s)

    val userId: UUID
    val clientId: Int

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Host: String
    private val m_Port: Int
    private val m_OrderHandlerService: InteractiveBrokersOrderHandlerService

    private val m_Logger = logger<InteractiveBrokersClientSession>()

    //===========================================================//

    private lateinit var m_AccountId: String
    private var m_State = AtomicReference<SessionState>(SessionState.INACTIVE)
    private val m_ObjectMutex = Mutex()

    private val m_MaxRetryAttempts: Int = 3
    private var m_AwaitInitOrderId = CompletableDeferred<Unit>()
    private var m_AwaitInitAccountSummary = CompletableDeferred<Unit>()
    private var m_AwaitInitPnL = CompletableDeferred<Unit>()

    private lateinit var m_Signal: EJavaSignal
    private lateinit var m_Client: EClientSocket

    private var m_Reader: EReader? = null
    private var m_ReaderThread: Thread? = null

    //===========================================================//

    private val m_NextOrderId = AtomicInteger(-1)

    private var m_LatestAvailableFunds by Delegates.notNull<Double>()
    private var m_LatestNetLiquidation by Delegates.notNull<Double>()
    private var m_LatestDailyPnl by Delegates.notNull<Double>()
    private var m_LatestRealizedPnL by Delegates.notNull<Double>()
    private var m_LatestUnrealizedPnL by Delegates.notNull<Double>()

    private val m_MarketDataRequestId = AtomicInteger(0)
    private val m_PendingPrices = ConcurrentHashMap<Int, CompletableDeferred<Double>>()

    private val m_HistoricalDataRequestId = AtomicInteger(3_000)
    private val m_PendingHistoricalData = ConcurrentHashMap<Int, IbkrHistoricalDataRequest>()

    private val m_HistoricalEndDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)!!

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    // NOTE : Damn... Mother of all functions.
    fun start() = runBlocking {
        m_ObjectMutex.withLock {
            if(m_State.load() == SessionState.ACTIVE) return@runBlocking

            repeat(m_MaxRetryAttempts) {
                val attempt = it + 1

                m_Logger.debug(
                    "Trying to establish session to IBKR gateway for user with ID:{{}}, ClientId:{{}}, Attempt:{{}/{}}, Host:{{}}, Port:{{}}",
                    userId, clientId, attempt, m_MaxRetryAttempts, m_Host, m_Port
                )

                try {
                    // Connect to gateway
                    run {
                        m_Signal = EJavaSignal()
                        m_Client = EClientSocket(this@InteractiveBrokersClientSession, m_Signal)

                        m_Client.eConnect(m_Host, m_Port, clientId)
                        if(!m_Client.isConnected) throw IllegalStateException("Could not connect to IBKR Gateway.")

                        startEReaderAndReaderThread()
                    }

                    // Fetch order id
                    try {
                        m_AwaitInitOrderId = CompletableDeferred()
                        withTimeout(1_000.milliseconds) {
                            m_AwaitInitOrderId.await()
                            if(m_NextOrderId.get() == -1) throw IllegalStateException("IBKR has no nextOrderId.")
                        }
                    }
                    catch (_: TimeoutCancellationException) {
                        throw TimeoutException("IBKR Next Order ID timed out.")
                    }

                    // Subscribe to accountSummary
                    try {
                        m_AwaitInitAccountSummary = CompletableDeferred()
                        withTimeout(1_000.milliseconds) {
                            m_Client.reqAccountSummary(
                                clientId,
                                "All",
                                "AvailableFunds,NetLiquidation"
                            )

                            m_AwaitInitAccountSummary.await()
                        }
                    }
                    catch (_: TimeoutCancellationException) {
                        throw TimeoutException("IBKR Account Summary timed out.")
                    }

                    // Subscribe to account Pnl
                    try {
                        m_AwaitInitPnL = CompletableDeferred()
                        withTimeout(1_000.milliseconds) {
                            m_Client.reqPnL(
                                clientId,
                                m_AccountId,
                                ""
                            )

                            m_AwaitInitPnL.await()
                        }
                    }
                    catch (_: TimeoutCancellationException) {
                        throw TimeoutException("IBKR PnL timed out.")
                    }

                    m_State.store(SessionState.ACTIVE)
                    m_Logger.info("Successfully established session with IBKR Gateway for user with ID:{$userId}")
                    return@runBlocking
                }
                catch(e: Exception) {
                    if(m_AwaitInitPnL.isCompleted) m_Client.cancelPnL(clientId)
                    if(m_AwaitInitAccountSummary.isCompleted) m_Client.cancelAccountSummary(clientId)
                    if(m_AwaitInitOrderId.isCompleted) m_NextOrderId.set(-1)
                    if(m_Client.isConnected) m_Client.eDisconnect()

                    stopEReaderAndReaderThread()

                    if(attempt >= m_MaxRetryAttempts) {
                        m_Logger.warn("Unable to establish session with IBKR Gateway for user with ID:{$userId}. Reason: ${e.message}", e)
                    }
                    else {
                        m_Logger.debug(
                            "Failed attempt to establish session with IBKR Gateway for user with ID:{{}}. Reason: {}",
                            userId, e.message
                        )
                    }

                    delay(3_000.milliseconds)
                }
            }
        }
    }

    //===========================================================//

    fun isActive(): Boolean {
        return !m_ObjectMutex.isLocked && m_State.load() == SessionState.ACTIVE
    }

    //===========================================================//

    fun stop() = runBlocking {
        m_ObjectMutex.withLock {
            if(m_State.load() == SessionState.INACTIVE) return@runBlocking

            m_Client.cancelAccountSummary(clientId)
            m_Client.cancelPnL(clientId)
            m_Client.cancelHistoricalData(clientId)
            m_Client.eDisconnect()
            stopEReaderAndReaderThread()

            m_NextOrderId.set(-1)
            m_PendingPrices.values.forEach { pending -> pending.cancel() }
            m_PendingPrices.clear()
            m_PendingHistoricalData.values.forEach { pending -> pending.result.cancel()}
            m_PendingHistoricalData.clear()

            m_State.store(SessionState.INACTIVE)
            m_Logger.info("Successfully closed session with IBKR Gateway for user with ID:{${userId}}")
        }
    }

    //===========================================================//

    fun placeOrder(orderId: Int, contract: Contract, order: Order) {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }
        check(m_NextOrderId.get() >= 0) { "IBKR has not provided a valid order id for user with ID:{${userId}}" }

        m_Client.placeOrder(
            orderId,
            contract,
            order
        )

        m_Logger.info(
            "IBKR order submitted to IBKR Gateway for user with ID:{{}}, OrderId:{{}}, Symbol:{{}}, Action:{{}}, Quantity:{{}}",
            userId,
            orderId,
            contract.symbol(),
            order.action(),
            order.totalQuantity()
        )
    }

    //===========================================================//

    fun getAccountSummary(): IbkrPortfolioAccountSummary {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }

        return IbkrPortfolioAccountSummary(
            availableCapital = m_LatestAvailableFunds,
            netLiquidation = m_LatestNetLiquidation,
            dailyPnL = m_LatestDailyPnl,
            realizedPnL = m_LatestRealizedPnL,
            unrealizedPnL = m_LatestUnrealizedPnL
        )
    }

    //===========================================================//

    fun getCurrentPrice(ticker: String, currency: String): Double = runBlocking {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }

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

        return@runBlocking try {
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

    fun getHistoricalData(identifier: SecurityIdentifier, from: Instant, to: Instant): List<IbkrHistoricalBar> = runBlocking {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }

        val requestId = m_HistoricalDataRequestId.getAndIncrement()
        val result = CompletableDeferred<List<IbkrHistoricalBar>>()

        m_PendingHistoricalData[requestId] =
            IbkrHistoricalDataRequest(
                result = result
            )

        val contract = Contract().apply {
            symbol(identifier.tickerSymbol)
            secType("STK")
            exchange("SMART")
            currency(identifier.currency)
        }

        val endDateTime = formatHistoricalEndDate(to)

        m_Client.reqHistoricalData(
            requestId,
            contract,
            endDateTime,
            "1 W",
            "1 Day",
            "TRADES",
            1,
            1,
            false,
            null
        )

        try {
            withTimeout(30_000.milliseconds) {
                result.await()
            }
        }
        finally {
            m_PendingHistoricalData.remove(requestId)
        }
    }

    //===========================================================//

    fun reserveOrderId(): Int {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }

        val orderId = m_NextOrderId.getAndIncrement()
        check(orderId >= 0) { "IBKR has not provided a valid order id for user with ID:{${userId}}" }

        return orderId
    }

    //===========================================================//
    //===========================================================//
    // Ibkr Method(s)

    override fun execDetailsProtoBuf(message: ExecutionDetailsProto.ExecutionDetails?) {
        if(message == null || !message.hasExecution() || message.execution.clientId != clientId) {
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

    override fun accountSummaryProtoBuf(message: AccountSummaryProto.AccountSummary?) {
        if (message == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryProtoBuf message. Message: {}", message)
            return
        }

        val value = message.value.toDoubleOrNull()
            ?: return

        m_AccountId = message.account

        when (message.tag) {

            "AvailableFunds" -> {
                m_LatestAvailableFunds = value
            }

            "NetLiquidation" -> {
                m_LatestNetLiquidation = value
            }
        }
    }

    //===========================================================//

    override fun accountSummaryEndProtoBuf(message: AccountSummaryEndProto.AccountSummaryEnd?) {
        if (message == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryEndProtoBuf message. Message: {}", message)
            return
        }

        m_AwaitInitAccountSummary.complete(Unit)
    }

    //===========================================================//

    override fun historicalDataProtoBuf(message: HistoricalDataProto.HistoricalData?) {
        if(message == null) {
            m_Logger.debug("Received invalid IBKR historicalDataProtoBuf message. Message: {}", message)
            return
        }

        val request = m_PendingHistoricalData[message.reqId]?:return

        message.historicalDataBarsList.forEach { bar ->
            request.bars.add(
                IbkrHistoricalBar(
                    timestamp = bar.date,
                    price = bar.close
                )
            )
        }
    }

    //===========================================================//

    override fun historicalDataEndProtoBuf(message: HistoricalDataEndProto.HistoricalDataEnd?) {
        if(message == null) {
            m_Logger.debug("Received invalid IBKR historicalDataEndProtoBuf message. Message: {}", message)
            return
        }

        val request = m_PendingHistoricalData[message.reqId] ?: return

        if(!request.result.isCompleted) {
            request.result.complete(
                request.bars.toList()
            )
        }
    }

    //===========================================================//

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

    override fun pnlProtoBuf(message: PnLProto.PnL?){
        if(message == null){
            m_Logger.debug("Received invalid IBKR pnlProtoBuf message. Message: {}", message)
            return
        }

        m_LatestDailyPnl = message.dailyPnL
        m_LatestRealizedPnL = message.realizedPnL
        m_LatestUnrealizedPnL = message.unrealizedPnL

        m_AwaitInitPnL.complete(Unit)
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun startEReaderAndReaderThread() {
        val signal = m_Signal
        val reader = EReader(m_Client, signal)
        m_Reader = reader
        reader.start()
        m_ReaderThread = Thread.ofVirtual()
            .name("ibkr-client-session-reader-thread-{$clientId}")
            .start {
                while(true) {
                    try {
                        signal.waitForSignal()
                        reader.processMsgs()
                    }
                    catch(_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        break
                    }
                    catch(e: Exception) {
                        m_Logger.warn("Unexpected error in IBKR reader thread for user with ID:{$userId}.", e)
                        m_State.store(SessionState.ERROR)
                        Thread.ofVirtual()
                            .name("ibkr-client-session-reader-thread-error-handler-{$clientId}")
                            .start {
                                this.stop()
                            }
                        break
                    }
                }
            }
    }

    //===========================================================//

    private fun stopEReaderAndReaderThread() {
        m_ReaderThread?.interrupt()
        m_ReaderThread = null
        m_Reader?.interrupt()
        m_Reader = null
    }

    //===========================================================//

    private fun formatHistoricalEndDate(to: Instant): String {
        val javaInstant = java.time.Instant.ofEpochMilli(
            to.toEpochMilliseconds()
        )

        return m_HistoricalEndDateFormatter.format(javaInstant)
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(userId: UUID, clientId: Int, host: String, port: Int, orderHandlerService: InteractiveBrokersOrderHandlerService) {
        this.userId = userId
        this.clientId = clientId

        m_Host = host
        m_Port = port
        m_OrderHandlerService = orderHandlerService
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    private enum class SessionState {
        INACTIVE,
        ACTIVE,
        ERROR
    }
}