package application.service.portfolio

import application.service.trader.ITraderService
import data.repository.portfolio.IPortfolioRepository
import data.repository.portfolio.sql.PortfolioEntity
import domain.Portfolio
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PortfolioService(
    private val portfolioRepository: IPortfolioRepository,
    private val traderService: ITraderService,
) : IPortfolioService {
    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    override fun updatePortfolio(portfolio: Portfolio): PortfolioEntity {
        val portfolioEntity = portfolioRepository.getById(portfolio.id).getOrThrow()
        val domainTradersById = portfolio.traders.associateBy { it.id }
        val entityTradersById = portfolioEntity.traders.associateBy { it.id }

        // remove traders that no longer exist
        portfolioEntity.traders
            .filter { it.id !in domainTradersById }
            .forEach { traderEntity ->
                traderService.deleteTrader( traderEntity.id)
            }

        // add new traders
        portfolio.traders
            .filter { it.id !in entityTradersById }
            .forEach { trader ->
                traderService.createTrader(portfolioEntity.id, trader)
            }

        // update existing traders
        entityTradersById.traders
            .forEach { existing ->
                domainTradersById[existing.id]?.let { domainTrader ->
                    traderService.updateTrader(domainTrader)
                }
            }

        return portfolioRepository.save(portfolioEntity).getOrThrow()
    }
}