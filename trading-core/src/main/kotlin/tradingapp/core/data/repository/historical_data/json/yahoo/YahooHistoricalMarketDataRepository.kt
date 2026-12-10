package tradingapp.core.data.repository.historical_data.json.yahoo

import kotlinx.coroutines.*
import tradingapp.core.data.repository.historical_data.HistoricalMarketDataProvider
import tradingapp.core.data.repository.loadFromFile
import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.io.File
import kotlin.time.Instant

internal object YahooHistoricalMarketDataRepository : HistoricalMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val s_RootDir = run {
        val externalPath = System.getenv("YAHOO_HISTORICAL_DATA_PATH")

        val directory = if (!externalPath.isNullOrBlank()) {
            File(externalPath)
        } else {
            val resource = javaClass.getResource("/backtest/yahoo/us")
                ?: error("Yahoo historical data directory not found")

            File(resource.toURI())
        }

        require(directory.isDirectory) {
            "Invalid historical data directory: ${directory.absolutePath}"
        }

        directory
    }

    // TODO : Better than previous one, but i believe this can still be better.
    private val s_SecurityToFileMap: Map<SecurityIdentifier, File> by lazy {
        runBlocking { coroutineScope {
            val files = s_RootDir
                .walkTopDown()
                .filter { it.isFile }
                .toList()

            files.map { file ->
                async(Dispatchers.IO) {
                    val dto = loadFromFile<YahooMarketDataDto>(file).toHistoricalMarketDataDto()
                    val sec = SecurityIdentifier(dto.meta.isin, dto.meta.tickerSymbol, dto.meta.currency)
                    sec to file
                }
            }.awaitAll().toMap()
        }}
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