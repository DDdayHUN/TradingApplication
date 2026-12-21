package tradingapp.core.application.pipeline

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.mockito.Mockito.mockConstruction
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Import
import org.springframework.test.context.bean.override.mockito.MockitoBean
import tradingapp.core.application.config.InteractiveBrokersGatewayConfiguration
import tradingapp.core.application.service.infrastructure.IBrokerService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersUser
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersAccountHandlerClient
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrderHandlerClient
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrderHandlerService.OrderEvent
import tradingapp.core.application.service.trader.TraderService
import tradingapp.core.application.service.user.User
import tradingapp.core.config.MockTradingDatabase
import tradingapp.core.data.infrastructure.ibkr.sql.order.IInteractiveBrokersOrderRepository
import tradingapp.core.data.infrastructure.ibkr.sql.user.IInteractiveBrokersUserRepository
import tradingapp.core.data.infrastructure.ibkr.sql.user.toDomain
import tradingapp.core.data.repository.trader.ITraderRepository
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toDomain
import tradingapp.core.domain.trader.SellSecurityHolding
import tradingapp.core.domain.trader.Trader
import tradingapp.core.domain.trader.TradingOrder
import java.time.Instant
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@Import(value = [
    InteractiveBrokersGatewayService::class,
    InteractiveBrokersOrderHandlerService::class,
    TraderService::class
])
class PipelineTest : MockTradingDatabase() {

    @MockitoBean(name = "ibkr")
    private lateinit var contextBroker: InteractiveBrokersGatewayService

    @MockitoBean
    private lateinit var gatewayConfiguration: InteractiveBrokersGatewayConfiguration

    @Autowired
    private lateinit var applicationContext: ApplicationContext

    @Autowired
    private lateinit var orderHandler: InteractiveBrokersOrderHandlerService

    @Autowired
    private lateinit var traderRepository: ITraderRepository

    @Autowired
    private lateinit var userRepository: IUserRepository

    @Autowired
    private lateinit var ibkrUserRepository: IInteractiveBrokersUserRepository

    @Autowired
    private lateinit var ibkrOrderRepository: IInteractiveBrokersOrderRepository

    private val holding1Id = UUID.fromString("5c320de3-4821-4cce-93d2-31f24b1184bc")
    private val brokerOrderId = 100

    private lateinit var brokerService: IBrokerService
    private lateinit var orderClient: InteractiveBrokersOrderHandlerClient
    private lateinit var user: User
    private lateinit var ibkrUser: InteractiveBrokersUser
    private lateinit var trader: Trader

    @BeforeEach
    fun init() {
        user = userRepository.getAll().getOrThrow().first().toDomain()
        ibkrUser = ibkrUserRepository.getById(user.id).getOrThrow().toDomain()
        trader = user.portfolio.traders.first()

        mockConstruction(InteractiveBrokersOrderHandlerClient::class.java) { client, _ ->
            runBlocking {
                whenever(client.isActive()).thenReturn(true)
                whenever(client.reserveOrderId()).thenReturn(brokerOrderId)
            }
        }.use { orderClients ->
            mockConstruction(InteractiveBrokersAccountHandlerClient::class.java) { client, _ ->
                runBlocking {
                    whenever(client.isActive()).thenReturn(true)
                }
            }.use {
                val serviceType: Class<out IBrokerService> =
                    InteractiveBrokersGatewayService::class.java

                brokerService = applicationContext.autowireCapableBeanFactory
                    .createBean(serviceType)

                orderClient = orderClients.constructed().single()
            }
        }
    }

    @Test
    fun `buy order should update holdings and capital after each fill`() {
        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Buy(amount = 10),
            signalPrice = 100.0,
            createdAt = Instant.now(),
        )

        brokerService.submitOrders(user.id, listOf(order))

        runBlocking {
            verify(orderClient).submitOrder(eq(ibkrUser), argThat {
                this.brokerOrderId == this@PipelineTest.brokerOrderId &&
                        tradingOrder.signal == order.signal
            })
        }

        orderHandler.handle(OrderEvent.Submitted(brokerOrderId))
        orderHandler.handle(
            OrderEvent.Execution(
                orderId = brokerOrderId,
                executionId = "BUY-1",
                filledQuantity = 4,
                cumulativeQuantity = 4,
                fillPrice = 100.0,
                averageFillPrice = 100.0,
            )
        )

        val partiallyUpdatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()
        val partiallyFilledOrder = ibkrOrderRepository
            .getByIbkrOrderId(brokerOrderId).getOrThrow()

        assertEquals(19_600.0, partiallyUpdatedTrader.availableCapital)
        assertEquals(4, partiallyUpdatedTrader.holdings.size)
        assertEquals("4", partiallyFilledOrder.filledQuantity)
        assertEquals(InteractiveBrokersOrder.Status.SUBMITTED, partiallyFilledOrder.status)

        orderHandler.handle(
            OrderEvent.Execution(
                orderId = brokerOrderId,
                executionId = "BUY-2",
                filledQuantity = 6,
                cumulativeQuantity = 10,
                fillPrice = 120.0,
                averageFillPrice = 112.0,
            )
        )

        val updatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()
        val filledOrder = ibkrOrderRepository
            .getByIbkrOrderId(brokerOrderId).getOrThrow()

        assertEquals(18_880.0, updatedTrader.availableCapital)
        assertEquals(5, updatedTrader.holdings.size)
        assertEquals("10", filledOrder.filledQuantity)
        assertEquals(112.0, filledOrder.averageFillPrice)
        assertEquals(InteractiveBrokersOrder.Status.FILLED, filledOrder.status)
    }

    @Test
    fun `sell order should update holdings and capital after each partial fill`() {
        val order = TradingOrder(
            traderId = trader.id,
            securityIdentifier = trader.securityIdentifier,
            signal = TradingOrder.Signal.Sell(
                sellHoldings = setOf(
                    SellSecurityHolding(
                        securityHoldingId = holding1Id,
                        sellAmount = 5,
                        fillAmount = 0,
                    )
                ),
            ),
            signalPrice = 100.0,
            createdAt = Instant.now(),
        )

        brokerService.submitOrders(user.id, listOf(order))

        orderHandler.handle(OrderEvent.Submitted(brokerOrderId))
        orderHandler.handle(
            OrderEvent.Execution(
                orderId = brokerOrderId,
                executionId = "SELL-1",
                filledQuantity = 2,
                cumulativeQuantity = 2,
                fillPrice = 100.0,
                averageFillPrice = 100.0,
            )
        )

        val partiallyUpdatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()
        val partiallyFilledOrder = ibkrOrderRepository
            .getByIbkrOrderId(brokerOrderId).getOrThrow()

        assertEquals(20_200.0, partiallyUpdatedTrader.availableCapital)
        assertEquals(3, partiallyUpdatedTrader.holdings.size)
        assertEquals(
            3,
            partiallyUpdatedTrader.holdings.first { it.id == holding1Id }.amount,
        )
        assertEquals("2", partiallyFilledOrder.filledQuantity)
        assertEquals(InteractiveBrokersOrder.Status.SUBMITTED, partiallyFilledOrder.status)

        orderHandler.handle(
            OrderEvent.Execution(
                orderId = brokerOrderId,
                executionId = "SELL-2",
                filledQuantity = 3,
                cumulativeQuantity = 5,
                fillPrice = 120.0,
                averageFillPrice = 112.0,
            )
        )

        val updatedTrader = traderRepository
            .getById(trader.id).getOrThrow().toDomain()
        val filledOrder = ibkrOrderRepository
            .getByIbkrOrderId(brokerOrderId).getOrThrow()

        assertEquals(20_560.0, updatedTrader.availableCapital)
        assertEquals(2, updatedTrader.holdings.size)
        assertFalse(updatedTrader.holdings.any { it.id == holding1Id })
        assertEquals("5", filledOrder.filledQuantity)
        assertEquals(112.0, filledOrder.averageFillPrice)
        assertEquals(InteractiveBrokersOrder.Status.FILLED, filledOrder.status)
    }
}