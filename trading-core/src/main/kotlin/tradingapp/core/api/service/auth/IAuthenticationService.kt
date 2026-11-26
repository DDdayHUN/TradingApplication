package tradingapp.core.api.service.auth

import java.util.*

interface IAuthenticationService {
    fun currentUser(): UUID
    fun createUser(): UUID
}