package tradingapp.core.application.service.user

import tradingapp.core.data.repository.user.sql.UserEntity

interface IUserService {
    // TODO [v2.0]: "This must be replaced in future releases, cuz this doesn't support large amounts of users"
    fun getAllUser(): List<UserEntity>
}