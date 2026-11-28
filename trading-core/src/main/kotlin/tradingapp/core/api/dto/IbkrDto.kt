package tradingapp.core.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import tradingapp.core.application.service.user.User

//===========================================================//
//===========================================================//
// Request(s)

data class ConnectIbkrRequest(
    @field:Min(value = 4001, message = "Port must be 4001 (Live) or 4002 (Paper)")
    @field:Max(value = 4002, message = "Port must be 4001 (Live) or 4002 (Paper)")
    val port: Int
)

//===========================================================//
//===========================================================//
// Response(s)

data class IbkrStatisticsResponse(
    val ibkrAvailableFunds: Double,
    val ibkrNetLiquidation: Double,
    val dailyPnL: Double,
    val realizedPnL: Double,
    val unrealizedPnL: Double,
)

//===========================================================//

fun User.AccountSummary.toResponse(): IbkrStatisticsResponse {
    return IbkrStatisticsResponse(
        ibkrAvailableFunds = this.availableCapital,
        ibkrNetLiquidation = this.netLiquidation,
        dailyPnL = this.dailyPnL,
        realizedPnL = this.realizedPnL,
        unrealizedPnL = this.unrealizedPnL
    )
}