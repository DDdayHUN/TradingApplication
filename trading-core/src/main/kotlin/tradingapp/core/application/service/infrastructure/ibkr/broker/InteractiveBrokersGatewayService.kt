package tradingapp.core.application.service.infrastructure.ibkr.broker

import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.config.InteractiveBrokersGatewayConfiguration
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.IBrokerService
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.*
import tradingapp.core.application.service.user.User
import tradingapp.core.data.infrastructure.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.infrastructure.ibkr.sql.order.toDomain
import tradingapp.core.data.infrastructure.ibkr.sql.order.toEntity
import tradingapp.core.data.infrastructure.ibkr.sql.user.IInteractiveBrokersUserRepository
import tradingapp.core.data.infrastructure.ibkr.sql.user.toDomain
import tradingapp.core.data.repository.order.ITradingOrderRepository
import tradingapp.core.data.repository.order.sql.toDomain
import tradingapp.core.data.repository.order.sql.toEntity
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.trader.TradingOrder
import tradingapp.core.exception.UnrecoverableStateException
import java.util.*
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

@Service(value = "ibkr")
class InteractiveBrokersGatewayService : IBrokerService {
    //===========================================================//
    //===========================================================//
    // Public Field(s)

    val host: String get() = m_IbkrGatewayConfig.host
    val port: Int get() = m_IbkrGatewayConfig.port

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_IbkrOrderHandlerClient: InteractiveBrokersOrderHandlerClient
    private val m_IbkrAccountHandlerClient: InteractiveBrokersAccountHandlerClient

    //===========================================================//

    private val m_IbkrGatewayConfig: InteractiveBrokersGatewayConfiguration
    private val m_IbkrUserRepository: IInteractiveBrokersUserRepository
    private val m_TraderRepository: ITraderRepository
    private val m_TradingOrderRepository: ITradingOrderRepository
    private val m_IbkrOrderRepository: IInteractiveBrokersOrderRepository

    //===========================================================//

    private var m_State = State.INACTIVE
    private val m_GatewayLock = ReentrantReadWriteLock()

    private val m_Logger = logger<InteractiveBrokersClient>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    // TODO [v1.0] Fix nested Transactional so Spring can handle both...
    @Transactional
    override fun submitOrders(userId: UUID, orders: List<TradingOrder>) = runBlocking {
        m_GatewayLock.read {
            throwIfShutDown()

            val map: Map<TradingOrder, TraderEntity> = orders
                .zip(m_TraderRepository.getAllById(orders.map { it.traderId }).getOrThrow())
                .toMap()

            map.forEach { (order, traderEntity) ->
                try {
                    submitOrderAttempt(userId, order, traderEntity)
                }
                catch(e: Exception) {
                    m_Logger.warn("Submission of an order failed for user with ID:{$userId} and order ID:{${order.id}}", e)
                }
            }
        }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun cancelOrders(userId: UUID, orders: List<TradingOrder>) = runBlocking {
        m_GatewayLock.read {
            throwIfShutDown()

            val ibkrUser = m_IbkrUserRepository.getById(userId).getOrThrow().toDomain()
            val ibkrOrders = m_IbkrOrderRepository.getAllById(orders.map { it.id }).getOrThrow().map { it.toDomain() }

            ibkrOrders.forEach { ibkrOrder ->
                m_IbkrOrderHandlerClient.cancelOrder(ibkrUser, ibkrOrder)
            }
        }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun cancelAllOrdersForUser(userId: UUID) = runBlocking {
        m_GatewayLock.read {
            throwIfShutDown()

            val ibkrUser = m_IbkrUserRepository.getById(userId).getOrThrow().toDomain()
            val openIbkrOrders = m_IbkrOrderRepository.getOpenOrders(ibkrUser.userId).getOrThrow().map { it.toDomain() }

            openIbkrOrders.forEach { openIbkrOrder ->
                m_IbkrOrderHandlerClient.cancelOrder(ibkrUser, openIbkrOrder)
            }
        }
    }

    //===========================================================//

    override fun getQuote(securityIdentifier: SecurityIdentifier): Quote = runBlocking {
        m_GatewayLock.read {
            throwIfShutDown()

            return@runBlocking m_IbkrOrderHandlerClient.getQuote(securityIdentifier)
        }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun getAllOrderForUser(userId: UUID): List<TradingOrder> {
        m_GatewayLock.read {
            throwIfShutDown()

            return m_IbkrOrderRepository.getAllByUserId(userId).getOrThrow().map { order ->
                order.tradingOrder.toDomain()
            }
        }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    fun getAllIbkrOrderForUser(userId: UUID): List<InteractiveBrokersOrder> {
        m_GatewayLock.read {
            throwIfShutDown()

            return m_IbkrOrderRepository.getAllByUserId(userId).getOrThrow().map { order ->
                order.toDomain()
            }
        }
    }

    //===========================================================//

    override fun getAccountSummary(userId: UUID): User.AccountSummary = runBlocking {
        m_GatewayLock.read {
            throwIfShutDown()

            val ibkrUser = m_IbkrUserRepository.getById(userId).getOrThrow().toDomain()
            return@runBlocking m_IbkrAccountHandlerClient.getAccountSummary(ibkrUser).toDomain()
        }
    }

    //===========================================================//

    override fun isActive(): Boolean {
        return m_State == State.ACTIVE
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected suspend fun submitOrderAttempt(userId: UUID, order: TradingOrder, traderEntity: TraderEntity) {
        val orderEntity = m_TradingOrderRepository.save(order.toEntity(traderEntity)).getOrThrow()

        val ibkrOrder = order.toInteractiveBrokersOrder(m_IbkrOrderHandlerClient.reserveOrderId())
        m_IbkrOrderRepository.save(ibkrOrder.toEntity(orderEntity)).getOrThrow()

        val ibkrUser = m_IbkrUserRepository.getById(userId).getOrThrow().toDomain()
        m_IbkrOrderHandlerClient.submitOrder(ibkrUser, ibkrOrder)
    }

    //===========================================================//
    // Lifecycle Method(s)

    @PostConstruct
    private fun start() = runBlocking {
        m_GatewayLock.write {
            m_IbkrOrderHandlerClient.start()
            m_IbkrAccountHandlerClient.start()

            if(!m_IbkrOrderHandlerClient.isActive()) {
                throw UnrecoverableStateException("Unable to connect order handler client to IBKR gateway.")
            }

            if(!m_IbkrAccountHandlerClient.isActive()) {
                throw UnrecoverableStateException("Unable to connect account handler client to IBKR gateway.")
            }

            m_State = State.ACTIVE
        }
    }

    //===========================================================//

    @PreDestroy
    private fun shutdown() = runBlocking {
        m_GatewayLock.write {
            m_IbkrOrderHandlerClient.stop()
            m_IbkrAccountHandlerClient.stop()

            if (m_IbkrOrderHandlerClient.isActive()) {
                m_Logger.info("Shutdown was not completed successfully, order handler client is still active.")
            }
            if (m_IbkrAccountHandlerClient.isActive()) {
                m_Logger.info("Shutdown was not completed successfully, account handler client is still active.")
            }

            m_State = State.SHUTDOWN
        }
    }

    //===========================================================//

    private fun throwIfShutDown() {
        if (m_State == State.SHUTDOWN) throw IllegalStateException("IBKR gateway has already been shutdown.")
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(
        orderHandlerService: InteractiveBrokersOrderHandlerService,
        ibkrGatewayConfig: InteractiveBrokersGatewayConfiguration,
        ibkrUserRepository: IInteractiveBrokersUserRepository,
        traderRepository: ITraderRepository,
        tradingOrderRepository: ITradingOrderRepository,
        ibkrOrderRepository: IInteractiveBrokersOrderRepository
    ) {
        m_IbkrGatewayConfig = ibkrGatewayConfig
        m_IbkrUserRepository = ibkrUserRepository
        m_TraderRepository = traderRepository
        m_TradingOrderRepository = tradingOrderRepository
        m_IbkrOrderRepository = ibkrOrderRepository

        m_IbkrOrderHandlerClient = InteractiveBrokersOrderHandlerClient(0, this, orderHandlerService)
        m_IbkrAccountHandlerClient = InteractiveBrokersAccountHandlerClient(1, this)
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    private enum class State {
        ACTIVE,
        INACTIVE,
        SHUTDOWN
    }
}