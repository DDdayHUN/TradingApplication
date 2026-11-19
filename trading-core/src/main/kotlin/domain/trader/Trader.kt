package domain.trader

import domain.algorithm.TradingAlgorithm
import domain.market.Quote
import domain.market.security.SecurityHolding
import domain.market.security.SecurityIdentifier
import java.time.Instant
import java.util.*

//===========================================================//
/**
 * Represents a virtual trader that is responsible for one security
 *
 * The trader owns allocated capital, currently held securities and activate
 * trading algorithm that is (will be) decided by the Algorithm Manager.
 * It only creates trading signals based on given quote
 *
 */
// ===========================================================//

class Trader {
    //===========================================================//
    //===========================================================//
    // Public Field(s)

    val id: UUID
    val securityIdentifier: SecurityIdentifier
    val availableCapital: Double get() = m_Capital
    val holdings: Set<SecurityHolding> get() = m_Holdings.toSet()

    // TODO [v1.0]: Remove this ezt nem szabad így expose-olnunk.
    val algorithm: TradingAlgorithm get() = m_Algorithm

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private var m_Capital: Double
    private val m_Holdings: MutableSet<SecurityHolding>
    private var m_Algorithm: TradingAlgorithm

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun runAlgorithm(quote: Quote): Set<TradingOrder> {
        val currentPrice = quote.currentPrice
        val currentTime = Instant.now()

        val output = m_Algorithm.run(holdings, availableCapital, currentPrice)

        val ret = mutableSetOf<TradingOrder>()
        if(output.buy != null) {
            ret.add(
                TradingOrder(
                    traderId = id,
                    securityIdentifier = securityIdentifier,
                    signal = TradingOrder.Signal.Buy(output.buy.amount),
                    atPrice = currentPrice,
                    createdAt = currentTime
                )
            )
        }
        if(output.sell != null) {
            val sellHoldings = output.sell.batches
                .map { SellSecurityHolding(it.first, it.second) }
                .toSet()

            ret.add(
                TradingOrder(
                    traderId = id,
                    securityIdentifier = securityIdentifier,
                    signal = TradingOrder.Signal.Sell(sellHoldings),
                    atPrice = currentPrice,
                    createdAt = currentTime
                )
            )
        }

        return ret
    }

    //===========================================================//

    fun applyBuyFill(price: Double, amount: Int) {
        buy(
            price = price,
            amount = amount
        )
    }

    //===========================================================//

    fun applySellFill(price: Double, holdingsToSell: Set<SellSecurityHolding>) {
        holdingsToSell.forEach { item ->
            val holding = m_Holdings.find { it.id == item.securityHoldingId.id }
                ?: throw IllegalStateException("Holding ${item.securityHoldingId.id} not found")

            sell(
                holding = holding,
                price = price,
                amount = item.amount
            )
        }
    }

    //===========================================================//

    fun changeCapital(capital: Double) {
        if(capital < 0.0) require(m_Capital + capital >= 0.0) { "Capital must be greater or equal to 0 after change" }
        m_Capital += capital
    }

    //===========================================================//

    fun changeAlgorithm(algorithm: TradingAlgorithm) {
        this.m_Algorithm = algorithm
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun buy(price: Double, amount: Int) {

        changeCapital(-(amount * price))

        m_Holdings.add(
            SecurityHolding(
                purchasePrice = price,
                amount = amount,
            )
        )
    }

    //===========================================================//

    private fun sell(holding: SecurityHolding, price: Double, amount: Int) {
        changeCapital(price * amount)

        m_Holdings.remove(holding)
        if (amount < holding.amount) {
            m_Holdings.add(
                SecurityHolding(
                    holding.id,
                    holding.timestamp,
                    holding.purchasePrice,
                    holding.amount - amount
                )
            )
        }
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    /**
     * @param id the UUID of the Trader.
     * @param securityIdentifier the identifier of the traded security.
     * @param holdings the currently held securities with the given identifier.
     * @param allocatedCapital the capital currently allocated to the trader.
     * @param algorithm the algorithm instance with which we create trades.
     */
    constructor(id: UUID = UUID.randomUUID(), securityIdentifier: SecurityIdentifier, holdings: MutableSet<SecurityHolding> = mutableSetOf(), allocatedCapital: Double = 0.0, algorithm: TradingAlgorithm) {
        this.id = id
        this.securityIdentifier = securityIdentifier
        m_Holdings = holdings
        m_Capital = allocatedCapital
        this.m_Algorithm = algorithm
    }
}