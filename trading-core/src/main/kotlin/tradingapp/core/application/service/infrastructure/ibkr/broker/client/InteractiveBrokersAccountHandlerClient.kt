package tradingapp.core.application.service.infrastructure.ibkr.broker.client

import com.ib.client.protobuf.AccountSummaryEndProto
import com.ib.client.protobuf.AccountSummaryProto
import com.ib.client.protobuf.ManagedAccountsProto
import com.ib.client.protobuf.PnLProto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.ibkr.broker.IbkrPortfolioAccountSummary
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersUser
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalAtomicApi::class)
class InteractiveBrokersAccountHandlerClient : InteractiveBrokersClient {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private var m_AwaitInitAccounts = CompletableDeferred<Unit>()
    private val m_Accounts = ConcurrentHashMap<String, Summary>()
    private val m_Counter = AtomicInteger(0)

    private var m_AwaitInitAccountSummary = CompletableDeferred<Unit>()
    private var m_AwaitInitPnL = CompletableDeferred<Unit>()

    //===========================================================//

    private var m_State = State.INACTIVE
    private val m_ObjectMutex = Mutex()

    private val m_Logger = logger<InteractiveBrokersClient>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    suspend fun getAccountSummary(ibkrUser: InteractiveBrokersUser): IbkrPortfolioAccountSummary {
        check(isActive()) { "IBKR account handler client is not active with ID:{${m_ClientId}}" }

        m_Logger.debug("getAccountSummary was called for user with ID:{{}}", ibkrUser.userId)

        return m_Accounts[ibkrUser.accountId]!!.summary
    }

    //===========================================================//
    //===========================================================//
    // Ibkr Method(s)

    override fun accountSummaryProtoBuf(message: AccountSummaryProto.AccountSummary?) {
        if (message == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryProtoBuf message. Message: {}", message)
            return
        }

        val value = message.value.toDoubleOrNull()
            ?: return

        val entry = m_Accounts.entries
            .first { it.key == message.account }

        when (message.tag) {

            "AvailableFunds" -> {
                m_Accounts[entry.key] = entry.value.copy(
                    summary = entry.value.summary.copy(
                        availableCapital = value
                    )
                )
            }

            "NetLiquidation" -> {
                m_Accounts[entry.key] = entry.value.copy(
                    summary = entry.value.summary.copy(
                        netLiquidation = value
                    )
                )
            }
        }

        m_Logger.debug("Received IBKR accountSummaryProtoBuf message: {}", message)
    }

    //===========================================================//

    override fun accountSummaryEndProtoBuf(message: AccountSummaryEndProto.AccountSummaryEnd?) {
        if (message == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryEndProtoBuf message. Message: {}", message)
            return
        }

        m_AwaitInitAccountSummary.complete(Unit)
        m_Logger.debug("Received IBKR accountSummaryEndProtoBuf message: {}", message)
    }

    //===========================================================//

    override fun pnlProtoBuf(message: PnLProto.PnL?){
        if(message == null){
            m_Logger.debug("Received invalid IBKR pnlProtoBuf message. Message: {}", message)
            return
        }

        val entry = m_Accounts.entries
            .first { it.value.requestId == message.reqId }

        m_Accounts[entry.key] = entry.value.copy(
            summary = entry.value.summary.copy(
                dailyPnL = message.dailyPnL,
                realizedPnL = message.realizedPnL,
                unrealizedPnL = message.unrealizedPnL
            )
        )

        m_AwaitInitPnL.complete(Unit)
        m_Logger.debug("Received IBKR pnlProtoBuf message: {}", message)
    }

    //===========================================================//

    override fun managedAccountsProtoBuf(message: ManagedAccountsProto.ManagedAccounts?) {
        if(message == null){
            m_Logger.debug("Received invalid IBKR managedAccountsProtoBuf message. Message: {}", message)
            return
        }

        message.accountsList
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach {
                m_Accounts[it] = Summary(
                    requestId = m_Counter.getAndIncrement(),
                    summary = IbkrPortfolioAccountSummary()
                )
            }

        m_AwaitInitAccounts.complete(Unit)
        m_Logger.debug("Received IBKR accountsProtoBuf message: {}", message)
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
            super.start()

            // Get Accounts
            try {
                m_AwaitInitAccounts = CompletableDeferred()
                withTimeout(1_000.milliseconds) {
                    m_Client.reqManagedAccts()
                    m_AwaitInitAccounts.await()
                }
            }
            catch (_: TimeoutCancellationException) {
                throw TimeoutException("IBKR Get Accounts timed out.")
            }

            // Subscribe to accountSummary
            try {
                m_AwaitInitAccountSummary = CompletableDeferred()
                withTimeout(1_000.milliseconds) {
                    m_Client.reqAccountSummary(
                        m_ClientId,
                        "All",
                        "AvailableFunds, NetLiquidation"
                    )

                    m_AwaitInitAccountSummary.await()
                }
            }
            catch (_: TimeoutCancellationException) {
                throw TimeoutException("IBKR Account Summary timed out.")
            }

            // Subscribe to account Pnl
            try {
                m_Accounts.forEach { (accountId, summary) ->
                    m_AwaitInitPnL = CompletableDeferred()
                    withTimeout(1_000.milliseconds) {
                        m_Client.reqPnL(
                            summary.requestId,
                            accountId,
                            ""
                        )

                        m_AwaitInitPnL.await()
                    }
                }
            }
            catch (_: TimeoutCancellationException) {
                throw TimeoutException("IBKR PnL timed out.")
            }

            m_State = State.ACTIVE
            m_Logger.info("Successfully established connection with IBKR Gateway for account handler client with ID:{$m_ClientId}")
        }
        catch(e: Exception) {
            m_Accounts.forEach { (_, summary) -> m_Client.cancelPnL(summary.requestId) }
            m_Client.cancelAccountSummary(m_ClientId)
            super.stop()

            m_Logger.warn("Unable to establish connection with IBKR Gateway for account handler client with ID:{$m_ClientId}", e)
        }
    }

    //===========================================================//

    private suspend fun stopWithoutLock() {
        if(m_State == State.INACTIVE && super.state() == State.INACTIVE) return

        m_Accounts.forEach { (_, summary) ->
            m_Client.cancelAccountSummary(summary.requestId)
            m_Client.cancelPnL(summary.requestId)
            m_Client.cancelHistoricalData(summary.requestId)
        }

        m_Accounts.clear()

        m_Counter.set(0)

        super.stop()

        m_State = State.INACTIVE
        m_Logger.info("Successfully closed IBKR account handler client with ID:{${m_ClientId}}")
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(clientId: Int, ibkrGateway: InteractiveBrokersGatewayService) : super(clientId, ibkrGateway)

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    private data class Summary(
        val requestId: Int,
        val summary: IbkrPortfolioAccountSummary
    )
}