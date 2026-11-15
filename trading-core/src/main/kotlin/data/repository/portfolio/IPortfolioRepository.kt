package data.repository.portfolio

import data.repository.portfolio.sql.PortfolioEntity
import java.util.UUID

interface IPortfolioRepository {
    fun save(portfolio: PortfolioEntity): Result<PortfolioEntity>

    fun getById(portfolioId: UUID): Result<PortfolioEntity>
}