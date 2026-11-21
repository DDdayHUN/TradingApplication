package application.service.trader

import application.provider.MarketDataProvider
import application.service.user.User
import config.BaseDBTest
import data.repository.historical_data.IHistoricalMarketDataProvider
import data.repository.portfolio.IPortfolioRepository
import data.repository.portfolio.sql.PortfolioEntity
import data.repository.portfolio.sql.toDomain
import data.repository.trader.ITraderRepository
import data.repository.trader.sql.TraderEntity
import data.repository.trader.sql.toDomain
import data.repository.user.IUserRepository
import data.repository.user.sql.toDomain
import domain.algorithm.TradingAlgorithm
import domain.market.security.SecurityIdentifier
import domain.trader.Trader
import org.junit.jupiter.api.BeforeEach
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.transaction.annotation.Transactional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CreateTraderTest: BaseDBTest() {
    @Autowired
    private lateinit var traderService: ITraderService
    @Autowired
    @Qualifier("yahoo")
    private lateinit var provider: IHistoricalMarketDataProvider
    @MockitoBean
    private lateinit var currentMarketDataProvider: MarketDataProvider
    @MockitoSpyBean
    private lateinit var traderRepository: ITraderRepository
    @MockitoSpyBean
    private lateinit var userRepository: IUserRepository
    @MockitoSpyBean
    private lateinit var portfolioRepository: IPortfolioRepository

    private lateinit var user: User
    private lateinit var trader: Trader

    @BeforeEach
    fun init() {
        user = userRepository.getAll().getOrThrow().first().toDomain()
        trader = user.portfolio.traders.first()
    }

    @Test
    fun `createTrader should throw exception when portfolio is null`(){
        // Arrange
        val exception = IllegalStateException("No Portfolio found")

        doReturn(Result.failure<PortfolioEntity>(exception))
            .whenever(portfolioRepository)
            .getById(user.portfolio.id)

        // Act & Assert

        val result = assertFailsWith<IllegalStateException>{
            traderService.createTrader(user.portfolio.id, trader)
        }

        assertEquals(exception, result)
        assertEquals(exception.message, result.message)
    }

    @Test
    fun `createTrader should throw exception when duplicate trader is found`(){
        // Arrange
        val expectedMessage = "Trader with ID: {${trader.id}} already exists."

        // Act & Assert
        val result = assertFailsWith<IllegalArgumentException>{
            traderService.createTrader(user.portfolio.id, trader)
        }

        assertEquals(expectedMessage, result.message)
    }

    @Test
    fun `createTrader should throw exception when repository fails to save trader`(){
        //Arrange
        val security = SecurityIdentifier(
            isin = "US0378331005",
            tickerSymbol = "AAPL",
            currency = "USD"
        )
        val traderToBeSaved = Trader(
            securityIdentifier = security,
            allocatedCapital = 20_000.0,
            algorithm = TradingAlgorithm.create(
                type = TradingAlgorithm.Type.TACPP46,
                history = provider.getBySecurityIdentifier(security).getOrThrow()
            ).getOrThrow()
        )
        val exception = IllegalStateException("Trader failed to save.")

        doReturn(Result.failure<TraderEntity>(exception))
            .whenever(traderRepository)
            .save(any())

        // Act & Assert
        val result = assertFailsWith<IllegalStateException>{
            traderService.createTrader(user.portfolio.id, traderToBeSaved)
        }

        assertSame(exception, result)
    }

    @Test
    @Transactional
    fun `createTrader should save and return new Trader`(){
        //Arrange
        val security = SecurityIdentifier(
            isin = "US0378331005",
            tickerSymbol = "AAPL",
            currency = "USD"
        )
        val traderToBeSaved = Trader(
            securityIdentifier = security,
            allocatedCapital = 20_000.0,
            algorithm = TradingAlgorithm.create(
                type = TradingAlgorithm.Type.TACPP46,
                history = provider.getBySecurityIdentifier(security).getOrThrow()
            ).getOrThrow()
        )

        // Act
        traderService.createTrader(user.portfolio.id, traderToBeSaved)

        //Assert
        val savedTrader = traderRepository.getById(traderToBeSaved.id).getOrThrow().toDomain()
        val savedPortfolio = portfolioRepository.getById(user.portfolio.id).getOrThrow().toDomain()

        assertEquals(traderToBeSaved.id, savedTrader.id)
        assertEquals(traderToBeSaved.availableCapital, savedTrader.availableCapital)
        //TODO[v1.0] Override equals() for algorithms...
        //assertEquals(traderToBeSaved.algorithm, savedTrader.algorithm)
        assertEquals(traderToBeSaved.holdings, savedTrader.holdings)
        assertEquals(traderToBeSaved.securityIdentifier, savedTrader.securityIdentifier)

        assertTrue(
            savedPortfolio.traders.any {trader ->
                trader.id == traderToBeSaved.id
            }
        )
    }
}