package tradingapp.core.data.infrastructure.broker.ibkr.sql.user

import jakarta.persistence.*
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

    @Column(name = "client_id", nullable = false, updatable = false)
    var clientId: Int
)