package tradingapp.core.config

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.postgresql.PostgreSQLContainer
import tradingapp.core.api.SpringMain
import javax.sql.DataSource

@SpringBootTest(classes = [SpringMain::class])
abstract class MockTradingDatabase {

    @Autowired
    @Suppress("SpringJavaInjectionPointsAutowiringInspection")
    private lateinit var dataSource: DataSource

    companion object {
        val postgres = PostgreSQLContainer("postgres:17-alpine").apply { start() }

        @JvmStatic
        @DynamicPropertySource
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }

    @BeforeEach
    fun setup() {
        ResourceDatabasePopulator(ClassPathResource("database.migration/V1__Init-test.sql")).execute(dataSource)
    }
}