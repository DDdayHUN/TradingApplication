package tradingapp.core.application.service.infrastructure.broker.ibkr.account

import java.util.UUID

data class IbkrPortfolioAccountSummary(
    val availableCapital: Double?,
    val netLiquidation: Double?,
    val dailyPnL: Double?,
    val realizedPnL: Double?,
    val unrealizedPnL: Double?
)

data class InteractiveBrokersUser(
    val userId: UUID,
    val accountId: String
)