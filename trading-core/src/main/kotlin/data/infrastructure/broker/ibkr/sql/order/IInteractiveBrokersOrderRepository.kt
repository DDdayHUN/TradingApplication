package data.infrastructure.broker.ibkr.sql.order

import java.util.UUID

interface IInteractiveBrokersOrderRepository {
    fun save(order: InteractiveBrokersOrderEntity): Result<InteractiveBrokersOrderEntity>
    fun saveAll(order: Iterable<InteractiveBrokersOrderEntity>): Result<List<InteractiveBrokersOrderEntity>>

    fun getByIbkrOrderId(userId: UUID, ibkrOrderId: Int): Result<InteractiveBrokersOrderEntity>
    fun getById(orderId: UUID): Result<InteractiveBrokersOrderEntity>

    fun deleteById(orderId: UUID): Result<Unit>
    fun deleteAll(): Result<Unit>

    fun getAllByUserId(userId: UUID): Result<List<InteractiveBrokersOrderEntity>>
}