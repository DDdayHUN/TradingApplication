package tradingapp.core.application.service.infrastructure.ibkr.broker

import kotlinx.coroutines.*
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.IMarketDataProvider
import tradingapp.core.application.service.trader.ITraderService
import tradingapp.core.application.tester.TradingAlgorithmEvaluator
import tradingapp.core.data.repository.historical_data.HistoricalMarketDataProvider
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toDomain
import tradingapp.core.domain.algorithm.TradingAlgorithm
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.tax.Taxation
import tradingapp.core.domain.trader.Trader
import tradingapp.core.domain.trader.TradingOrder
import java.util.*
import kotlin.time.Instant

//===========================================================//
/**
 * This is only for testing purposes.
 */
//===========================================================//

@Component
@Profile("dev")
class InteractiveBrokersTest(
    private val brokerService: InteractiveBrokersGatewayService,
    private val traderService: ITraderService,
    private val userRepository: IUserRepository,

    @param:Qualifier("ibkr")
    private val ibkrMarketDataProvider: IMarketDataProvider,

    @param:Qualifier("finnhub")
    private val finnhubMarketDataProvider: IMarketDataProvider
) {
    //===========================================================//
    //===========================================================//

    private val logger = logger<InteractiveBrokersTest>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startCapital = 10_000.0
    private val startDate = Instant.parse("2021-01-01T00:00:00Z")
    private val endDate = Instant.parse("2026-01-01T00:00:00Z")
    private val evaluationWindowStepYears = 1 // default: 1 - for accurate results.

    private val taxation = Taxation.Type.Hungary
    private val provider = HistoricalMarketDataProvider.get(HistoricalMarketDataProvider.Type.YahooHistoricalMarketDataRepository)

    // private val userId = UUID.fromString("f0792158-24a0-427f-999d-6cf8fa3a0cf3")
    private val userId = UUID.fromString("aa7f8d07-ad09-409c-806d-64c765689c24")

    //===========================================================//
    //===========================================================//


    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun getFinnhubMarketData() {
        scope.launch {
            try {
                val identifier = SecurityIdentifier(
                    isin = "US4370761029",
                    tickerSymbol = "HD",
                    currency = "USD"
                )
                val quote = finnhubMarketDataProvider.getQuote(identifier)
                logger.info("Current Price for identifier: $quote")
            }
            catch(e: Exception){
                throw e
            }
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun getIbkrMarketData() {
        scope.launch {
            try {
                val identifier = SecurityIdentifier(
                    isin = "US4370761029",
                    tickerSymbol = "HD",
                    currency = "USD"
                )
                val quote = ibkrMarketDataProvider.getQuote(identifier)
                logger.info("Current Price for identifier: $quote")
            }
            catch(e: Exception){
                throw e
            }
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun placeConcurrentTestOrders() {
        scope.launch {
            try {
                val orders = traderService.executeAllTrader(userId)

                orders.forEach { order ->
                    logger.info("Order: $order")
                    brokerService.submitOrderForUser(userId, order)
                }

                logger.info("All concurrent trader jobs finished")
            }
            catch (e: Exception) {
                logger.error(
                    "Concurrent trading test failed",
                    e
                )
            }
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 12 12 * * *",
        zone = "Europe/Budapest"
    )
    fun sellAllHolding() {
        scope.launch {
            val orders = traderService.forceSellAllHolding(userId)
            orders.forEach { order ->
                brokerService.submitOrderForUser(userId, order)
            }
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun buyHolding() {
        scope.launch {
            try {
                val user = userRepository.getById(userId).getOrThrow().toDomain()
                val portfolio = user.portfolio

                portfolio.traders.forEach { trader ->
                    val order = TradingOrder(
                        traderId = trader.id,
                        securityIdentifier = trader.securityIdentifier,
                        signal = TradingOrder.Signal.Buy(amount = 3),
                        atPrice = 433.0
                    )
                    brokerService.submitOrderForUser(userId, order)
                }
            }
            catch(e: Exception){
                throw e
            }
        }
    }

    //===========================================================//

    fun createTraders() {
        scope.launch {
            val user = userRepository.getById(userId).getOrThrow().toDomain()
            val portfolio = user.portfolio
            val traders = portfolio.traders
            val traderSecurities = traders.map { trader-> trader.securityIdentifier }
            val securityList = provider.getAllSecurityIdentifiers().getOrThrow().filter { security -> security !in traderSecurities }

            securityList.map { security ->
                async {
                    val trader = Trader(
                        securityIdentifier = security,
                        allocatedCapital = 20000.0,
                        algorithm = TradingAlgorithm.create(
                            type = TradingAlgorithm.Type.TACPP46,
                            history = provider.getBySecurityIdentifier(security).getOrThrow()
                        ).getOrThrow()
                    )
                    traderService.createTrader(
                        portfolioId = portfolio.id,
                        trader = trader
                    )
                }
            }.awaitAll()
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun deleteTraders() {
        scope.launch {
            sellAllHolding()
            val user = userRepository.getById(userId).getOrThrow().toDomain()
            val portfolio = user.portfolio
            portfolio.traders.map { trader ->
                async {
                    traderService.deleteTrader(trader.id)
                }
            }.awaitAll()
        }
    }

    //===========================================================//

    @Scheduled(
        cron="0 09 12 * * *",
        zone = "Europe/Budapest"
    )
    fun createTradersByEvalOutput() {
        scope.launch {
            val evalOutput = TradingAlgorithmEvaluator(
                provider = provider,
                tradingAlgorithmType = TradingAlgorithm.Type.TACPP46,
                capital = startCapital,
                taxation = taxation,
                evaluationStartYear = startDate,
                evaluationEndYear = endDate,
                windowStepYears = evaluationWindowStepYears
            ).runEvaluationOnAll().getBestList(3)

            val user = userRepository.getById(userId).getOrThrow().toDomain()
            val portfolio = user.portfolio
            val traders = portfolio.traders
            val traderSecurities = traders.map { trader-> trader.securityIdentifier }
            val notTradedGoodSecurities = evalOutput.filter { security -> security !in traderSecurities }

            notTradedGoodSecurities.forEach { security ->
                val trader = Trader(
                    securityIdentifier = security,
                    allocatedCapital = 10000.0,
                    algorithm = TradingAlgorithm.create(
                        type = TradingAlgorithm.Type.TACPP46,
                        history = provider.getBySecurityIdentifier(security).getOrThrow()
                    ).getOrThrow()
                )
                traderService.createTrader(
                    portfolioId = portfolio.id,
                    trader = trader
                )
            }
        }
    }
}