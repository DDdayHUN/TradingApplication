package tradingapp.core.data.repository.portfolio.sql

import jakarta.persistence.*
import tradingapp.core.data.repository.trader.sql.TraderEntity
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.data.repository.trader.sql.toEntity
import tradingapp.core.data.repository.user.sql.UserEntity
import tradingapp.core.domain.Portfolio
import java.util.*

@Entity
@Table(name = "app_portfolio")
class PortfolioEntity(
    @Id
    @Column(name = "id")
    var id: UUID,
) {
    @OneToOne(mappedBy = "portfolio")
    var user: UserEntity? = null

    @OneToMany(mappedBy = "portfolio", fetch = FetchType.LAZY, cascade = [CascadeType.ALL], orphanRemoval = true)
    var traders: MutableSet<TraderEntity> = mutableSetOf()
}

fun Portfolio.toEntity(): PortfolioEntity {
    val entity = PortfolioEntity(
        id = id,
    )

    entity.traders = traders
        .map { trader -> trader.toEntity(entity) }
        .toMutableSet()

    return entity
}

fun PortfolioEntity.toDomain(): Portfolio {
    return Portfolio(
        id = id,
        traders = traders
            .map { trader -> trader.toDomain() }
            .toMutableSet()
    )
}