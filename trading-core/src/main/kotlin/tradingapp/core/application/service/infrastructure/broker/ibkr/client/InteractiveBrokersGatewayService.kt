package tradingapp.core.application.service.infrastructure.broker.ibkr.client

import jakarta.transaction.Transactional
import org.springframework.stereotype.Service
import tradingapp.core.application.config.InteractiveBrokersGatewayConfiguration
import tradingapp.core.application.service.infrastructure.broker.IBrokerService
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.application.service.user.User
import tradingapp.core.domain.trader.TradingOrder
import java.util.*

@Service
class InteractiveBrokersGatewayService : IBrokerService {
    //===========================================================//
    //===========================================================//
    // Public Field(s)

    final val host: String
    final val port: Int

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_OrderHandlerService: InteractiveBrokersOrderHandlerService
    private val ibkrOrderHandlerClient: InteractiveBrokersOrderHandlerClient
    private val ibkrAccountHandlerClient: InteractiveBrokersAccountHandlerClient

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    override fun submitOrderForUser(userId: UUID, order: TradingOrder) {
        m_OrderHandlerService.submitOrderForUser()
    }

    //===========================================================//

    override fun getAllOrderForUser(userId: UUID): List<TradingOrder> {
        TODO("Not yet implemented")
    }

    //===========================================================//

    override fun getAccountSummary(userId: UUID): User.AccountSummary {
        TODO("Not yet implemented")
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(orderHandlerService: InteractiveBrokersOrderHandlerService, ibkrGatewayConfig: InteractiveBrokersGatewayConfiguration) {
        m_OrderHandlerService = orderHandlerService
        this.host = ibkrGatewayConfig.host
        this.port = ibkrGatewayConfig.port

        ibkrOrderHandlerClient = InteractiveBrokersOrderHandlerClient(0, this, m_OrderHandlerService)
        ibkrAccountHandlerClient = InteractiveBrokersAccountHandlerClient(1, this)
    }
}