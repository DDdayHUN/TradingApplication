package tradingapp.core.data.repository.historical_data

import tradingapp.core.data.repository.historical_data.json.yahoo.YahooHistoricalMarketDataRepository
import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityIdentifier
import kotlin.time.Instant

interface HistoricalMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    /**
     * Loads historical data from files based on the given parameters for backtesting algorithms.
     *
     * @param securityIdentifier the identifier of the security.
     * @param from the start date from which we want to include historical data (inclusive).
     * @param to the end date from which we don't want to include historical data (inclusive).
     * @return the list of historical data entries sorted by date.
     */
    fun getBySecurityIdentifier(securityIdentifier: SecurityIdentifier, from: Instant = Instant.DISTANT_PAST, to: Instant = Instant.DISTANT_FUTURE): Result<List<SecurityHistory>>

    //===========================================================//
    /**
     * Extracts all available security identifiers from historical market data.
     *
     * This function loads all persisted historical market data from the repository and maps each entry
     * to a [SecurityIdentifier] using its metadata.
     *
     * @return a list of security identifiers derived from all stored market data entries.
     */
    fun getAllSecurityIdentifiers(): Result<List<SecurityIdentifier>>

    //===========================================================//
    //===========================================================//
    // Object - No override is needed after this line

    companion object {
        //===========================================================//
        //===========================================================//
        // Public Method(s)

        fun get(type: Type): HistoricalMarketDataProvider {
            return when (type) {
                is Type.YahooHistoricalMarketDataRepository -> {
                    YahooHistoricalMarketDataRepository
                }
            }
        }
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    sealed interface Type {
        data object YahooHistoricalMarketDataRepository : Type

        // NOTE : Will be phased out/or reworked in later iterations, current implementation is faulty.
        //data object IbkrHistoricalMarketDataRepository : Type
    }
}