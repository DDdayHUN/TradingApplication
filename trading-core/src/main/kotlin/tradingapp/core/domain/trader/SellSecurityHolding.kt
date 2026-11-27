package tradingapp.core.domain.trader

import java.util.*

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