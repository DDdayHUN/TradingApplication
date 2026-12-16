package tradingapp.core.application.service.infrastructure.broker

import tradingapp.core.config.MockTradingDatabase

class InteractiveBrokersServiceTest: MockTradingDatabase() {
    /*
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