package tradingapp.core.config

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.springframework.stereotype.Repository
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.postgresql.PostgreSQLContainer
import tradingapp.core.api.SpringMain
import tradingapp.core.data.repository.historical_data.HistoricalMarketDataProvider
import javax.sql.DataSource

@ActiveProfiles(value = ["test"])
@DataJpaTest(includeFilters = [ComponentScan.Filter(type = FilterType.ANNOTATION, classes = [Repository::class])])
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = [SpringMain::class])
abstract class MockTradingDatabase {

    @Autowired
    @Suppress("SpringJavaInjectionPointsAutowiringInspection")
    private lateinit var dataSource: DataSource

    companion object {
        private val postgres = PostgreSQLContainer("postgres:17-alpine").apply {
            start()
        }

        // NOTE : We do this to warm up historical files to isin mappings into memory.
        private val NOT_USED = HistoricalMarketDataProvider.get(HistoricalMarketDataProvider.Type.YahooHistoricalMarketDataRepository).getAllSecurityIdentifiers()

        @JvmStatic
        @DynamicPropertySource
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)

            // Fail pool startup and connection acquisition.
            registry.add("spring.datasource.hikari.initialization-fail-timeout") { "3000" }
            registry.add("spring.datasource.hikari.connection-timeout") { "3000" }
        }
    }

    @BeforeEach
    fun setup() {
        ResourceDatabasePopulator(ClassPathResource("database.migration/V1__Init-test.sql")).execute(dataSource)
    }
}