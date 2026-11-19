package data.repository.security

import data.repository.order.sql.TradingOrderEntity
import domain.trader.SellSecurityHolding
import jakarta.persistence.*
import java.util.*

@Entity
@Table(name = "app_order_sell_holding")
class SellSecurityHoldingEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_fk", nullable = false, updatable = false)
    var order: TradingOrderEntity,

    @Column(name = "amount", nullable = false)
    var amount: Int,
)

fun SellSecurityHolding.toEntity(order: TradingOrderEntity, holding: SecurityHoldingEntity): SellSecurityHoldingEntity {
    return SellSecurityHoldingEntity(
        id = holding.id,
        order = order,
        amount = amount
    )
}

fun SellSecurityHoldingEntity.toDomain(): SellSecurityHolding {
    return SellSecurityHolding(
        securityHoldingId = holding.toDomain(),
        amount = amount
    )
}