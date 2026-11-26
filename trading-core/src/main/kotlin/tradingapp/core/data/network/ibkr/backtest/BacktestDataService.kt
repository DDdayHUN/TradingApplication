package tradingapp.core.data.network.ibkr.backtest

import org.springframework.stereotype.Service
import tradingapp.core.application.service.infrastructure.broker.ibkr.InteractiveBrokersService
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.util.*
import kotlin.time.Instant

@Service
class BacktestDataService(
    private val brokerService: InteractiveBrokersService,
    private val fileWriter: BacktestFileWriter,
) {

    suspend fun download(userId: UUID, securityIdentifier: SecurityIdentifier, from: Instant, to: Instant){
        val bars = brokerService.getHistoricalData(
            userId = userId,
            securityIdentifier = securityIdentifier,
            from = from,
            to = to
        )

        val cleanedBars = bars
            .distinctBy { bar -> bar.timestamp }
            .sortedBy { bar -> bar.timestamp}

        fileWriter.save(securityIdentifier.tickerSymbol, cleanedBars)
    }
}