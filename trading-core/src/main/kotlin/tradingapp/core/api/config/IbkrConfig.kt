package tradingapp.core.api.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Configuration

@ConfigurationProperties(prefix = "ibkr")
data class IbkrConfig(
    val host: String,
    val paperPort: Int = 4002,
    val livePort: Int = 4001
){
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
class IbkrConfiguration