package tradingapp.core.api.dto

import tradingapp.core.application.service.user.User
import tradingapp.core.domain.Portfolio
import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class PortfolioResponse(
    val id: UUID,
    val availableCapital: Double,
    val netLiquidation: Double,
    val traders: List<TraderResponse>
)

//===========================================================//

fun Portfolio.toResponse(): PortfolioResponse {
    return PortfolioResponse(
        id = id,
        availableCapital = availableCapital,
        netLiquidation = netLiquidation,
        traders = traders.map { trader -> trader.toResponse() },
    )
}