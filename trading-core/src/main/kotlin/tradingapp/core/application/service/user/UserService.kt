package tradingapp.core.application.service.user

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.UserEntity

@Service
class UserService(
    private val userRepository: IUserRepository
): IUserService {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional(readOnly = true)
    override fun getAllUser(): List<UserEntity> {
        return userRepository.getAll().getOrThrow()
    }
}