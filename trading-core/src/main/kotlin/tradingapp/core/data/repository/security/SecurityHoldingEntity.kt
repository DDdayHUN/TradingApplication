package tradingapp.core.data.repository.security

import jakarta.persistence.*
import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.domain.market.security.SecurityHolding
import java.time.Instant
import java.util.*

@Entity
@Table(name = "app_security_holding")
class SecurityHoldingEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trader_fk", nullable = false, updatable = false)
    var trader: TraderEntity,

    @Column(name = "entry_price", nullable = false, updatable = false)
    var entryPrice: Double,

    @Column(name = "amount", nullable = false)
    var amount: Int,

    @Column(name = "time_stamp", nullable = false, updatable = false)
    var timestamp: Instant,
)

fun SecurityHolding.toEntity(trader: TraderEntity): SecurityHoldingEntity {
    return SecurityHoldingEntity(
        id = id,
        timestamp = timestamp,
        entryPrice = purchasePrice,
        amount = amount,
        trader = trader
    )
}

fun SecurityHoldingEntity.toDomain(): SecurityHolding {
    return SecurityHolding(
        id = id,
        timestamp = timestamp,
        purchasePrice = entryPrice,
        amount = amount
    )
}