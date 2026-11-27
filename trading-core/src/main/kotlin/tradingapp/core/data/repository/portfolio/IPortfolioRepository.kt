package tradingapp.core.data.repository.portfolio

import tradingapp.core.data.repository.portfolio.sql.PortfolioEntity
import java.util.*

interface IPortfolioRepository {
    fun save(portfolio: PortfolioEntity): Result<PortfolioEntity>

    fun getById(portfolioId: UUID): Result<PortfolioEntity>
}