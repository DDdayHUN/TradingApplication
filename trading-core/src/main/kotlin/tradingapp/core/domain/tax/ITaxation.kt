package tradingapp.core.domain.tax

//===========================================================//
/**
 * Represents a fixed set of taxation configurations.
 * 
 * Taxation instances are singleton-style objects representing specific tax systems.
 * All taxation rules are exposed as static constants.
 */
//===========================================================//

sealed interface ITaxation {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun calculateRevenueAfterTax(revenue: Double, costBasis: Double): Double
    //abstract fun taxInterestIncome(value: Double): Double
    //abstract fun taxDividendIncome(value: Double): Double
    //abstract fun taxCryptoGain(value: Double): Double
}
