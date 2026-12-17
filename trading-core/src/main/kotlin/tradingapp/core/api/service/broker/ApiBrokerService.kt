package tradingapp.core.api.service.broker

import org.springframework.stereotype.Service
import tradingapp.core.application.service.infrastructure.IBrokerService
import tradingapp.core.application.service.infrastructure.ibkr.broker.client.InteractiveBrokersOrder
import tradingapp.core.application.service.user.User
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

@Service
class ApiBrokerService(
    private val brokerService: IBrokerService
) : IApiBrokerService {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun isActive(): Boolean {
        return brokerService.isActive()
    }

    //===========================================================//

    override fun getOrders(userId: UUID): List<InteractiveBrokersOrder> {
        return brokerService.getAllOrderForUser(userId)
    }

    //===========================================================//

    override fun getAccountSummary(userId: UUID): User.AccountSummary {
        return brokerService.getAccountSummary(userId)
    }
}