package tradingapp.core.application.service.trader

import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.domain.trader.Trader
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface ITraderService {
    fun createTrader(portfolioId: UUID, trader: Trader): TraderEntity
    fun updateTrader(trader: Trader): TraderEntity
    fun deleteTrader(traderId: UUID)

    fun executeAllTrader(userId: UUID): List<TradingOrder>
    // TODO [v2.0]: "This must be replaced in future releases, cuz this doesn't support large amounts of users"
    fun executeAllTrader(): List<TradingOrder>
    fun forceSellAllHolding(userId: UUID, traderId: UUID): TradingOrder
    fun forceSellAllHolding(userId: UUID): List<TradingOrder>
}