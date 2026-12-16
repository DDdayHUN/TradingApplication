package tradingapp.core.application.service.user

import tradingapp.core.domain.Portfolio
import java.util.*

data class User(
    val id: UUID,
    val userName: String,
    val portfolio: Portfolio
) {
    data class AccountSummary(
        val availableCapital: Double?,
        val netLiquidation: Double?,
        val dailyPnL: Double?,
        val realizedPnL: Double?,
        val unrealizedPnL: Double?,
    )
}