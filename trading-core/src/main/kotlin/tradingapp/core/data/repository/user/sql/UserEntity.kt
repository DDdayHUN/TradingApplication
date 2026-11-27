package tradingapp.core.data.repository.user.sql

import jakarta.persistence.*
import tradingapp.core.application.service.user.User
import tradingapp.core.data.repository.portfolio.sql.PortfolioEntity
import tradingapp.core.data.repository.portfolio.sql.toDomain
import tradingapp.core.data.repository.portfolio.sql.toEntity
import java.util.*

@Entity
@Table(name = "app_user")
class UserEntity (
    @Id
    var id: UUID,

    @OneToOne(fetch = FetchType.LAZY, cascade = [CascadeType.ALL], orphanRemoval = true)
    @JoinColumn(name = "portfolio_fk", unique = true)
    var portfolio: PortfolioEntity,

    @Column(name = "user_name", nullable = false)
    var userName: String
)

fun User.toEntity(): UserEntity {
    return UserEntity(
        id = id,
        userName = userName,
        portfolio = portfolio.toEntity()
    )
}

fun UserEntity.toDomain(): User {
    return User(
        id = id,
        userName = userName,
        portfolio = portfolio.toDomain()
    )
}