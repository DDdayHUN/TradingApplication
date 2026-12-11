package tradingapp.core.application.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@ConfigurationProperties(prefix = "ibkr-gateway")
data class InteractiveBrokersGatewayConfig(
    val host: String,
    val paperPort: Int,
    val livePort: Int
) {
    fun resolvePort(port: Int): Int {
        return when (port) {
            4001 -> livePort
            4002 -> paperPort
            else -> throw IllegalArgumentException(
                "Unsupported IBKR port: $port"
            )
        }
    }
}

@Configuration
class InteractiveBrokersGatewayConfiguration