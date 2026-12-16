package tradingapp.core.application.service.user

import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Import
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import tradingapp.core.config.MockTradingDatabase
import tradingapp.core.data.repository.user.IUserRepository
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@Import(UserService::class)
class UserServiceTest: MockTradingDatabase() {
    @Autowired
    private lateinit var userService: IUserService
    @MockitoSpyBean
    private lateinit var userRepository: IUserRepository

    @Test
    fun `getAllUser should return all userEntity`(){
        //Arrange
        val userId =  UUID.fromString("aa7f8d07-ad09-409c-806d-64c765689c24")

        //Act
        val result = userService.getAllUser()

        //Assert
        assertEquals(1, result.size)
        assertEquals(userId, result.first().id)
    }

    @Test
    fun `getAllUser should return empty list when no users exist`(){
        //Arrange
        whenever(userRepository.getAll()).thenReturn(Result.success(emptyList()))

        //Act
        val result = userService.getAllUser()

        //Assert
        assertEquals(0, result.size)
    }

    @Test
    fun `getAllUser should throw when repository fails`(){
        //Arrange
        val exception = IllegalStateException("Database error")

        whenever(userRepository.getAll()).thenReturn(Result.failure(exception))

        //Act & Assert
        val result = assertFailsWith<IllegalStateException> {
            userService.getAllUser()
        }

        assertEquals("Database error", result.message)
        assertEquals(exception, result)
    }
}