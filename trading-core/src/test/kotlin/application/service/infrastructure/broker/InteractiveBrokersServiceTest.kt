package application.service.infrastructure.broker

import application.service.infrastructure.broker.ibkr.IbkrPortfolioAccountSummary
import application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import application.service.user.User
import config.MockTradingDatabase
import data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import data.repository.order.ITradingOrderRepository
import data.repository.trader.ITraderRepository
import data.repository.user.IUserRepository
import data.repository.user.sql.toDomain
import domain.trader.Trader
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import kotlin.test.Test

class InteractiveBrokersServiceTest: MockTradingDatabase() {
    @Autowired
    private lateinit var ibkrService: IBrokerService
    @Autowired
    private lateinit var userRepository: IUserRepository
    @Autowired
    private lateinit var traderRepository: ITraderRepository
    @Autowired
    private lateinit var tradingOrderRepository: ITradingOrderRepository
    @Autowired
    private lateinit var ibkrOrderRepository: IInteractiveBrokersOrderRepository
    @MockitoBean
    private lateinit var sessionManager: InteractiveBrokersSessionManager

    private lateinit var user: User
    private lateinit var trader: Trader

    private val brokerOrderId = 100

    @BeforeEach
    fun init(){
        user = userRepository.getAll().getOrThrow().first().toDomain()
        trader = user.portfolio.traders.first()

        whenever(sessionManager.getClientSession(user.id)).thenReturn(mock())
    }

    @Test
    fun `getAccountSummary should return mapped account summary`(){
        // Arrange

        val client = sessionManager.getClientSession(user.id)
        val accountSummary = mock<IbkrPortfolioAccountSummary> {
            on { availableCapital } doReturn 10_000.0
            on { netLiquidation } doReturn 15_000.0
        }

        whenever(client.getAccountSummary()).thenReturn(accountSummary)

        // Act

        val result = ibkrService.getAccountSummary(user.id)

        // Verify

        verify(client).getAccountSummary()

        // Assert

        Assertions.assertEquals(10_000.0, result.availableCapital)
        Assertions.assertEquals(15_000.0, result.netLiquidation)
    }
}