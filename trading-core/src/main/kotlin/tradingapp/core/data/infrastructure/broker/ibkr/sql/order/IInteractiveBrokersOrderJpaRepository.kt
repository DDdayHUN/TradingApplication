package tradingapp.core.data.infrastructure.broker.ibkr.sql.order

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.*

interface IInteractiveBrokersOrderJpaRepository : JpaRepository<InteractiveBrokersOrderEntity, UUID> {
    @Query(
        """
        SELECT ibkrOrder
        FROM InteractiveBrokersOrderEntity ibkrOrder
        WHERE ibkrOrder.tradingOrder.trader.portfolio.user.id = :userId
        """
    )
    fun findAllForUser(
        @Param("userId") userId: UUID
    ): List<InteractiveBrokersOrderEntity>

    @Query(
        """
            SELECT ibkrOrder
            FROM InteractiveBrokersOrderEntity ibkrOrder
            WHERE ibkrOrder.tradingOrder.trader.portfolio.user.id = :userId
            AND ibkrOrder.ibkrOrderId = :orderId
        """
    )
    fun findByUserIdAndIbkrOrderId(
        @Param("userId") userId: UUID,
        @Param("orderId") orderId: Int
    ): InteractiveBrokersOrderEntity
}