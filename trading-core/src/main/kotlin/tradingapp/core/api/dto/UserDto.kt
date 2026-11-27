package tradingapp.core.api.dto

import tradingapp.core.application.service.user.User
import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class UserResponse (
    val id: UUID,
    val userName: String
)

//===========================================================//

fun User.toResponse(): UserResponse {
    return UserResponse(
        id = id,
        userName = userName
    )
}