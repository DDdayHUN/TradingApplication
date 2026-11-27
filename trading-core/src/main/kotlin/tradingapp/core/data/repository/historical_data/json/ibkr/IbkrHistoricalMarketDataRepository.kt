package tradingapp.core.data.repository.historical_data.json.ibkr

import tradingapp.core.data.repository.historical_data.HistoricalMarketDataProvider
import tradingapp.core.data.repository.loadFromFile
import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.io.File
import kotlin.time.Instant

@Deprecated(
    message = "Will be phased out/or reworked in later iterations, current implementation is faulty.",
    level = DeprecationLevel.ERROR
)
internal object IbkrHistoricalMarketDataRepository : HistoricalMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val s_RootDir = run {
        val resource = javaClass.getResource("/backtest/ibkr/")
            ?: error("Resource directory '/backtest/ibkr/' not found")

        File(resource.toURI())
    }

    // TODO : Better than previous one, but i believe this can still be better.
    private val s_SecurityToFileMap: Map<SecurityIdentifier, File> by lazy {
        s_RootDir
            .walkTopDown()
            .filter { it.isFile }
            .associateBy { file ->
                val dto = loadFromFile<IbkrMarketDataDto>(file).toHistoricalMarketDataDto()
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
            val data = loadFromFile<IbkrMarketDataDto>(targetFile).toHistoricalMarketDataDto()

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