package tradingapp.core.api.dto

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
    val traders: List<TraderResponse>
)

//===========================================================//

fun Portfolio.toResponse(ibkrAvailableFunds: Double, ibkrNetLiquidation: Double): PortfolioResponse {
    return PortfolioResponse(
        id = id,
        availableCapital = availableCapital,
        netLiquidation = netLiquidation,
        traders = traders.map { trader -> trader.toResponse() },
        ibkrAvailableFunds = ibkrAvailableFunds,
        ibkrNetLiquidation = ibkrNetLiquidation
    )
}