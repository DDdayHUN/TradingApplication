package tradingapp.core.application.service.infrastructure.broker

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Import
import tradingapp.core.application.config.InteractiveBrokersGatewayConfiguration
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.trader.TraderService
import tradingapp.core.config.MockTradingDatabase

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