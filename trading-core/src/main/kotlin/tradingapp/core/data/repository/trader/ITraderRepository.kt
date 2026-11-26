package tradingapp.core.data.repository.trader

import tradingapp.core.data.repository.trader.sql.TraderEntity
import java.util.*

interface ITraderRepository {
    fun save(trader: TraderEntity): Result<TraderEntity>
    fun saveAll(traders: Iterable<TraderEntity>): Result<List<TraderEntity>>

    fun getById(traderId: UUID): Result<TraderEntity>
    fun getAllById(traderIds: Iterable<UUID>): Result<List<TraderEntity>>

    fun deleteById(traderId: UUID): Result<Unit>
    fun deleteAllById(traderIds: Iterable<UUID>): Result<Unit>
    fun deleteAll(): Result<Unit>
}