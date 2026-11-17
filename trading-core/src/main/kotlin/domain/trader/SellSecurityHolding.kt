package domain.trader

import java.util.*

data class SellSecurityHolding(
    val holdingId: UUID,
    val amount: Int
) {
    init {
        require(amount > 0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SellSecurityHolding) return false
        return holdingId == other.holdingId
    }

    override fun hashCode(): Int {
        return holdingId.hashCode()
    }
}