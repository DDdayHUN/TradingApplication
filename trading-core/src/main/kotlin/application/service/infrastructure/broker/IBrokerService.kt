package application.service.infrastructure.broker

import application.service.user.User
import domain.trader.TradingOrder
import java.util.UUID

interface IBrokerService {
    fun submitOrderForUser(userId: UUID, order: TradingOrder)
    fun getAllOrderForUser(userId: UUID): List<TradingOrder>
    fun getAccountSummary(userId: UUID): User.AccountSummary
}