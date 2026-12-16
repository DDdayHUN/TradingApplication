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

data class IbkrAccountSummaryResponse(
    val availableFunds: Double?,
    val netLiquidation: Double?,
    val dailyPnL: Double?,
    val realizedPnL: Double?,
    val unrealizedPnL: Double?,
)

//===========================================================//

fun User.AccountSummary.toResponse(): IbkrAccountSummaryResponse {
    return IbkrAccountSummaryResponse(
        availableFunds = this.availableCapital,
        netLiquidation = this.netLiquidation,
        dailyPnL = this.dailyPnL,
        realizedPnL = this.realizedPnL,
        unrealizedPnL = this.unrealizedPnL
    )
}