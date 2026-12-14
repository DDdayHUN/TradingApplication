package tradingapp.core.application.service.infrastructure.broker.ibkr

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.IBrokerService
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.toInteractiveBrokersOrder
import tradingapp.core.application.service.user.User
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.toEntity
import tradingapp.core.data.repository.order.ITradingOrderRepository
import tradingapp.core.data.repository.order.sql.toDomain
import tradingapp.core.data.repository.order.sql.toEntity
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

@Service
class InteractiveBrokersService(
    private val sessionManager: InteractiveBrokersSessionManager,
    private val userRepository: IUserRepository,
    private val traderRepository: ITraderRepository,
    private val tradingOrderRepository: ITradingOrderRepository,
    private val ibkrOrderRepository: IInteractiveBrokersOrderRepository
) : IBrokerService {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<InteractiveBrokersService>()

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
            ibkrOrderEntity.status = InteractiveBrokersOrder.Status.CANCELLED
            ibkrOrderRepository.save(ibkrOrderEntity).getOrThrow()
            throw e
        }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun getAllOrderForUser(userId: UUID): List<TradingOrder> {
        return ibkrOrderRepository.getAllByUserId(userId).getOrThrow().map { order -> order.tradingOrder.toDomain() }
    }

    //===========================================================//

    override fun getAccountSummary(userId: UUID): User.AccountSummary {
        val client = sessionManager.getClientSession(userId)
        val ibkrAccSum = client.getAccountSummary()

        return User.AccountSummary(
            availableCapital = ibkrAccSum.availableCapital,
            netLiquidation = ibkrAccSum.netLiquidation,
            dailyPnL = ibkrAccSum.dailyPnL,
            realizedPnL = ibkrAccSum.realizedPnL,
            unrealizedPnL = ibkrAccSum.unrealizedPnL
        )
    }
}