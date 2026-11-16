package data.infrastructure.broker.ibkr

import application.logging.logger
import com.ib.client.*
import com.ib.client.protobuf.*
import domain.market.security.SecurityIdentifier
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID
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
class IbkrClientSession : IbkrClientInterfaceWrapper {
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
    private val m_OrderHandlerService: IbkrOrderHandlerService

    private val m_Logger = logger<IbkrClientSession>()

    //===========================================================//

    private var m_State = AtomicReference<SessionState>(SessionState.INACTIVE)
    private val m_ObjectMutex = Mutex()

    private val m_MaxRetryAttempts: Int = 3
    private var m_AwaitInitOrderId = CompletableDeferred<Unit>()
    private var m_AwaitInitAccountSummary = CompletableDeferred<Unit>()

    private val m_Signal = EJavaSignal()
    private val m_Client = EClientSocket(this, m_Signal)

    private var m_Reader: EReader? = null
    private var m_ReaderThread: Thread? = null

    //===========================================================//

    private val m_NextOrderId = AtomicInteger(-1)

    private var m_LatestAvailableFunds by Delegates.notNull<Double>()
    private var m_LatestNetLiquidation by Delegates.notNull<Double>()

    private val m_MarketDataRequestId = AtomicInteger(0)
    private val m_PendingPrices = ConcurrentHashMap<Int, CompletableDeferred<Double>>()

    private val m_HistoricalDataRequestId = AtomicInteger(3_000)
    private val m_PendingHistoricalData = ConcurrentHashMap<Int, HistoricalDataRequest>()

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

                m_Logger.info(
                    "Trying to establish session to IBKR gateway for user with ID:{{}}, ClientId:{{}}, Attempt:{{}/{}}, Host:{{}}, Port:{{}}",
                    userId,clientId, attempt, m_MaxRetryAttempts, m_Host, m_Port
                )

                try {
                    // Connect to gateway
                    try {
                        m_AwaitInitOrderId = CompletableDeferred()
                        withTimeout(1_000.milliseconds) {

                            m_Client.eConnect(m_Host, m_Port, clientId)
                            if(!m_Client.isConnected) throw IllegalStateException("Could not connect to IBKR Gateway.")

                            startEReaderAndReaderThread()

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

                    m_State.store(SessionState.ACTIVE)
                    m_Logger.info("Successfully established session with IBKR Gateway for user with ID:{$userId}")
                    return@runBlocking
                }
                catch(e: Exception) {
                    if(m_AwaitInitAccountSummary.isCompleted) m_Client.cancelAccountSummary(clientId)
                    if(m_AwaitInitOrderId.isCompleted) m_NextOrderId.set(-1)
                    if(m_Client.isConnected) m_Client.eDisconnect()

                    stopEReaderAndReaderThread()

                    if(attempt >= m_MaxRetryAttempts) {
                        m_Logger.warn("Unable to establish session with IBKR Gateway for user with ID:{$userId}. Reason: ${e.message}", e)
                    }
                    else {
                        m_Logger.info("Failed attempt to establish session with IBKR Gateway for user with ID:{$userId}. Reason: ${e.message}")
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
            "IBKR order submitted for user with ID:{{}}, OrderId:{{}}, Symbol:{{}}, Action:{{}}, Quantity:{{}}",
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
            netLiquidation = m_LatestNetLiquidation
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
        } finally {
            m_PendingPrices.remove(requestId)
            m_Client.cancelMktData(requestId)
            delay(1_000.milliseconds)
        }
    }

    //===========================================================//

    fun getHistoricalData(identifier: SecurityIdentifier, from: Instant, to: Instant): List<IbkrHistoricalBar> = runBlocking {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }

        val requestId =
            m_HistoricalDataRequestId.getAndIncrement()

        val result = CompletableDeferred<List<IbkrHistoricalBar>>()

        m_PendingHistoricalData[requestId] =
            HistoricalDataRequest(
                result = result
            )

        val contract = Contract().apply {
            symbol(identifier.tickerSymbol)
            secType("STK")
            exchange("SMART")
            currency(identifier.currency)
        }

        val endDateTime =
            formatHistoricalEndDate(to)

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
        } finally {
            m_PendingHistoricalData.remove(requestId)
        }
    }

    //===========================================================//

    fun requestOpenOrders() {
        check(isActive()) { "IBKR session is not active for user with ID:{${userId}}" }
        m_Logger.debug("Requesting current IBKR open orders")
        m_Client.reqOpenOrders()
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

    override fun orderStatusProtoBuf(message: OrderStatusProto.OrderStatus?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR orderStatus protobuf message")
            return
        }

        try {
            when(message.status) {
                "Inactive" -> {
                    m_OrderHandlerService.handle(IbkrOrderHandlerService.OrderEvent.Inactive(userId, message.orderId))
                }
                "PendingSubmit" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.PendingSubmit(userId, message.orderId)
                    )
                }
                "PreSubmitted" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.PreSubmitted(userId, message.orderId)
                    )
                }
                "Submitted" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.Submitted(userId, message.orderId)
                    )
                }
                "Filled" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.Filled(userId, message.orderId, message.filled, averageFillPrice = message.avgFillPrice)
                    )
                }
                "PendingCancel" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.PendingCancel(userId, message.orderId)
                    )
                }
                "PreCancelled" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.PreCancelled(userId, message.orderId)
                    )
                }
                "Cancelled" -> {
                    m_OrderHandlerService.handle(
                        orderEvent = IbkrOrderHandlerService.OrderEvent.Cancelled(userId, message.orderId)
                    )
                }

            }
        }
        catch(e: Exception) {
            m_Logger.error("Failed to process IBKR order event for user with ID:{{}}, OrderId:{{}}", userId, message.orderId, e)
        }
    }

    //===========================================================//

    override fun openOrderProtoBuf(message: OpenOrderProto.OpenOrder?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR openOrder protobuf message")
            return
        }

        m_Logger.debug(
            "IBKR open order orderId={} symbol={} action={} status={}",
            message.orderId,
            message.contract.symbol,
            message.order.action,
            message.orderState.status
        )
    }

    //===========================================================//

    override fun openOrdersEndProtoBuf(message: OpenOrdersEndProto.OpenOrdersEnd?) {
        m_Logger.debug("IBKR open-order snapshot completed")
    }

    //===========================================================//

    override fun errorProtoBuf(message: ErrorMessageProto.ErrorMessage?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR protobuf error message")
            return
        }

        when(message.errorCode) {
            2104, 2106, 2158 -> m_Logger.info(
                "IBKR status requestId={} code={} message={}",
                message.id,
                message.errorCode,
                message.errorMsg
            )

            2107, 2108 -> m_Logger.debug(
                "IBKR status requestId={} code={} message={}",
                message.id,
                message.errorCode,
                message.errorMsg
            )

            399 -> m_Logger.warn(
                "IBKR order warning requestId={} code={} message={}",
                message.id,
                message.errorCode,
                message.errorMsg
            )

            else -> m_Logger.error(
                "IBKR error requestId={} code={} message={}",
                message.id,
                message.errorCode,
                message.errorMsg
            )
        }
    }

    //===========================================================//

    override fun execDetailsProtoBuf(message: ExecutionDetailsProto.ExecutionDetails?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR executionDetails protobuf message")
            return
        }

        m_Logger.info(
            "IBKR execution reqId={} symbol={} shares={} price={}",
            message.reqId,
            message.contract.symbol,
            message.execution.shares,
            message.execution.price
        )
    }

    //===========================================================//

    override fun execDetailsEndProtoBuf(message: ExecutionDetailsEndProto.ExecutionDetailsEnd?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR executionDetailsEnd protobuf message")
            return
        }

        m_Logger.debug(
            "IBKR execution details completed reqId={}",
            message.reqId
        )
    }

    //===========================================================//

    override fun tickPriceProtoBuf(message: TickPriceProto.TickPrice?) {
        if (message == null || message.price <= 0) return

        m_Logger.info(
            "IBKR PRICE TICK reqId={} tickType={} price={}",
            message.reqId,
            message.tickType,
            message.price
        )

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

    override fun managedAccountsProtoBuf(message: ManagedAccountsProto.ManagedAccounts?) {
        if(message == null) {
            m_Logger.warn("Received null IBKR managedAccounts protobuf message")
            return
        }

        m_Logger.info(
            "IBKR managed accounts account={}",
            message.accountsList
        )
    }

    //===========================================================//

    override fun accountSummaryProtoBuf(message: AccountSummaryProto.AccountSummary?) {
        if (message == null) return

        val value = message.value.toDoubleOrNull()
            ?: return

        when (message.tag) {

            "AvailableFunds" -> {
                m_LatestAvailableFunds = value

                m_Logger.debug(
                    "IBKR AvailableFunds updated: {}",
                    value
                )
            }

            "NetLiquidation" -> {
                m_LatestNetLiquidation = value

                m_Logger.debug(
                    "IBKR NetLiquidation updated: {}",
                    value
                )
            }
        }

        m_AwaitInitAccountSummary.complete(Unit)
    }

    //===========================================================//

    override fun accountSummaryEndProtoBuf(p0: AccountSummaryEndProto.AccountSummaryEnd?) {
        m_Logger.debug("IBKR account summary snapshot completed")
    }

    //===========================================================//

    override fun historicalDataProtoBuf(message: HistoricalDataProto.HistoricalData?) {
        if(message == null) return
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
            return
        }

        val request = m_PendingHistoricalData[message.reqId]
            ?: return

        if(!request.result.isCompleted) {
            request.result.complete(
                request.bars.toList()
            )
        }
    }

    //===========================================================//

    override fun nextValidIdProtoBuf(message: NextValidIdProto.NextValidId?) {
        if(message == null) {
            m_Logger.warn("IBKR nextValidIdProtobuf message was null")
            return
        }

        m_NextOrderId.updateAndGet { current ->
            maxOf(current, message.orderId)
        }
        m_AwaitInitOrderId.complete(Unit)
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun startEReaderAndReaderThread() {
        val reader = EReader(m_Client, m_Signal)
        m_Reader = reader
        reader.start()
        m_ReaderThread = Thread.ofVirtual()
            .name("ibkr-reader-thread-{$clientId}")
            .start {
                while(true) {
                    try {
                        m_Signal.waitForSignal()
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
                            .name("ibkr-reader-thread-error-handler-{$clientId}")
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

    constructor(userId: UUID, clientId: Int, host: String, port: Int, orderHandlerService: IbkrOrderHandlerService) {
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