import api.SpringMain
import config.BaseIntegrationTest
import data.repository.user.IUserRepository
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.util.AssertionErrors.assertNotNull
import org.testcontainers.junit.jupiter.Testcontainers
import kotlin.test.assertEquals

@SpringBootTest(classes = [SpringMain::class])
@Testcontainers
class FirstTestToTestDatabaseConnectionTest: BaseIntegrationTest(){
    @Autowired
    private lateinit var userRepository: IUserRepository

    @Test
    fun `Should count user`(){
        val count = userRepository.getAll().getOrThrow().size

        assertEquals(1, count)
    }

    @Test
    fun `Should count portfolio`(){
        val user = userRepository.getAll().getOrThrow().first()
        val portfolio = user.portfolio

        assertNotNull("Portfolio is null",portfolio)
    }

    @Test
    fun `Should count trader`(){
        val user = userRepository.getAll().getOrThrow().first()

        val trader = user.portfolio.traders.size
        assertEquals(1, trader)
    }

    @Test
    fun `Should count security holdings`(){
        val user = userRepository.getAll().getOrThrow().first()
        val holdings = user.portfolio.traders.first().holdings.size

        assertEquals(3, holdings)
    }
}