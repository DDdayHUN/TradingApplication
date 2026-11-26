package tradingapp.core.application.provider

import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Component
import tradingapp.core.data.network.IMarketDataProvider
import tradingapp.core.data.network.finnhub.FinnhubMarketDataProvider
import tradingapp.core.data.network.ibkr.IbkrMarketDataProvider

@Component
class MarketDataProvider(
    private val finnhubProvider: ObjectProvider<FinnhubMarketDataProvider>,
    private val ibkrProvider: ObjectProvider<IbkrMarketDataProvider>
) {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun get(type: Type): IMarketDataProvider {
        return when (type) {
            Type.Finnhub -> finnhubProvider.getObject()
            Type.Ibkr -> ibkrProvider.getObject()
        }
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    sealed interface Type {
        data object Finnhub: Type
        data object Ibkr: Type
    }
}