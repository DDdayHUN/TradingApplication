package tradingapp.core.api.service.broker

import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
import tradingapp.core.application.service.user.User
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IApiBrokerService {
    fun isActive(): Boolean
    fun getOrders(userId: UUID): List<InteractiveBrokersOrder>
    fun getAccountSummary(userId: UUID): User.AccountSummary
}