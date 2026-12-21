package tradingapp.core.application.service.orchestrator

import kotlinx.coroutines.*
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.IBrokerService
import tradingapp.core.application.service.trader.ITraderService
import tradingapp.core.data.repository.user.IUserRepository

@Service
class ScheduledTradeExecutionOrchestrator(
    private val brokerService: IBrokerService,
    private val traderService: ITraderService,
    private val userRepository: IUserRepository
) {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_ExecutionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val m_Logger = logger<ScheduledTradeExecutionOrchestrator>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Scheduled(
        cron="* * 0 * * *",
        zone = "Europe/Budapest"
    )
    @Transactional
    fun executeTrade() {
        m_ExecutionScope.launch {
            m_Logger.info("Starting scheduled trading for all traders for all users.")
            val jobs = userRepository.getAllIds().getOrThrow().map { userId ->
                async {
                    val orders = traderService.executeAllTrader(userId)
                    brokerService.submitOrders(userId, orders)

                    m_Logger.debug(
                        "Execution of all traders and submission of all orders finished for user with ID:{{}}",
                        userId
                    )
                }
            }
            jobs.awaitAll()
            m_Logger.info("Execution of all traders for all users finished.")
        }
    }
}