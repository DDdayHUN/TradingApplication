package tradingapp.core.data.repository.portfolio.sql

import org.springframework.stereotype.Repository
import tradingapp.core.data.repository.portfolio.IPortfolioRepository
import java.util.*

@Repository
class PortfolioRepository(
    private val repository: IPortfolioJpaRepository
) : IPortfolioRepository {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun save(portfolio: PortfolioEntity): Result<PortfolioEntity> {
       return runCatching {
           repository.save(portfolio)
       }
    }

    //===========================================================//

    override fun getById(portfolioId: UUID): Result<PortfolioEntity> {
        return runCatching {
            repository.findById(portfolioId).orElseThrow()
        }
    }
}