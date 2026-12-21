package tradingapp.core.application.service.infrastructure

import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IOrderHandlerService {
    fun submitOrders(userId: UUID, orders: List<TradingOrder>)
    fun getAllOrderForUser(userId: UUID): List<TradingOrder>
}