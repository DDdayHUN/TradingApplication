package tradingapp.core.application.service.infrastructure.broker.ibkr

import kotlinx.coroutines.CompletableDeferred

data class IbkrPortfolioAccountSummary(
    val availableCapital: Double,
    val netLiquidation: Double,
    val dailyPnL: Double,
    val realizedPnL: Double,
    val unrealizedPnL: Double
)

data class IbkrHistoricalBar(
    val timestamp: String,
    val price: Double
)

data class IbkrHistoricalDataRequest(
    val bars: MutableList<IbkrHistoricalBar> = mutableListOf(),
    val result: CompletableDeferred<List<IbkrHistoricalBar>>
)