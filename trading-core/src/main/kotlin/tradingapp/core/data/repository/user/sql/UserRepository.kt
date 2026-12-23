package tradingapp.core.data.repository.user.sql

import org.springframework.stereotype.Repository
import tradingapp.core.data.repository.user.IUserRepository
import java.util.*

@Repository
class UserRepository(
    private val repository: IUserJpaRepository
) : IUserRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(user: UserEntity): Result<UserEntity> {
        return runCatching {
            repository.save(user)
        }
    }

    //===========================================================//

    override fun saveAll(users: Iterable<UserEntity>): Result<List<UserEntity>> {
        return runCatching {
            repository.saveAll(users)
        }
    }

    //===========================================================//

    override fun getById(userId: UUID): Result<UserEntity> {
        return runCatching {
            repository.findById(userId).orElseThrow()
        }
    }

    //===========================================================//

    override fun getAllById(userIds: Iterable<UUID>): Result<List<UserEntity>> {
        return runCatching {
            repository.findAllById(userIds)
        }
    }

    //===========================================================//

    override fun getAll(): Result<List<UserEntity>> {
        return runCatching {
            repository.findAll()
        }
    }

    //===========================================================//

    override fun deleteById(userId: UUID): Result<Unit> {
        return runCatching {
            repository.deleteById(userId)
        }
    }

    //===========================================================//

    override fun deleteAllById(userIds: Iterable<UUID>): Result<Unit> {
        return runCatching {
            repository.deleteAllById(userIds)
        }
    }

    //===========================================================//

    override fun deleteAll(): Result<Unit> {
        return runCatching {
            repository.deleteAll()
        }
    }

    //===========================================================//

    override fun getAllIds(): Result<List<UUID>> {
        return runCatching {
            repository.getAllIds()
        }
    }
}