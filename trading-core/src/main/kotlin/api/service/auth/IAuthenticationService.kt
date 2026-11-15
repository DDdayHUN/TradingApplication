package api.service.auth

import java.util.UUID

interface IAuthenticationService {
    fun currentUser(): UUID
    fun createUser(): UUID
}