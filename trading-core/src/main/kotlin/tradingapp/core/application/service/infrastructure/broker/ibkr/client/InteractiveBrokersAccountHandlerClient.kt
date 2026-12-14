package tradingapp.core.application.service.infrastructure.broker.ibkr.client

import com.ib.client.*
import com.ib.client.protobuf.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.IbkrPortfolioAccountSummary
import java.util.concurrent.ConcurrentSkipListSet
import java.util.concurrent.TimeoutException
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.properties.Delegates
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalAtomicApi::class)
class InteractiveBrokersAccountHandlerClient : InteractiveBrokersClient {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private var m_State = AtomicReference(SessionState.INACTIVE)
    private val m_ObjectMutex = Mutex()

    private val m_Logger = logger<InteractiveBrokersClient>()

    private val m_AccountIds = ConcurrentSkipListSet<String>()

    //===========================================================//

    private var m_AwaitInitAccountSummary = CompletableDeferred<Unit>()
    private var m_AwaitInitPnL = CompletableDeferred<Unit>()


    private val requestId: Int
    private var m_LatestAvailableFunds  by Delegates.notNull<Double>()
    private var m_LatestNetLiquidation  by Delegates.notNull<Double>()
    private var m_LatestDailyPnl        by Delegates.notNull<Double>()
    private var m_LatestRealizedPnL     by Delegates.notNull<Double>()
    private var m_LatestUnrealizedPnL   by Delegates.notNull<Double>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override suspend fun start() {
        m_ObjectMutex.withLock {
            if(m_State.load() == SessionState.ACTIVE) return // TODO :

            try {
                super.start()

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
                    m_AwaitInitPnL = CompletableDeferred()
                    withTimeout(1_000.milliseconds) {
                        m_AccountIds.forEach { accountId ->
                            m_Client.reqPnL(
                                m_ClientId,
                                accountId,
                                ""
                            )
                        }

                        m_AwaitInitPnL.await()
                    }
                }
                catch (_: TimeoutCancellationException) {
                    throw TimeoutException("IBKR PnL timed out.")
                }

                m_Logger.info("Successfully established connection with IBKR Gateway for account handler client with ID:{$m_ClientId}")
            }
            catch(e: Exception) {
                if(m_AwaitInitPnL.isCompleted) m_Client.cancelPnL(m_ClientId)
                if(m_AwaitInitAccountSummary.isCompleted) m_Client.cancelAccountSummary(m_ClientId)
                if(super.isActive()) super.stop()

                m_Logger.warn("Unable to establish connection with IBKR Gateway for account handler client with ID:{$m_ClientId}", e)
            }
        }
    }

    open suspend fun stop() {
        m_ObjectMutex.withLock {
            if(m_State.load() == SessionState.INACTIVE) return

            m_Client.cancelAccountSummary(id)
            m_Client.cancelPnL(id)
            m_Client.cancelHistoricalData(id)
            m_Client.eDisconnect()
            stopEReaderAndReaderThread()

            m_NextOrderId.set(-1)
            m_PendingPrices.values.forEach { pending -> pending.cancel() }
            m_PendingPrices.clear()
            m_PendingHistoricalData.values.forEach { pending -> pending.result.cancel()}
            m_PendingHistoricalData.clear()

            m_State.store(SessionState.INACTIVE)
            m_Logger.info("Successfully closed IBKR client with ID:{${m_ClientId}}")
        }
    }

    //===========================================================//

    fun getAccountSummary(): IbkrPortfolioAccountSummary {
        check(isActive()) { "IBKR client is not active for client with ID:{${m_ClientId}}" }

        return IbkrPortfolioAccountSummary(
            availableCapital = m_LatestAvailableFunds,
            netLiquidation = m_LatestNetLiquidation,
            dailyPnL = m_LatestDailyPnl,
            realizedPnL = m_LatestRealizedPnL,
            unrealizedPnL = m_LatestUnrealizedPnL
        )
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

        m_AccountIds.add(message.account)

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
}