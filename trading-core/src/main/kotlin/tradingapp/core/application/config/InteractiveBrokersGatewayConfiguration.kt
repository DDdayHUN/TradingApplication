package tradingapp.core.application.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@ConfigurationProperties(prefix = "ibkr-gateway")
data class InteractiveBrokersGatewayConfiguration(
    val host: String,
    val port: Int
)

@Configuration
class InteractiveBrokersGatewayConfigurationShadow