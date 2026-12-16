package tradingapp.core.application.service.trader

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.IMarketDataProvider
import tradingapp.core.data.repository.g_GSON
import tradingapp.core.data.repository.portfolio.IPortfolioRepository
import tradingapp.core.data.repository.security.toEntity
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.data.repository.trader.sql.toEntity
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.domain.algorithm.TradingAlgorithm
import tradingapp.core.domain.market.Quote
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.trader.SellSecurityHolding
import tradingapp.core.domain.trader.Trader
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

@Service
class TraderService(
    private val userRepository: IUserRepository,
    private val portfolioRepository: IPortfolioRepository,
    private val traderRepository: ITraderRepository,

    // NOTE : The lazy might just be a stop gap solution here,
    //        we can use it, cuz we only refer to these at runtime.
    @param:Lazy
    @param:Qualifier(value = "ibkr")
    private val ibkrMarketDataProvider: IMarketDataProvider,

    @param:Lazy
    @param:Qualifier(value = "finnhub")
    private val finnhubMarketDataProvider: IMarketDataProvider
) : ITraderService {

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<TraderService>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    override fun createTrader(portfolioId: UUID, trader: Trader): TraderEntity {
        val portfolioEntity = portfolioRepository.getById(portfolioId).getOrThrow()

        traderRepository.getById(trader.id)
            .onSuccess {
                m_Logger.warn("Trader already exists with ID:{${trader.id}}.")
                throw IllegalArgumentException("Trader already exists with ID:{${trader.id}}.")
            }

        val traderEntity = traderRepository.save(trader.toEntity(portfolioEntity)).getOrThrow()
        portfolioEntity.traders.add(traderEntity)

        m_Logger.info("Created trader with ID:{${trader.id}} for portfolio with ID:{$portfolioId}")

        return traderEntity
    }

    //===========================================================//

    @Transactional
    override fun updateTrader(trader: Trader): TraderEntity {
        val traderEntity = traderRepository.getById(trader.id).getOrThrow()
        traderEntity.securityIdentifier = trader.securityIdentifier.toEntity()
        traderEntity.capital = trader.availableCapital
        traderEntity.algorithmType = TradingAlgorithm.typeTagOf(trader.algorithm).getOrThrow()
        traderEntity.algorithmState = g_GSON.toJson(
            trader.algorithm,
            TradingAlgorithm::class.java
        )

        val domainHoldingsById = trader.holdings.associateBy { it.id }
        val entityHoldingsById = traderEntity.holdings.associateBy { it.id }

        // remove holdings that no longer exist
        traderEntity.holdings.removeIf { it.id !in domainHoldingsById }

        // add new holdings
        trader.holdings
            .filter { it.id !in entityHoldingsById }
            .forEach {
                traderEntity.holdings.add(it.toEntity(traderEntity))
            }

        // update existing holdings
        traderEntity.holdings
            .forEach { holdingEntity ->
                domainHoldingsById[holdingEntity.id]?.let { domainHolding ->
                    holdingEntity.amount = domainHolding.amount
                }
            }


        return traderRepository.save(traderEntity).getOrThrow()
    }

    //===========================================================//

    @Transactional
    override fun deleteTrader(traderId: UUID) {
        val traderEntity = traderRepository.getById(traderId).getOrThrow()

        if(traderEntity.holdings.isNotEmpty()) throw IllegalStateException("Holdings are not empty for trader with ID:{$traderId}")
        val portfolioEntity = traderEntity.portfolio
        portfolioEntity.traders.remove(traderEntity)

        m_Logger.info("Trader deleted with ID:{$traderId}.")
    }

    //===========================================================//

    @Transactional
    override fun executeAllTrader(userId: UUID): List<TradingOrder> {
        val userEntity = userRepository.getById(userId).getOrThrow()
        val traders = userEntity.portfolio.traders

        val orders = traders
            .flatMap { trader ->
                val domainTrader = trader.toDomain()
                val orders = domainTrader.runAlgorithm(getCurrentQuote(domainTrader.securityIdentifier))
                updateTrader(domainTrader)

                orders
            }

        m_Logger.info("All traders were executed for user with ID:{$userId}")

        return orders
    }

    //===========================================================//

    @Transactional
    override fun executeAllTrader(): List<TradingOrder> {
        val userIds = userRepository.getAll().getOrThrow().map { it.id }
        val orders = userIds.flatMap { userId -> executeAllTrader(userId) }
        return orders
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun forceSellAllHolding(userId: UUID, traderId: UUID): TradingOrder {
        val trader = traderRepository.getById(traderId).getOrThrow().toDomain()

        if(trader.holdings.isEmpty()) throw IllegalStateException("Holdings are empty for trader with ID:{$traderId}.")

        val holdingsToBeSold = trader.holdings
            .map {
                SellSecurityHolding(
                    securityHoldingId = it.id,
                    sellAmount = it.amount,
                    fillAmount = 0
                )
            }
            .toSet()

        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Sell(holdingsToBeSold),
            atPrice = getCurrentQuote(trader.securityIdentifier).currentPrice
        )

        m_Logger.info("Force Sell of all holdings was applied to trader with ID:{$traderId} for user with ID:{$userId}.")

        return order
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun forceSellAllHolding(userId: UUID): List<TradingOrder> {
        val userEntity = userRepository.getById(userId).getOrThrow()

        val orders = userEntity.portfolio.traders
            .filter { trader -> trader.holdings.isNotEmpty() }
            .map { traderEntity ->
                val trader = traderEntity.toDomain()
                val holdingsToBeSold = trader.holdings
                    .map { holding ->
                        SellSecurityHolding(
                            securityHoldingId = holding.id,
                            sellAmount = holding.amount,
                            fillAmount = 0
                        )
                    }
                    .toSet()

                TradingOrder(
                    traderId = trader.id,
                    securityIdentifier = trader.securityIdentifier,
                    signal = TradingOrder.Signal.Sell(holdingsToBeSold),
                    atPrice = getCurrentQuote(trader.securityIdentifier).currentPrice
                )
            }

        m_Logger.info("Force Sell of all holdings for all traders was applied successfully for user with ID:{$userId}.")

        return orders
    }

    //===========================================================//

    // TODO : Phase finnhub provider out from here, or least switch the order.
    private fun getCurrentQuote(securityIdentifier: SecurityIdentifier): Quote {
        try {
            return finnhubMarketDataProvider.getQuote(securityIdentifier)
        }
        catch (_: Exception) {
            m_Logger.warn("Finnhub quote failed for {}, trying IBKR", securityIdentifier.tickerSymbol)
            return ibkrMarketDataProvider.getQuote(securityIdentifier)
        }
    }
}