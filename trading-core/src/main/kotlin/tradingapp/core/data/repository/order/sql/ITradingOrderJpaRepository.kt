package tradingapp.core.data.repository.order.sql

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.*

interface ITradingOrderJpaRepository : JpaRepository<TradingOrderEntity, UUID> {
    @Query("""
        SELECT SUM(o.signalPrice * (o.buyAmount - CAST(b.filledQuantity AS integer)))
        FROM TradingOrderEntity o 
            JOIN InteractiveBrokersOrderEntity b on b.tradingOrder = o
        WHERE o.trader.id = :traderId
        AND o.action = BUY
        AND b.status <> CANCELLED
    """)
    fun findReservedCapital(@Param("traderId") traderId: UUID): Double?
}

