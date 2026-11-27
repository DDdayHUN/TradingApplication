package tradingapp.core.data.infrastructure.broker.ibkr.sql.user

import org.springframework.stereotype.Repository
import java.util.*

@Repository
class InteractiveBrokersUserRepository(
    private val repository: IInteractiveBrokersUserJpaRepository
) : IInteractiveBrokersUserRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(user: InteractiveBrokersUserEntity): Result<InteractiveBrokersUserEntity> {
        return runCatching {
            repository.save(user)
        }
    }

    //===========================================================//

    override fun saveAll(users: Iterable<InteractiveBrokersUserEntity>): Result<List<InteractiveBrokersUserEntity>> {
        return runCatching {
            repository.saveAll(users)
        }
    }

    //===========================================================//

    override fun getById(userId: UUID): Result<InteractiveBrokersUserEntity> {
        return runCatching {
            repository.findById(userId).orElseThrow()
        }
    }

    //===========================================================//

    override fun getAllById(userIds: Iterable<UUID>): Result<List<InteractiveBrokersUserEntity>> {
        return runCatching {
            repository.findAllById(userIds)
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

    override fun fetchNextId(): Result<Int> {
        return runCatching {
            repository.findLargestClientId() + 1
        }
    }
}