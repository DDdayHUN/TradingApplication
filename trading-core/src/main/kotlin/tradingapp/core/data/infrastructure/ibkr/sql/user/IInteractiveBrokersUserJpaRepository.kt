package tradingapp.core.data.infrastructure.ibkr.sql.user

import org.springframework.data.jpa.repository.JpaRepository
import java.util.*

interface IInteractiveBrokersUserJpaRepository : JpaRepository<InteractiveBrokersUserEntity, UUID>