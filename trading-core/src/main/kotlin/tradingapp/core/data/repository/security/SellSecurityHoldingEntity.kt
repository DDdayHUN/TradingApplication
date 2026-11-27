package tradingapp.core.data.repository.security

import jakarta.persistence.*
import tradingapp.core.data.repository.order.sql.TradingOrderEntity
import tradingapp.core.domain.trader.SellSecurityHolding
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

    @Column(name = "fill_amount", nullable = false)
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