package tradingapp.core.domain.algorithm

import tradingapp.core.domain.market.security.SecurityHistory
import tradingapp.core.domain.market.security.SecurityHolding
import tradingapp.core.domain.utils.Math.stdDev
import java.util.*

/**
 * AI Generalt ez is soooo, we will seee.
 * Nem is rossz, kellett egy sok tweaking, de nem is rossz.
 */
internal class ALGDES2 : TradingAlgorithm {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_MWSize = 20 // 30-as ertek sem rossz.
    private val m_MovingWindow: Deque<Double>

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun run(holdings: Set<SecurityHolding>, allocatedCapital: Double, currentPrice: Double): TradingAlgorithm.Output {
        var buy: TradingAlgorithm.Output.Buy? = null
        var sell: TradingAlgorithm.Output.Sell? = null

        val history = m_MovingWindow.toList()

        val mean = history.average()
        val std = history.stdDev()
        val risk = Math.clamp(std * 100.0, 0.05, 0.2)

        val lowerBand = mean - std * 2
        val upperBand = mean + std * 2

        //-------------------------------------------------------
        // Buy

        if (currentPrice < lowerBand) {
            val confidence = Math.clamp(1.div(risk), 0.05, 0.25)
            val amount = (allocatedCapital * confidence / currentPrice).toInt()

            if (amount > 0) buy = TradingAlgorithm.Output.Buy(amount)
        }

        //-------------------------------------------------------
        // Sell

        val toSell = mutableSetOf<Pair<SecurityHolding, Int>>()

        for (holding in holdings) {
            val gain = (currentPrice - holding.purchasePrice) / holding.purchasePrice

            when {
                // Price is high relative to average
                currentPrice > 2 * upperBand * (1.0 - risk) -> toSell.add(holding to holding.amount)
                // Small stop-loss
                gain < -0.1 -> toSell.add(holding to holding.amount)
            }
        }

        if (toSell.isNotEmpty()) sell = TradingAlgorithm.Output.Sell(toSell)

        // Update history
        run {
            m_MovingWindow.pollFirst()
            m_MovingWindow.addLast(currentPrice)
        }

        return TradingAlgorithm.Output(buy, sell)
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(history: List<SecurityHistory>) {
        require(m_MWSize == history.size) { "Init" }

        val h1 = history.map { it.closingPrice }

        m_MovingWindow.addAll(h1)

        check(m_MovingWindow.size == m_MWSize) { "Init 2" }
    }

    //===========================================================//

    init {
        m_MovingWindow = ArrayDeque()
    }
}