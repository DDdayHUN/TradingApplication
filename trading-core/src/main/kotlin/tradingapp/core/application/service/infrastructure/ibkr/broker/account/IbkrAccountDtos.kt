package tradingapp.core.application.service.infrastructure.ibkr.broker.account

import tradingapp.core.application.service.user.User
import java.util.*

data class IbkrPortfolioAccountSummary(
    val availableCapital: Double?,
    val netLiquidation: Double?,
    val dailyPnL: Double?,
    val realizedPnL: Double?,
    val unrealizedPnL: Double?
)

// TODO [v1.0] : Do this better, too much null stuff.
fun IbkrPortfolioAccountSummary.toDomain(): User.AccountSummary {
    return User.AccountSummary(
        availableCapital = availableCapital!!,
        netLiquidation = netLiquidation!!,
        dailyPnL = dailyPnL!!,
        realizedPnL = realizedPnL!!,
        unrealizedPnL = unrealizedPnL!!
    )
}

data class InteractiveBrokersUser(
    val userId: UUID,
    val accountId: String
)