package api.service

import application.service.user.User
import domain.Portfolio
import domain.trader.Trader
import java.util.UUID

interface IControllerService {
    fun getUser(userId: UUID): User
    fun getPortfolio(userId: UUID): Portfolio
    fun getAllTraders(userId: UUID): List<Trader>
    fun getTrader(userId: UUID, traderId: UUID): Trader
}