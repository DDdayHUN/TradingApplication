package tradingapp.core.data.repository.portfolio.sql

import org.springframework.data.jpa.repository.JpaRepository
import java.util.*

interface IPortfolioJpaRepository : JpaRepository<PortfolioEntity, UUID> {

}