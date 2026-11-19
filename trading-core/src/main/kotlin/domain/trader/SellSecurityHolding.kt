package domain.trader

import domain.market.security.SecurityHolding
import java.util.UUID

data class SellSecurityHolding(
    val securityHoldingId: UUID,
    val amount: Int
) {
    init {
        require(amount > 0)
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