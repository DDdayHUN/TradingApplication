package tradingapp.core.data.repository.order.sql

import jakarta.persistence.*
import tradingapp.core.data.repository.security.SecurityIdentifierEntity
import tradingapp.core.data.repository.security.SellSecurityHoldingEntity
import tradingapp.core.data.repository.security.toDomain
import tradingapp.core.data.repository.security.toEntity
import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.domain.trader.TradingOrder
import java.time.Instant
import java.util.*

@Entity
@Table(name = "app_order")
class TradingOrderEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trader_fk", nullable = false, updatable = false)
    var trader: TraderEntity,

    @Embedded
    @AttributeOverrides(
        AttributeOverride(
            name = "isin",
            column = Column(
                name = "security_isin",
                nullable = false,
                updatable = false
            )
        ),
        AttributeOverride(
            name = "tickerSymbol",
            column = Column(
                name = "security_ticker",
                nullable = false,
                updatable = false
            )
        ),
        AttributeOverride(
            name = "currency",
            column = Column(
                name = "security_currency",
                nullable = false,
                updatable = false
            )
        )
    )
    var securityIdentifier: SecurityIdentifierEntity,

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, updatable = false)
    var action: Action,

    // When Action is BUY
    @Column(name = "buy_amount")
    var buyAmount: Int? = null,

    @Column(name = "signal_price", nullable = false, updatable = false)
    var signalPrice: Double,

    @Column(name = "time_stamp", nullable = false, updatable = false)
    var timestamp: Instant,
) {
    // When Action is SELL
    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY, orphanRemoval = true, cascade = [CascadeType.ALL])
    var sellHoldings: MutableSet<SellSecurityHoldingEntity>? = null

    enum class Action {
        BUY,
        SELL
    }
}

fun TradingOrder.toEntity(trader: TraderEntity): TradingOrderEntity {
    val action = if(signal is TradingOrder.Signal.Buy) TradingOrderEntity.Action.BUY else TradingOrderEntity.Action.SELL

    val quantity = when(signal) {
        is TradingOrder.Signal.Buy -> signal.amount
        is TradingOrder.Signal.Sell -> null
    }

    val entity = TradingOrderEntity(
        id = id,
        trader = trader,
        securityIdentifier = securityIdentifier.toEntity(),
        action = action,
        buyAmount = quantity,
        signalPrice = signalPrice,
        timestamp = createdAt
    )

    entity.sellHoldings =
        if(signal is TradingOrder.Signal.Sell) {
            signal.sellHoldings
                .map{ it.toEntity(order = entity) }
                .toMutableSet()
        }
        else null

    return entity;
}

fun TradingOrderEntity.toDomain(): TradingOrder {
    val signal = when(action) {
        TradingOrderEntity.Action.BUY -> {
            TradingOrder.Signal.Buy(buyAmount!!)
        }
        TradingOrderEntity.Action.SELL -> {
            TradingOrder.Signal.Sell(sellHoldings!!.map { it.toDomain() }.toSet())
        }
    }

    return TradingOrder(
        id = this.id,
        traderId = trader.id,
        securityIdentifier = securityIdentifier.toDomain(),
        signal = signal,
        signalPrice = signalPrice,
        createdAt = timestamp,
    )
}

