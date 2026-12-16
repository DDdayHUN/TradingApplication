package tradingapp.core.application.service.infrastructure.ibkr.broker

import tradingapp.core.application.service.user.User
import java.util.*

data class IbkrPortfolioAccountSummary(
    val availableCapital: Double? = null,
    val netLiquidation: Double? = null,
    val dailyPnL: Double? = null,
    val realizedPnL: Double? = null,
    val unrealizedPnL: Double? = null
)

// TODO [v1.0] : Do this better, too much null stuff.
fun IbkrPortfolioAccountSummary.toDomain(): User.AccountSummary {
    return User.AccountSummary(
        availableCapital = availableCapital,
        netLiquidation = netLiquidation,
        dailyPnL = dailyPnL,
        realizedPnL = realizedPnL,
        unrealizedPnL = unrealizedPnL
    )
}

data class InteractiveBrokersUser(
    val userId: UUID,
    val accountId: String
)