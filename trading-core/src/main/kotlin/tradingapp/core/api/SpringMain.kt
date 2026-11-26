package tradingapp.core.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.annotation.EnableScheduling

@EntityScan("tradingapp.core")
@EnableJpaRepositories("tradingapp.core.data")
@SpringBootApplication(
    scanBasePackages = [
        "tradingapp.core.api",
        "tradingapp.core.application",
        "tradingapp.core.data"
    ]
)
@EnableAsync
@EnableScheduling
@ConfigurationPropertiesScan(
    basePackages = [
        "tradingapp.core.api",
        "tradingapp.core.application",
        "tradingapp.core.data"
    ]
)
class SpringMain

fun main(args: Array<String>) {
    runApplication<SpringMain>(*args)
}