package tradingapp.core.application.service.infrastructure.broker

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Import
import tradingapp.core.application.config.InteractiveBrokersGatewayConfiguration
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.trader.TraderService
import tradingapp.core.application.service.user.User
import tradingapp.core.config.MockTradingDatabase
import tradingapp.core.data.infrastructure.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.repository.order.ITradingOrderRepository
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toDomain
import tradingapp.core.domain.trader.Trader

@Import(value = [
    TraderService::class,
    InteractiveBrokersOrderHandlerService::class,
    InteractiveBrokersGatewayService::class
])
@EnableConfigurationProperties(value = [
    InteractiveBrokersGatewayConfiguration::class
])
class InteractiveBrokersServiceTest: MockTradingDatabase() {
    @Autowired
    private lateinit var brokerService: InteractiveBrokersGatewayService
    @Autowired
    private lateinit var userRepository: IUserRepository
    @Autowired
    private lateinit var traderRepository: ITraderRepository
    @Autowired
    private lateinit var tradingOrderRepository: ITradingOrderRepository
    @Autowired
    private lateinit var ibkrOrderRepository: IInteractiveBrokersOrderRepository

    private lateinit var user: User
    private lateinit var trader: Trader

    @BeforeEach
    fun init() {
        user = userRepository.getAll().getOrThrow().first().toDomain()
        trader = user.portfolio.traders.first()
    }

    /* NOTE : Ennek a tesztnek szerintem nagyon nincsen ertelme, de ehhhhh.
    @Test
    fun `getAccountSummary should return mapped account summary`() {
        // Arrange

        val accountSummary = mock<User.AccountSummary> {
            on { availableCapital } doReturn 10_000.0
            on { netLiquidation } doReturn 15_000.0
            on { dailyPnL } doReturn 0.0
            on { realizedPnL } doReturn 0.0
            on { unrealizedPnL } doReturn 0.0
        }

        whenever(brokerService.getAccountSummary(user.id)).thenReturn(accountSummary)

        // Act

        val result = brokerService.getAccountSummary(user.id)

        // Verify

        verify(brokerService).getAccountSummary(user.id)

        // Assert

        Assertions.assertEquals(10_000.0, result.availableCapital)
        Assertions.assertEquals(15_000.0, result.netLiquidation)
        Assertions.assertEquals(0.0, result.dailyPnL)
        Assertions.assertEquals(0.0, result.realizedPnL)
        Assertions.assertEquals(0.0, result.unrealizedPnL)
    }*/
}