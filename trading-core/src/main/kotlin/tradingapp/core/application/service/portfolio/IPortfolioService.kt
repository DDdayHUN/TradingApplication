package tradingapp.core.application.service.portfolio

import tradingapp.core.data.repository.portfolio.sql.PortfolioEntity
import tradingapp.core.domain.Portfolio

interface IPortfolioService {
    fun updatePortfolio(portfolio: Portfolio): PortfolioEntity
}