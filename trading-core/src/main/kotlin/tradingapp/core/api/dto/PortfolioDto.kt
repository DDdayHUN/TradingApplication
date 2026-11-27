package tradingapp.core.api.dto

import tradingapp.core.application.service.user.User
import tradingapp.core.domain.Portfolio
import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class PortfolioResponse(
    val id: UUID,
    val ibkrAvailableFunds: Double,
    val ibkrNetLiquidation: Double,
    val availableCapital: Double,
    val netLiquidation: Double,
    val dailyPnL: Double,
    val realizedPnL: Double,
    val unrealizedPnL: Double,
    val traders: List<TraderResponse>
)

//===========================================================//

fun Portfolio.toResponse(accountSummary: User.AccountSummary): PortfolioResponse {
    return PortfolioResponse(
        id = id,
        availableCapital = availableCapital,
        netLiquidation = netLiquidation,
        traders = traders.map { trader -> trader.toResponse() },
        ibkrAvailableFunds = accountSummary.availableCapital,
        ibkrNetLiquidation = accountSummary.netLiquidation,
        dailyPnL = accountSummary.dailyPnL,
        realizedPnL = accountSummary.realizedPnL,
        unrealizedPnL = accountSummary.unrealizedPnL
    )
}