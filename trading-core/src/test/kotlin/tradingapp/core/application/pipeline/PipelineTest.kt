package tradingapp.core.application.pipeline

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.testcontainers.junit.jupiter.Testcontainers
import tradingapp.core.api.SpringMain
import tradingapp.core.application.service.infrastructure.broker.ibkr.InteractiveBrokersService
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.user.User
import tradingapp.core.config.MockTradingDatabase
import tradingapp.core.data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toDomain
import tradingapp.core.domain.trader.SellSecurityHolding
import tradingapp.core.domain.trader.Trader
import tradingapp.core.domain.trader.TradingOrder
import java.time.Instant
import java.util.*
import kotlin.test.assertEquals

@SpringBootTest(classes = [SpringMain::class])
@Testcontainers
class PipelineTest: MockTradingDatabase() {
    @Autowired
    private lateinit var brokerService: InteractiveBrokersService
    @Autowired
    private lateinit var orderHandler: InteractiveBrokersOrderHandlerService
    @Autowired
    private lateinit var traderRepository: ITraderRepository
    @Autowired
    private lateinit var userRepository: IUserRepository
    @Autowired
    private lateinit var ibkrOrderRepository: IInteractiveBrokersOrderRepository
    @MockitoBean
    private lateinit var sessionManager: InteractiveBrokersSessionManager

    private val holding1Id = UUID.fromString("5c320de3-4821-4cce-93d2-31f24b1184bc")
    private val holding2Id = UUID.fromString("5c370de3-4821-4cce-93d2-31f24b1184bc")

    private lateinit var user: User
    private lateinit var trader: Trader
    private var brokerOrderId = 100

    @BeforeEach
    fun init(){
        user = userRepository.getAll().getOrThrow().first().toDomain()
        trader = user.portfolio.traders.first()
        whenever(sessionManager.getClientSession(user.id)).thenReturn(Mockito.mock())
    }

    @Test
    fun `buy order should update holdings and capital after fill`(){
        // Arrange
        val fillPrice = 100.0

        val client = sessionManager.getClientSession(user.id)

        whenever(client.reserveOrderId()).thenReturn(brokerOrderId)

        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Buy(
                amount = 11
            ),
            atPrice = 123.0,
            createdAt = Instant.now()
        )

        // Act

        brokerService.submitOrderForUser(user.id, order)

        // Verify

        verify(client).placeOrder(
            eq(brokerOrderId),
            any(),
            argThat {
                action().toString() == "BUY" &&
                        totalQuantity().toString().toDouble() == 11.0
            }
        )

        // Simulate Response

        orderHandler.handle(
            InteractiveBrokersOrderHandlerService.OrderEvent.Submitted(
                user.id,
                brokerOrderId
            )
        )

        orderHandler.handle(
            InteractiveBrokersOrderHandlerService.OrderEvent.Filled(
                userId = user.id,
                orderId = brokerOrderId,
                filled = "11",
                averageFillPrice = fillPrice
            )
        )

        // Assert

        val updatedTrader = traderRepository.getById(trader.id).getOrThrow().toDomain()

        assertEquals(18900.0, updatedTrader.availableCapital)
        assertEquals(4, updatedTrader.holdings.size)
    }

    @Test
    fun `sell order should update holdings and capital after fill`(){
        // Arrange
        val fillPrice = 100.0

        val client = sessionManager.getClientSession(user.id)

        whenever(client.reserveOrderId()).thenReturn(brokerOrderId)

        val holding1 = trader.holdings.first { holding -> holding.id == holding1Id }
        val holding2 = trader.holdings.first { holding -> holding.id == holding2Id }

        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Sell(
                sellHoldings = setOf(
                    SellSecurityHolding(holding1Id, 5, fillAmount = 0)
                )
            ),
            atPrice = 159.0,
            createdAt = Instant.now()
        )

        //Act

        brokerService.submitOrderForUser(user.id, order)


        // Verify the order sent to IBKR

        verify(client).placeOrder(
            eq(brokerOrderId),
            any(),
            argThat {
                action().toString() == "SELL" &&
                        totalQuantity().toString().toDouble() == 5.0
            }
        )


        // Simulate Response

        orderHandler.handle(
            InteractiveBrokersOrderHandlerService.OrderEvent.Submitted(
                user.id,
                brokerOrderId
            )
        )

        orderHandler.handle(
            InteractiveBrokersOrderHandlerService.OrderEvent.Filled(
                userId = user.id,
                orderId = brokerOrderId,
                filled = "5",
                averageFillPrice = fillPrice
            )
        )

        // Assert

        val updatedTrader = traderRepository.getById(trader.id).getOrThrow().toDomain()

        assertEquals(20500.0, updatedTrader.availableCapital, 0.0001)
        assertEquals(2, updatedTrader.holdings.size)
    }
}