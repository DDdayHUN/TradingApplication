package data.infrastructure.broker.ibkr.sql.order

import application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder
import application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrder.Status
import data.repository.order.sql.TradingOrderEntity
import jakarta.persistence.*
import java.util.UUID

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
    var status: Status,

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