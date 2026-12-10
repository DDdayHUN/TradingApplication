package tradingapp.core.application.pipeline

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import tradingapp.core.application.service.infrastructure.broker.ibkr.InteractiveBrokersService
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService.OrderEvent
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
    fun `buy order should update holdings and capital after each fill`(){
        // Arrange
        val fillPrice = 100.0

        val client = sessionManager.getClientSession(user.id)

        whenever(client.reserveOrderId()).thenReturn(brokerOrderId)

        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Buy(
                amount = 10
            ),
            atPrice = 100.0,
            createdAt = Instant.now()
        )

        // Act

        brokerService.submitOrderForUser(user.id, order)

        orderHandler.handle(
            orderEvent = OrderEvent.Submitted(user.id, brokerOrderId)
        )

        // First partial execution: 4 shares at 100

        orderHandler.handle(
            OrderEvent.Execution(
                userId = user.id,
                orderId = brokerOrderId,
                executionId = "BUY-1",
                filledQuantity = 4,
                cumulativeQuantity = 4,
                fillPrice = 100.0,
                averageFillPrice = 100.0
            )
        )

        // Assert first execution

        val partiallyUpdatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()

        val partiallyFilledOrder = ibkrOrderRepository
            .getByIbkrOrderId(user.id, brokerOrderId).getOrThrow()

        assertEquals(19600.0, partiallyUpdatedTrader.availableCapital)
        assertEquals(4, partiallyUpdatedTrader.holdings.size)

        assertEquals("4", partiallyFilledOrder.filledQuantity)
        assertEquals(InteractiveBrokersOrder.Status.SUBMITTED, partiallyFilledOrder.status)


        // Second execution: 6 shares at 120

        orderHandler.handle(
            OrderEvent.Execution(
                userId = user.id,
                orderId = brokerOrderId,
                executionId = "BUY-2",
                filledQuantity = 6,
                cumulativeQuantity = 10,
                fillPrice = 120.0,
                averageFillPrice = 112.0
            )
        )

        // Assert final execution

        val updatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()

        val filledOrder = ibkrOrderRepository
            .getByIbkrOrderId(user.id, brokerOrderId).getOrThrow()

        assertEquals(18880.0, updatedTrader.availableCapital)
        assertEquals(5, updatedTrader.holdings.size)

        assertEquals("10", filledOrder.filledQuantity)
        assertEquals(112.0, filledOrder.averageFillPrice)
        assertEquals(InteractiveBrokersOrder.Status.FILLED, filledOrder.status)

        // Verify

        verify(client).placeOrder(
            eq(brokerOrderId),
            any(),
            argThat {
                action().toString() == "BUY" &&
                        totalQuantity().toString().toDouble() == 10.0
            }
        )
    }

    @Test
    fun `sell order should update holdings and capital after each partial fill`() {
        // Arrange

        val client = sessionManager.getClientSession(user.id)

        whenever(client.reserveOrderId()).thenReturn(brokerOrderId)

        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Sell(
                sellHoldings = setOf(
                    SellSecurityHolding(
                        securityHoldingId = holding1Id,
                        sellAmount = 5,
                        fillAmount = 0
                    )
                )
            ),
            atPrice = 100.0,
            createdAt = Instant.now()
        )

        // Act

        brokerService.submitOrderForUser(user.id, order)

        orderHandler.handle(
            OrderEvent.Submitted(user.id, brokerOrderId)
        )

        // First partial execution: 2 shares at 100

        orderHandler.handle(
            OrderEvent.Execution(
                userId = user.id,
                orderId = brokerOrderId,
                executionId = "SELL-1",
                filledQuantity = 2,
                cumulativeQuantity = 2,
                fillPrice = 100.0,
                averageFillPrice = 100.0
            )
        )

        // Assert first execution

        val partiallyUpdatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()

        val partiallyFilledOrder = ibkrOrderRepository
            .getByIbkrOrderId(user.id, brokerOrderId).getOrThrow()

        assertEquals(20200.0, partiallyUpdatedTrader.availableCapital)
        assertEquals(3, partiallyUpdatedTrader.holdings.size)

        assertEquals(
            3,
            partiallyUpdatedTrader.holdings
                .first { it.id == holding1Id }.amount
        )

        assertEquals("2", partiallyFilledOrder.filledQuantity)
        assertEquals(InteractiveBrokersOrder.Status.SUBMITTED, partiallyFilledOrder.status)

        // Second execution: 3 shares at 120

        orderHandler.handle(
            OrderEvent.Execution(
                userId = user.id,
                orderId = brokerOrderId,
                executionId = "SELL-2",
                filledQuantity = 3,
                cumulativeQuantity = 5,
                fillPrice = 120.0,
                averageFillPrice = 112.0
            )
        )

        // Assert final execution

        val updatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()

        val filledOrder = ibkrOrderRepository
            .getByIbkrOrderId(user.id, brokerOrderId).getOrThrow()

        assertEquals(20560.0, updatedTrader.availableCapital)
        assertEquals(2, updatedTrader.holdings.size)

        assertEquals(
            false,
            updatedTrader.holdings.any { it.id == holding1Id }
        )

        assertEquals("5", filledOrder.filledQuantity)
        assertEquals(112.0, filledOrder.averageFillPrice)
        assertEquals(InteractiveBrokersOrder.Status.FILLED, filledOrder.status)
    }
}