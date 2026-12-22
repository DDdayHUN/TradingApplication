package tradingapp.core.data.repository.order.sql

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.*

interface ITradingOrderJpaRepository : JpaRepository<TradingOrderEntity, UUID> {
    @Query("""
        SELECT COALESCE(SUM(o.signalPrice * (o.buyAmount - CAST(COALESCE(NULLIF(TRIM(b.filledQuantity), ''), '0') AS double))),0.0)
        FROM TradingOrderEntity o 
            JOIN InteractiveBrokersOrderEntity b on b.tradingOrder = o
        WHERE o.trader.id = :traderId
        AND o.action = BUY
        AND b.status NOT IN ('CANCELLED', 'INACTIVE', 'FILLED')
    """)
    fun findReservedCapital(@Param("traderId") traderId: UUID): Double
}