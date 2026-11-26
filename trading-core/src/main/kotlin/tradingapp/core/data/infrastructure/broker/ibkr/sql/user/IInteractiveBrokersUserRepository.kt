package tradingapp.core.data.infrastructure.broker.ibkr.sql.user

import java.util.*

interface IInteractiveBrokersUserRepository {
    fun save(user: InteractiveBrokersUserEntity): Result<InteractiveBrokersUserEntity>
    fun saveAll(users: Iterable<InteractiveBrokersUserEntity>): Result<List<InteractiveBrokersUserEntity>>

    fun getById(userId: UUID): Result<InteractiveBrokersUserEntity>
    fun getAllById(userIds: Iterable<UUID>): Result<List<InteractiveBrokersUserEntity>>

    fun deleteById(userId: UUID): Result<Unit>
    fun deleteAllById(userIds: Iterable<UUID>): Result<Unit>
    fun deleteAll(): Result<Unit>

    fun fetchNextId(): Result<Int>
}