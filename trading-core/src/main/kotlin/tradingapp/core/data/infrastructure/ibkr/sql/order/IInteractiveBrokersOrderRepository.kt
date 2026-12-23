package tradingapp.core.data.infrastructure.ibkr.sql.order

import java.util.*

interface IInteractiveBrokersOrderRepository {
    fun save(order: InteractiveBrokersOrderEntity): Result<InteractiveBrokersOrderEntity>
    fun saveAll(order: Iterable<InteractiveBrokersOrderEntity>): Result<List<InteractiveBrokersOrderEntity>>

    fun getById(orderId: UUID): Result<InteractiveBrokersOrderEntity>
    fun getAllById(orderIds: Iterable<UUID>): Result<List<InteractiveBrokersOrderEntity>>

    fun deleteById(orderId: UUID): Result<Unit>
    fun deleteAllById(orderIds: Iterable<UUID>): Result<Unit>
    fun deleteAll(): Result<Unit>

    fun getAllByUserId(userId: UUID): Result<List<InteractiveBrokersOrderEntity>>
    fun getByIbkrOrderId(ibkrOrderId: Int): Result<InteractiveBrokersOrderEntity>

    fun getOpenOrders(userId: UUID): Result<List<InteractiveBrokersOrderEntity>>
}