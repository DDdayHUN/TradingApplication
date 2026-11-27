package tradingapp.core.data.repository.trader.sql

import org.springframework.stereotype.Repository
import tradingapp.core.data.repository.trader.ITraderRepository
import java.util.*

@Repository
class TraderRepository(
    private val repository: ITraderJpaRepository
) : ITraderRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(trader: TraderEntity): Result<TraderEntity> {
        return runCatching {
            repository.save(trader)
        }
    }

    //===========================================================//

    override fun saveAll(traders: Iterable<TraderEntity>): Result<List<TraderEntity>> {
        return runCatching {
            repository.saveAll(traders)
        }
    }

    //===========================================================//

    override fun getById(traderId: UUID): Result<TraderEntity> {
        return runCatching {
            repository.findByIdWithHoldings(traderId) ?: throw IllegalArgumentException("Trader not found with ID:{$traderId}")
        }
    }

    //===========================================================//

    override fun getAllById(traderIds: Iterable<UUID>): Result<List<TraderEntity>> {
        return runCatching {
            val ids = traderIds.toList()
            val entities = repository.findAllByIdWithHoldings(ids)

            if (entities.size != ids.size) {
                val originalIds = traderIds.toSet()
                val foundIds = entities.map { it.id }.toSet()
                val diff = originalIds - foundIds
                throw IllegalArgumentException("Trader(s) have not been found with ID(s): {$diff}")
            }

            entities
        }
    }

    //===========================================================//

    override fun deleteById(traderId: UUID): Result<Unit> {
        return runCatching {
            val entity = getById(traderId).getOrThrow()
            if (entity.holdings.isNotEmpty()) throw IllegalArgumentException("Holdings are not empty for trader with ID:{$traderId}")

            repository.deleteById(entity.id)
        }
    }

    //===========================================================//

    override fun deleteAllById(traderIds: Iterable<UUID>): Result<Unit> {
        return runCatching {
            val entities = getAllById(traderIds).getOrThrow()
            val traderIdsWithHoldings = entities
                .filter { it.holdings.isNotEmpty() }
                .map { it.id }

            if(traderIdsWithHoldings.isNotEmpty()) {
                throw IllegalArgumentException("Holdings are not empty for trader(s) with ID(s):{$traderIdsWithHoldings}")
            }

            repository.deleteAllById(traderIds)
        }
    }

    //===========================================================//

    override fun deleteAll(): Result<Unit> {
        return runCatching {
            repository.deleteAll()
        }
    }
}