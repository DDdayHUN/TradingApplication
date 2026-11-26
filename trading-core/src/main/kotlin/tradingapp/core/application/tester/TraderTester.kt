package tradingapp.core.application.tester
/*
import tradingapp.core.SecurityHolding
import data.repository.trader.FakeTraderRepository
import domain.interfaces.ITraderRepository
import tradingapp.core.Trader
import tradingapp.core.IMarketDataProvider
import tradingapp.core.MarketDataProvider

//===========================================================//
/**
 * InteractiveBrokersTest utility for executing a single trading cycle with a trader instance.
 *
 * The tester retrieves the latest market quote. Creates, finalizes and prints a
 * trading order, the trader's state before and after executing said order,
 * and saves the updated trader to the configured repository.
 */
//===========================================================//

class TraderTester {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_TraderRepository: ITraderRepository
    private val m_MarketDataProvider: IMarketDataProvider

    private val m_Trader: Trader

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    suspend fun runTest() {
        println("#================================================#")
        println("# Trader Testing | Algorithm: ${m_Trader.algorithm}")
        println("#================================================#")
        val capitalBeforeOrder = m_Trader.capital
        val holdingsBeforeOrder = m_Trader.holdings

        val quote = m_MarketDataProvider.getQuote(m_Trader.securityIdentifier).getOrThrow()

        val order = m_Trader.createOrder(quote)
        m_Trader.finalizeOrder(order)

        println("Trader: ${m_Trader.securityIdentifier.tickerSymbol}")
        println("UUID: ${m_Trader.id}")
        println("ISIN: ${m_Trader.securityIdentifier.isin}")
        println("Currency: ${m_Trader.securityIdentifier.currency}")
        println("Current price: ${quote.currentPrice}")
        println()

        println("Capital before order: $capitalBeforeOrder")
        println("Capital after order: ${m_Trader.capital}")
        println()

        println("Order: ${order.toReadableText()}")
        println()

        print("Holdings before order:")
        printHoldings(holdingsBeforeOrder)

        print("Holdings after order:")
        printHoldings(m_Trader.holdings)

        println("#================================================#")
        println("# Save Trader: ${m_Trader.id}")
        println("")
        m_TraderRepository.save(m_Trader).getOrThrow()
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun printHoldings(holdings: Set<SecurityHolding>) {
        if (holdings.isEmpty()) {
            print("None")
            println()
            return
        }

        println()
        holdings.forEach { holding ->
            println(holding.toString())
        }
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(trader: Trader){
        m_Trader = trader
    }

    //===========================================================//
    //===========================================================//
    // Init

    init{
        m_TraderRepository = FakeTraderRepository
        m_MarketDataProvider = MarketDataProvider.create(MarketDataProvider.Type.Finnhub)
    }
}*/