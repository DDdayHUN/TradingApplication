package tradingapp.core.api.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import tradingapp.core.domain.adapter.InstantAdapter
import tradingapp.core.domain.adapter.TradingAlgorithmAdapter

@Configuration
class GsonConfig {

    @Bean
    fun gson(): Gson {
        return GsonBuilder()
            .registerTypeAdapter(
                TradingAlgorithmAdapter::class.java,
                TradingAlgorithmAdapter()
            )
            .registerTypeAdapter(
                InstantAdapter::class.java,
                InstantAdapter()
            )
        .create()
    }
}