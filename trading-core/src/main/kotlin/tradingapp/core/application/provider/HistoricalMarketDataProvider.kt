package tradingapp.core.application.provider

import org.springframework.stereotype.Component
import tradingapp.core.data.repository.historical_data.IHistoricalMarketDataProvider
import tradingapp.core.data.repository.historical_data.json.ibkr.IbkrHistoricalMarketDataRepository
import tradingapp.core.data.repository.historical_data.json.yahoo.YahooHistoricalMarketDataRepository

@Component
object HistoricalMarketDataProvider {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun get(type: Type): IHistoricalMarketDataProvider {
        return when (type) {
            is Type.YahooHistoricalMarketDataRepository -> {
                YahooHistoricalMarketDataRepository
            }
            is Type.IbkrHistoricalMarketDataRepository -> {
                IbkrHistoricalMarketDataRepository
            }
        }
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    sealed interface Type {
        data object YahooHistoricalMarketDataRepository : Type
        data object IbkrHistoricalMarketDataRepository : Type
    }
}