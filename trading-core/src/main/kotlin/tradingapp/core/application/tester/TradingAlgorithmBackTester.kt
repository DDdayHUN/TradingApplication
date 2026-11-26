package tradingapp.core.application.tester

import tradingapp.core.domain.algorithm.TradingAlgorithm
import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityHolding
import tradingapp.core.domain.market.security.SecurityIdentifier
import tradingapp.core.domain.tax.ITaxation
import tradingapp.core.domain.tax.Taxation
import tradingapp.core.domain.trader.SellSecurityHolding
import tradingapp.core.domain.trader.TradingOrder
import tradingapp.core.domain.utils.Math
import tradingapp.core.format
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*
import kotlin.math.max
import kotlin.math.pow
import kotlin.time.Instant
import kotlin.time.toJavaInstant

//===========================================================//
/**
 * AlgorithmBackTester is responsible for simulating and evaluating a trading m_Algorithm
 * over historical market data.
 * 
 * It runs a specified [TradingAlgorithm] over a defined time range for a given stock,
 * tracks virtual m_Holdings, capital changes, and performance metrics such as total trades and win rate.
 * 
 * The back tester supports both normal execution and debug execution, where additional
 * internal state (such as current m_Holdings) is printed for inspection.
 * 
 * This class is immutable in configuration (stock, range, initial capital, m_Algorithm, m_TradingAlgorithmType)
 * but maintains mutable state during backtesting execution.
 */
//===========================================================//

class TradingAlgorithmBackTester {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_SecurityIdentifier: SecurityIdentifier
    private val m_From: Instant
    private val m_To: Instant

    private val m_StartingCapital: Double

    private val m_TaxationType: Taxation.Type?
    private var m_Taxation: ITaxation?

    private val m_History: List<SecurityHistory>
    private val m_TradingAlgorithmType: TradingAlgorithm.Type
    private var m_TradingAlgorithm: TradingAlgorithm
    private var m_HistoryWeRunAgainst: List<SecurityHistory>

    private val m_Holdings: MutableSet<SecurityHolding>
    private val m_CapitalHistory: MutableList<Double>
    private val m_TradingOrders: MutableList<TradingOrder>
    private val m_TraderId: UUID

    private var m_CurrentCapital: Double
    private var m_TotalBuysMade: Int
    private var m_TotalSellsMade: Int
    private var m_WinningTrades: Int
    private var m_ForceClosedTrades: Int

    private val m_TradeReturns: MutableList<Double> = ArrayList()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun runBackTest(): Output {
        reset()
        return internalRunBackTest()
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun reset() {
        val pair = TradingAlgorithm.create(m_TradingAlgorithmType, m_History, m_From, m_To).getOrThrow()

        if(m_TaxationType != null) m_Taxation = Taxation.create(m_TaxationType)

        m_TradingAlgorithm = pair.second
        m_HistoryWeRunAgainst = pair.first

        m_Holdings.clear()
        m_CapitalHistory.clear()
        m_TradingOrders.clear()
        m_TradeReturns.clear()

        m_CurrentCapital = m_StartingCapital
        m_TotalBuysMade = 0
        m_TotalSellsMade = 0
        m_WinningTrades = 0
        m_ForceClosedTrades = 0
    }

    //===========================================================//

    private fun internalRunBackTest(): Output {
        m_HistoryWeRunAgainst.forEach { runOneIteration(it) }

        forceSell()

        val winRate =
            if (m_TotalSellsMade <= 0) Double.NaN
            else (m_WinningTrades.toDouble() / m_TotalSellsMade.toDouble())

        var peak = m_CapitalHistory.first()
        var maxDrawdown = 0.0

        m_CapitalHistory.forEach {
            peak = max(peak, it)
            val drawdown = (peak - it) / peak
            maxDrawdown = max(maxDrawdown, drawdown)
        }

        val winningReturns = m_TradeReturns.filter { it > 0.0 }
        val losingReturns = m_TradeReturns.filter { it < 0.0 }

        val averageWin =
            if (winningReturns.isEmpty()) 0.0
            else winningReturns.average()

        val averageLoss =
            if (losingReturns.isEmpty()) 0.0
            else losingReturns.average()

        return Output(
            m_TradingAlgorithmType,
            m_SecurityIdentifier,
            m_TaxationType,
            m_StartingCapital,
            m_CapitalHistory.last(),
            m_From,
            m_To,
            m_TotalBuysMade,
            m_TotalSellsMade,
            forceClosedTrades = m_ForceClosedTrades,
            tradeWinrate = winRate,
            maxDrawdown = maxDrawdown,
            sharpeRatio = Math.sharpeRatio(m_CapitalHistory),
            stockHistory = m_HistoryWeRunAgainst.toList(),
            tradingOrders = m_TradingOrders.toList(),
            averageWin = averageWin,
            averageLoss = averageLoss,
        )
    }

    //===========================================================//

    private fun runOneIteration(history: SecurityHistory) {
        val currentPrice = history.closingPrice
        val timestamp = history.timestamp.toJavaInstant()

        val output = m_TradingAlgorithm.run(m_Holdings, m_CurrentCapital, currentPrice)

        if(output.buy != null) {
            m_TradingOrders.add(
                TradingOrder(
                    traderId = m_TraderId,
                    securityIdentifier = m_SecurityIdentifier,
                    signal = TradingOrder.Signal.Buy(output.buy.amount),
                    atPrice = currentPrice,
                    createdAt = timestamp,
                )
            )
        }
        if(output.sell != null) {
            val sellHoldings = output.sell.batches
                .map {
                    SellSecurityHolding(
                        securityHoldingId = it.first.id,
                        sellAmount = it.second,
                        fillAmount = 0
                    )
                }
                .toSet()

            m_TradingOrders.add(
                TradingOrder(
                    traderId = m_TraderId,
                    securityIdentifier = m_SecurityIdentifier,
                    signal = TradingOrder.Signal.Sell(sellHoldings),
                    atPrice = currentPrice,
                    createdAt = timestamp,
                )
            )
        }

        if (output.buy != null) {
            m_CurrentCapital -= output.buy.amount * currentPrice
            check(m_CurrentCapital > 0.0) { "Capital" }

            m_Holdings.add(
                SecurityHolding(
                    purchasePrice = currentPrice,
                    amount = output.buy.amount
                )
            )
            m_TotalBuysMade++
        }

        if (output.sell != null) {
            for (item in output.sell.batches) {
                val bought = item.first
                val amount = item.second

                check(amount <= bought.amount) { "Sell Amount" }

                m_Holdings.remove(bought)

                val tradeReturn = (currentPrice - bought.purchasePrice) / bought.purchasePrice
                m_TradeReturns.add(tradeReturn)

                if (m_Taxation == null) m_CurrentCapital += amount * currentPrice
                else {
                    val revenue = amount * currentPrice
                    val costBasis = amount * bought.purchasePrice
                    m_CurrentCapital += m_Taxation!!.calculateRevenueAfterTax(revenue, costBasis)
                }

                if (amount != bought.amount) m_Holdings.add(
                    SecurityHolding(
                        purchasePrice = bought.purchasePrice,
                        amount = bought.amount - amount
                    )
                )

                m_TotalSellsMade++
                if (currentPrice > bought.purchasePrice) m_WinningTrades++
            }
        }

        var sum = 0.0
        for (item in m_Holdings) sum += (currentPrice * item.amount)
        m_CapitalHistory.add(m_CurrentCapital + sum)
    }

    //===========================================================//

    private fun forceSell() {
        val lastPrice = m_HistoryWeRunAgainst.last().closingPrice

        for(holding in m_Holdings) {
            val tradeReturn = (lastPrice - holding.purchasePrice) / holding.purchasePrice
            m_TradeReturns.add(tradeReturn)

            if (m_Taxation == null) m_CurrentCapital += holding.amount * lastPrice
            else {
                val revenue = holding.amount * lastPrice
                val costBasis = holding.amount * holding.purchasePrice
                m_CurrentCapital += m_Taxation!!.calculateRevenueAfterTax(revenue, costBasis)
            }
            m_TotalSellsMade++
            if (lastPrice > holding.purchasePrice) m_WinningTrades++
            m_ForceClosedTrades++
        }
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(
        history: List<SecurityHistory>,
        type: TradingAlgorithm.Type,
        securityIdentifier: SecurityIdentifier,
        startingCapital: Double,
        taxation: Taxation.Type? = null,
        from: Instant = Instant.DISTANT_PAST,
        to: Instant = Instant.DISTANT_FUTURE,
    ) {
        require(startingCapital >= 0) { "Capital" }

        m_SecurityIdentifier = securityIdentifier
        m_From = from
        m_To = to

        m_StartingCapital = startingCapital
        m_TaxationType = taxation
        m_Taxation = if(m_TaxationType != null) Taxation.create(m_TaxationType) else null

        m_History = history
        m_TradingAlgorithmType = type
        val pair = TradingAlgorithm.create(m_TradingAlgorithmType, m_History, m_From, m_To).getOrThrow()
        m_TradingAlgorithm = pair.second
        m_HistoryWeRunAgainst = pair.first

        m_Holdings = HashSet()
        m_CapitalHistory = ArrayList()
        m_TradingOrders = ArrayList()
        m_TraderId = UUID.randomUUID()

        m_CurrentCapital = m_StartingCapital
        m_TotalBuysMade = 0
        m_TotalSellsMade = 0
        m_WinningTrades = 0
        m_ForceClosedTrades = 0
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    data class Output(
        val tradingAlgorithmType: TradingAlgorithm.Type,
        val securityIdentifier: SecurityIdentifier,
        val taxation: Taxation.Type?,
        val startingCapital: Double,
        val totalCapital: Double,
        val from: Instant,
        val to: Instant,
        val totalBuysMade: Int,
        val totalSellsMade: Int,
        val forceClosedTrades: Int,
        val tradeWinrate: Double,
        val maxDrawdown: Double,
        val sharpeRatio: Double,

        val averageWin: Double,
        val averageLoss: Double,

        val stockHistory: List<SecurityHistory>,
        val tradingOrders: List<TradingOrder>
    ) {
        fun display() {
            val tax = if(taxation != null) "With" else "Without"

            val zone = ZoneId.systemDefault()
            val formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

            val fromDate = from.toJavaInstant()
            val toDate = to.toJavaInstant()

            val deltaCapital = totalCapital - startingCapital
            val deltaCapitalInPercent = (deltaCapital / startingCapital) * 100.0

            val years = Duration.between(fromDate, toDate).toDays().toDouble() / 365.2425
            val cagr = ((totalCapital / startingCapital).pow(1.0 / years) - 1.0) * 100.0

            val calmar = cagr / maxDrawdown

            println("#===============================================================#")
            println("# Algorithm Backtesting | Algorithm: $tradingAlgorithmType")
            println("#===============================================================#")
            println("Stock: ${securityIdentifier.tickerSymbol} [${fromDate.atZone(zone).format(formatter)}-${toDate.atZone(zone).format(formatter)}]")
            println("Starting Capital: ${startingCapital.format(2)}")
            println("Taxation: $tax")
            println()

            val padding = 24
            println("| ${"Metric".padEnd(24)} | ${"Value".padStart(padding)} |")
            println("-".repeat(50))

            println("| ${"Total Capital".padEnd(padding)} | ${totalCapital.format(2).padStart(padding)} |")
            println("| ${"Delta Capital".padEnd(padding)} | ${deltaCapital.format(2).padStart(padding)} |")
            println("| ${"Percent Change".padEnd(padding)} | ${(deltaCapitalInPercent.format(2) + "%").padStart(padding)} |")
            println("| ${"CAGR".padEnd(padding)} | ${(cagr.format(2) + "%").padStart(padding)} |")
            println("| ${"Total Buys".padEnd(padding)} | ${totalBuysMade.toString().padStart(padding)} |")
            println("| ${"Total Sells".padEnd(padding)} | ${totalSellsMade.toString().padStart(padding)} |")
            println("| ${"Forced Closures".padEnd(padding)} | ${forceClosedTrades.toString().padStart(padding)} |")
            println("| ${"Winrate".padEnd(padding)} | ${(tradeWinrate.times(100.0).format(2) + "%").padStart(padding)} |")
            println("| ${"Max Drawdown".padEnd(padding)} | ${(maxDrawdown.times(100.0).format(2) + "%").padStart(padding)} |")
            println("| ${"Sharpe Ratio".padEnd(padding)} | ${sharpeRatio.format(2).padStart(padding)} |")
            println("| ${"Calmar Ratio".padEnd(padding)} | ${calmar.format(2).padStart(padding)} |")
            println("| ${"Average Win".padEnd(padding)} | ${((averageWin * 100.0).format(2) + "%").padStart(padding)} |")
            println("| ${"Average Loss".padEnd(padding)} | ${((averageLoss * 100.0).format(2) + "%").padStart(padding)} |")
            println()
        }
    }
}
