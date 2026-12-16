package tradingapp.core.api.service.broker

import tradingapp.core.application.service.user.User
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IApiBrokerService {
    fun isActive(): Boolean
    fun getOrders(userId: UUID): List<TradingOrder>
    fun getAccountSummary(userId: UUID): User.AccountSummary
}