package data.repository.user

import data.repository.user.sql.UserEntity
import java.util.UUID

interface IUserRepository {
    fun save(user: UserEntity): Result<UserEntity>
    fun saveAll(users: Iterable<UserEntity>): Result<List<UserEntity>>

    fun getById(userId: UUID): Result<UserEntity>
    fun getAllById(userIds: Iterable<UUID>): Result<List<UserEntity>>
    fun getAll(): Result<List<UserEntity>>

    fun deleteById(userId: UUID): Result<Unit>
    fun deleteAllById(userIds: Iterable<UUID>): Result<Unit>
    fun deleteAll(): Result<Unit>
}