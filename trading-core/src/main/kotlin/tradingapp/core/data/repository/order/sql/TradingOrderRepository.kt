package tradingapp.core.data.repository.order.sql

import org.springframework.stereotype.Repository
import tradingapp.core.data.repository.order.ITradingOrderRepository
import java.util.*

@Repository
class TradingOrderRepository(
    private val repository: ITradingOrderJpaRepository
) : ITradingOrderRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(order: TradingOrderEntity): Result<TradingOrderEntity> {
        return runCatching {
            repository.save(order)
        }
    }

    //===========================================================//

    override fun saveAll(order: Iterable<TradingOrderEntity>): Result<List<TradingOrderEntity>> {
        return runCatching {
            repository.saveAll(order)
        }
    }

    //===========================================================//

    override fun getById(orderId: UUID): Result<TradingOrderEntity> {
        return runCatching {
            repository.findById(orderId).orElseThrow()
        }
    }

    //===========================================================//

    override fun getAllById(orderIds: Iterable<UUID>): Result<List<TradingOrderEntity>> {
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

    override fun getReservedCapital(traderId: UUID): Result<Double> {
        return runCatching {
            repository.findReservedCapital(traderId) ?: 0.0
        }
    }
}