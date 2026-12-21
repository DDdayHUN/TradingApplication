package tradingapp.core.data.infrastructure.ibkr.sql.user

import jakarta.persistence.*
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersUser
import tradingapp.core.data.repository.user.sql.UserEntity
import java.util.*

@Entity
@Table(name = "app_infrastructure_ibkr_user")
class InteractiveBrokersUserEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private var id: UUID? = null,

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id", nullable = false, updatable = false)
    var user: UserEntity,

    @Column(name = "account_id", nullable = false, updatable = false)
    var accountId: String
)

fun InteractiveBrokersUserEntity.toDomain(): InteractiveBrokersUser {
    return InteractiveBrokersUser(
        userId = user.id,
        accountId = accountId,
    )
}

fun InteractiveBrokersUser.toEntity(user: UserEntity): InteractiveBrokersUserEntity {
    return InteractiveBrokersUserEntity(
        user = user,
        accountId = this.accountId
    )
}