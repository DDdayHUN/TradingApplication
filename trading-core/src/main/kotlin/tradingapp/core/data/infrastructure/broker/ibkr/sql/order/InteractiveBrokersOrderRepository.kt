package tradingapp.core.data.infrastructure.broker.ibkr.sql.order

import org.springframework.stereotype.Repository
import java.util.*

@Repository
class InteractiveBrokersOrderRepository(
    private val repository: IInteractiveBrokersOrderJpaRepository,
) : IInteractiveBrokersOrderRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(order: InteractiveBrokersOrderEntity): Result<InteractiveBrokersOrderEntity> {
        return runCatching {
            repository.save(order)
        }
    }

    //===========================================================//

    override fun saveAll(order: Iterable<InteractiveBrokersOrderEntity>): Result<List<InteractiveBrokersOrderEntity>> {
        return runCatching {
            repository.saveAll(order)
        }
    }

    //===========================================================//

    override fun getByIbkrOrderId(userId: UUID, ibkrOrderId: Int): Result<InteractiveBrokersOrderEntity> {
        return runCatching {
            repository.findByUserIdAndIbkrOrderId(userId, ibkrOrderId)
        }
    }

    //===========================================================//

    override fun getById(orderId: UUID): Result<InteractiveBrokersOrderEntity> {
        return runCatching{
            repository.findById(orderId).orElseThrow()
        }
    }

    //===========================================================//

    override fun getAllById(orderIds: Iterable<UUID>): Result<List<InteractiveBrokersOrderEntity>> {
        return runCatching {
            repository.findAllById(orderIds)
        }
    }

    //===========================================================//

    override fun deleteById(orderId: UUID): Result<Unit> {
        return runCatching {
            repository.deleteById(orderId)
        }
    }

    //===========================================================//

    override fun deleteAllById(orderIds: Iterable<UUID>): Result<Unit> {
        return runCatching {
            repository.deleteAllById(orderIds)
        }
    }

    //===========================================================//

    override fun deleteAll(): Result<Unit> {
        return runCatching {
            repository.deleteAll()
        }
    }

    //===========================================================//

    override fun getAllByUserId(userId: UUID): Result<List<InteractiveBrokersOrderEntity>> {
        return runCatching {
            repository.findAllForUser(userId)
        }
    }
}