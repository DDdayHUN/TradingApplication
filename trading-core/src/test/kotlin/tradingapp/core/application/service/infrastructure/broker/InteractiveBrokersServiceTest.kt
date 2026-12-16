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
    //TODO [v1.0] Implement brokerService tests
}