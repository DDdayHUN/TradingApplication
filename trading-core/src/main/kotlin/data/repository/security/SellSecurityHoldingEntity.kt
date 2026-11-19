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

    @Column(name = "sell_amount", nullable = false, updatable = false)
    var sellAmount: Int,

    @Column(name = "filled_amount", nullable = false)
    var fillAmount: Int,
)

fun SellSecurityHolding.toEntity(order: TradingOrderEntity): SellSecurityHoldingEntity {
    return SellSecurityHoldingEntity(
        id = securityHoldingId,
        order = order,
        sellAmount = sellAmount,
        fillAmount = fillAmount,
    )
}

fun SellSecurityHoldingEntity.toDomain(): SellSecurityHolding {
    return SellSecurityHolding(
        securityHoldingId = id,
        sellAmount = sellAmount,
        fillAmount = fillAmount,
    )
}