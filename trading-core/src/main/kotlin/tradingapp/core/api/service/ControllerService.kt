package tradingapp.core.api.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.service.user.User
import tradingapp.core.data.repository.portfolio.sql.toDomain
import tradingapp.core.data.repository.trader.sql.toDomain
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toDomain
import tradingapp.core.domain.Portfolio
import tradingapp.core.domain.trader.Trader
import java.util.*

@Service
class ControllerService(
    private val userRepository: IUserRepository
) : IControllerService {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional(readOnly = true)
    override fun getUser(userId: UUID): User {
        val userEntity = userRepository.getById(userId).getOrThrow()
        return userEntity.toDomain()
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun getPortfolio(userId: UUID): Portfolio {
        val userEntity = userRepository.getById(userId).getOrThrow()
        return userEntity.portfolio.toDomain()
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun getAllTraders(userId: UUID): List<Trader> {
        val userEntity = userRepository.getById(userId).getOrThrow()
        return userEntity.portfolio.traders.map { it.toDomain() }
    }

    //===========================================================//

    @Transactional(readOnly = true)
    override fun getTrader(userId: UUID, traderId: UUID): Trader {
        val userEntity = userRepository.getById(userId).getOrThrow()
        return userEntity.portfolio.traders.first { it.id == traderId }.toDomain()
    }
}