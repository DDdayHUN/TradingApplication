package tradingapp.core.data.repository.historical_data.json.yahoo

import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import tradingapp.core.data.repository.historical_data.IHistoricalMarketDataProvider
import tradingapp.core.data.repository.loadFromFile
import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.io.File
import kotlin.time.Instant

@Component
@Qualifier("yahoo")
internal object YahooHistoricalMarketDataRepository : IHistoricalMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val s_RootDir = run {
        val resource = javaClass.getResource("/backtest/yahoo/us")
            ?: error("Resource directory '/backtest/yahoo/' not found")

        File(resource.toURI())
    }

    // TODO : Better than previous one, but i believe this can still be better.
    private val s_SecurityToFileMap: Map<SecurityIdentifier, File> by lazy {
        s_RootDir
            .walkTopDown()
            .filter { it.isFile }
            .associateBy { file ->
                val dto = loadFromFile<YahooMarketDataDto>(file).toHistoricalMarketDataDto()
                SecurityIdentifier(dto.meta.isin, dto.meta.tickerSymbol, dto.meta.currency)
            }
    }

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun getBySecurityIdentifier(
        securityIdentifier: SecurityIdentifier,
        from: Instant,
        to: Instant
    ): Result<List<SecurityHistory>> {
        return runCatching {
            val targetFile = s_SecurityToFileMap[securityIdentifier] ?: throw IllegalArgumentException("There is no file with the given identifier")
            val data = loadFromFile<YahooMarketDataDto>(targetFile).toHistoricalMarketDataDto()

            data.history
                .filter { it.date in from..to }
                .sortedBy { it.date }
                .map { SecurityHistory(it.price, it.date) }
                .toList()
        }
    }

    //===========================================================//

    override fun getAllSecurityIdentifiers(): Result<List<SecurityIdentifier>> {
        return runCatching {
            s_SecurityToFileMap.keys.toList()
        }
    }
}