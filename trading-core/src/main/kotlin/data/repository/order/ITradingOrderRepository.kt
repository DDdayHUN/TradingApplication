package data.repository.order

import data.repository.order.sql.TradingOrderEntity
import java.util.UUID

interface ITradingOrderRepository {
    fun save(order: TradingOrderEntity): Result<TradingOrderEntity>
    fun saveAll(order: Iterable<TradingOrderEntity>): Result<List<TradingOrderEntity>>

    fun getById(orderId: UUID): Result<TradingOrderEntity>
    fun getAllById(orderIds: Iterable<UUID>): Result<List<TradingOrderEntity>>

    fun deleteById(orderId: UUID): Result<Unit>
    fun deleteAllById(orderIds: Iterable<UUID>): Result<Unit>
    fun deleteAll(): Result<Unit>
}