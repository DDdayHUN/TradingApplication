package tradingapp.core.data.repository.user.sql

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.*

interface IUserJpaRepository : JpaRepository<UserEntity, UUID> {
    @Query(
        """
        SELECT user.id
        FROM UserEntity user
        """
    )
    fun getAllIds(): List<UUID>
}