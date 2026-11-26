package application.service.portfolio

import application.service.trader.ITraderService
import application.service.user.User
import config.MockTradingDatabase
import data.repository.portfolio.IPortfolioRepository
import data.repository.portfolio.sql.PortfolioEntity
import data.repository.portfolio.sql.toDomain
import data.repository.portfolio.sql.toEntity
import data.repository.trader.sql.toEntity
import data.repository.user.IUserRepository
import data.repository.user.sql.toDomain
import domain.trader.Trader
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.transaction.annotation.Transactional
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

@Transactional
class PortfolioServiceTest: MockTradingDatabase() {
    @Autowired
    private lateinit var portfolioService: IPortfolioService
    @MockitoBean
    private lateinit var traderService: ITraderService
    @MockitoSpyBean
    private lateinit var portfolioRepository: IPortfolioRepository
    @MockitoSpyBean
    private lateinit var userRepository: IUserRepository

    private lateinit var user: User
    private lateinit var trader: Trader

    @BeforeEach
    fun init() {
        user = userRepository.getAll().getOrThrow().first().toDomain()
        trader = user.portfolio.traders.first()
    }

    @Nested
    internal inner class UpdatePortfolioTest {
        @Test
        fun `updatePortfolio should throw exception when portfolioRepository fails to fetch portfolio`(){
            //Arrange
            val exception = IllegalStateException("Portfolio not found.")

            doReturn(Result.failure<PortfolioEntity>(exception))
                .whenever(portfolioRepository)
                .getById(user.portfolio.id)

            //Act & Assert
            val result = assertFailsWith<IllegalStateException>{
                portfolioService.updatePortfolio(user.portfolio)
            }

            assertSame(exception, result)
        }

        @Test
        fun `updatePortfolio should delete traders that no longer exist`() {
            // Arrange
            val portfolio = user.portfolio.toEntity()
            val trader = portfolio.traders.find { it.id == trader.id }
            trader!!.holdings.clear()
            portfolio.traders.removeIf { it.id == trader.id }

            // Act
            portfolioService.updatePortfolio(portfolio.toDomain())

            // Verify
            verify(traderService).deleteTrader(trader.id)
            verify(traderService, never()).updateTrader(any())
        }

        @Test
        fun `updatePortfolio should create new traders`() {
            // Arrange
            val newTrader = Trader(
                algorithm = trader.algorithm,
                securityIdentifier = trader.securityIdentifier,
                allocatedCapital = 30_000.0
            )

            val portfolio = user.portfolio.toEntity()
            portfolio.traders.add(newTrader.toEntity(portfolio))

            // Act
            portfolioService.updatePortfolio(portfolio.toDomain())

            // Verify
            verify(traderService).createTrader(
                eq(portfolio.id),
                argThat {
                    id == newTrader.id &&
                            availableCapital == newTrader.availableCapital &&
                            securityIdentifier == newTrader.securityIdentifier
                }
            )

            verify(traderService, never()).updateTrader(
                argThat { id == newTrader.id }
            )

            verify(portfolioRepository).save(
                argThat { id == portfolio.id }
            )
        }

        @Test
        fun `updatePortfolio should update existing traders`() {
            // Act
            portfolioService.updatePortfolio(user.portfolio)

            // Verify
            verify(traderService).updateTrader(
                argThat { id == trader.id }
            )
        }
    }
}