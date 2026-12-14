package tradingapp.core.application.service.infrastructure.broker.ibkr

import java.util.*

data class InteractiveBrokersUser(
    val userId: UUID,
    val accountId: String
)