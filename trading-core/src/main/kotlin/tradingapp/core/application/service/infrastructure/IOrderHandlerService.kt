package tradingapp.core.application.service.infrastructure

import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

interface IOrderHandlerService {
    fun submitOrderForUser(userId: UUID, order: TradingOrder)
    fun getAllOrderForUser(userId: UUID): List<InteractiveBrokersOrder>
}