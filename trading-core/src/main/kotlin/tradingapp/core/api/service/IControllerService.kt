package tradingapp.core.api.service

import tradingapp.core.application.service.user.User
import tradingapp.core.domain.Portfolio
import tradingapp.core.domain.trader.Trader
import java.util.*

interface IControllerService {
    fun getUser(userId: UUID): User
    fun getPortfolio(userId: UUID): Portfolio
    fun getAllTraders(userId: UUID): List<Trader>
    fun getTrader(userId: UUID, traderId: UUID): Trader
}