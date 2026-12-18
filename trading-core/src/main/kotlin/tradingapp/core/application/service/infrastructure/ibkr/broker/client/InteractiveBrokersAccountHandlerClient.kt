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

    override fun accountSummaryProtoBuf(p0: AccountSummaryProto.AccountSummary?) {
        if (p0 == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryProtoBuf message. Message: {}", p0)
            return
        }

        val value = p0.value.toDoubleOrNull()
            ?: return

        val entry = m_Accounts.entries
            .first { it.key == p0.account }

        when (p0.tag) {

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

        m_Logger.debug("Received IBKR accountSummaryProtoBuf message: {}", p0)
    }

    //===========================================================//

    override fun accountSummaryEndProtoBuf(p0: AccountSummaryEndProto.AccountSummaryEnd?) {
        if (p0 == null) {
            m_Logger.debug("Received invalid IBKR accountSummaryEndProtoBuf message. Message: {}", p0)
            return
        }

        m_AwaitInitAccountSummary.complete(Unit)
        m_Logger.debug("Received IBKR accountSummaryEndProtoBuf message: {}", p0)
    }

    //===========================================================//

    override fun pnlProtoBuf(p0: PnLProto.PnL?){
        if(p0 == null){
            m_Logger.debug("Received invalid IBKR pnlProtoBuf message. Message: {}", p0)
            return
        }

        val entry = m_Accounts.entries
            .first { it.value.requestId == p0.reqId }

        m_Accounts[entry.key] = entry.value.copy(
            summary = entry.value.summary.copy(
                dailyPnL = p0.dailyPnL,
                realizedPnL = p0.realizedPnL,
                unrealizedPnL = p0.unrealizedPnL
            )
        )

        m_AwaitInitPnL.complete(Unit)
        m_Logger.debug("Received IBKR pnlProtoBuf message: {}", p0)
    }

    //===========================================================//

    override fun managedAccountsProtoBuf(p0: ManagedAccountsProto.ManagedAccounts?) {
        if(p0 == null){
            m_Logger.debug("Received invalid IBKR managedAccountsProtoBuf message. Message: {}", p0)
            return
        }

        p0.accountsList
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
        m_Logger.debug("Received IBKR accountsProtoBuf message: {}", p0)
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
            m_AwaitInitAccounts = CompletableDeferred()
            m_AwaitInitAccountSummary = CompletableDeferred()
            m_AwaitInitPnL = CompletableDeferred()

            // Start base
            super.start()

            // Get Accounts
            try {
                withTimeout(3_000.milliseconds) {
                    m_Client.reqManagedAccts()
                    m_AwaitInitAccounts.await()
                }
            }
            catch (_: TimeoutCancellationException) {
                throw TimeoutException("IBKR Get Accounts timed out.")
            }

            // Subscribe to accountSummary
            try {
                withTimeout(3_000.milliseconds) {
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
                    withTimeout(3_000.milliseconds) {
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