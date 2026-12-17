package tradingapp.core.application.service.infrastructure

import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IOrderHandlerService {
    fun submitOrderForUser(userId: UUID, order: TradingOrder)
    fun getAllOrderForUser(userId: UUID): List<TradingOrder>
}