package tradingapp.core.application.service.infrastructure.broker

import tradingapp.core.application.service.user.User
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IBrokerService {
    fun submitOrderForUser(userId: UUID, order: TradingOrder)
    fun getCurrentPrice(identifier: SecurityIdentifier): Double

    fun getAllOrderForUser(userId: UUID): List<TradingOrder>
    fun getAccountSummary(userId: UUID): User.AccountSummary

    fun isActive(): Boolean
}