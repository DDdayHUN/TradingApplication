package tradingapp.core.application.service.infrastructure

import tradingapp.core.application.service.user.User
import java.util.*

interface IBrokerService : IMarketDataProvider, IOrderHandlerService {
    fun getAccountSummary(userId: UUID): User.AccountSummary
    fun isActive(): Boolean
}