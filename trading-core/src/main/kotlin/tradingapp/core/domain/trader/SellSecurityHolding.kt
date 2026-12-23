package tradingapp.core.domain.trader

import java.util.*

//===========================================================//
/**
 * Represents a holding that is being sold, tracking both the target sale size
 * and how much of it has already been executed.
 *
 * @property securityHoldingId Identifier of the security holding to sell.
 * @property sellAmount Target number of units to sell.
 * @property fillAmount Number of units already sold.
 */
// ===========================================================//

data class SellSecurityHolding(
    val securityHoldingId: UUID,
    val sellAmount: Int,
    val fillAmount: Int
) {
    init {
        require(sellAmount > 0)
        require(fillAmount <= sellAmount)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SellSecurityHolding) return false
        return securityHoldingId == other.securityHoldingId
    }

    override fun hashCode(): Int {
        return securityHoldingId.hashCode()
    }
}