package tradingapp.core.data.repository.trader.sql

import jakarta.persistence.*
import org.hibernate.annotations.ColumnTransformer
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import tradingapp.core.data.repository.g_GSON
import tradingapp.core.data.repository.portfolio.sql.PortfolioEntity
import tradingapp.core.data.repository.security.SecurityHoldingEntity
import tradingapp.core.data.repository.security.SecurityIdentifierEntity
import tradingapp.core.data.repository.security.toDomain
import tradingapp.core.data.repository.security.toEntity
import tradingapp.core.domain.algorithm.TradingAlgorithm
import tradingapp.core.domain.trader.Trader
import java.util.*

@Entity
@Table(name = "app_trader")
class TraderEntity(
    @Id
    @Column(name = "id")
    var id: UUID,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portfolio_fk", nullable = false)
    var portfolio: PortfolioEntity,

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

    @Column(name = "capital", nullable = false)
    var capital: Double,

    @Column(name = "reserved_capital", nullable = false)
    var reservedCapital: Double,

    @Column(name = "algorithm_type", nullable = false)
    var algorithmType: String,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "algorithm_state", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(read = "cast(algorithm_state as text)", write = "cast(? as jsonb)")
    var algorithmState: String
) {
    @OneToMany(mappedBy = "trader", fetch = FetchType.LAZY, cascade = [CascadeType.ALL], orphanRemoval = true)
    var holdings: MutableSet<SecurityHoldingEntity> = mutableSetOf()
}

fun Trader.toEntity(portfolio: PortfolioEntity): TraderEntity {
    val entity = TraderEntity(
        id = id,
        securityIdentifier = securityIdentifier.toEntity(),
        portfolio = portfolio,
        capital = capital,
        algorithmType = TradingAlgorithm.typeTagOf(algorithm).getOrThrow(),
        algorithmState = g_GSON.toJson(
            algorithm,
            TradingAlgorithm::class.java
        ),
        reservedCapital = reservedCapital
    )

    entity.holdings.addAll(holdings.map { holding ->
        holding.toEntity(entity)
    })

    return entity
}

fun TraderEntity.toDomain(): Trader {
    val algorithm = g_GSON.fromJson(
        algorithmState,
        TradingAlgorithm::class.java
    )

    return Trader(
        id = id,
        securityIdentifier = securityIdentifier.toDomain(),
        holdings = holdings
            .map { holding ->
                holding.toDomain()
            }.toMutableSet(),
        allocatedCapital = capital,
        algorithm = algorithm,
        reservedCapital = reservedCapital
    )
}