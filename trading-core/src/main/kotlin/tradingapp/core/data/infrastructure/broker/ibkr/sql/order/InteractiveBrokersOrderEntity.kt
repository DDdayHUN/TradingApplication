package tradingapp.core.data.infrastructure.broker.ibkr.sql.order

import jakarta.persistence.*
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersOrder
import tradingapp.core.data.repository.order.sql.TradingOrderEntity
import java.util.*

@Entity
@Table(name = "app_infrastructure_ibkr_order")
class InteractiveBrokersOrderEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private var id: UUID? = null,

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id", nullable = false, updatable = false)
    var tradingOrder: TradingOrderEntity,

    @Column(name = "ibkr_order_id", nullable = false, updatable = false)
    var ibkrOrderId: Int,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    var status: InteractiveBrokersOrder.Status,

    @Column(name = "filled_quantity", nullable = false)
    var filledQuantity: String = "",

    @Column(name = "average_fill_price")
    var averageFillPrice: Double? = null,
)

fun InteractiveBrokersOrder.toEntity(tradingOrder: TradingOrderEntity): InteractiveBrokersOrderEntity {
    return InteractiveBrokersOrderEntity(
        tradingOrder = tradingOrder,
        ibkrOrderId = brokerOrderId,
        status = status,
        filledQuantity = filledQuantity,
        averageFillPrice = averageFillPrice
    )
}