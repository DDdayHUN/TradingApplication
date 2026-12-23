package tradingapp.core.application.service.orchestrator

import de.focus_shift.jollyday.core.HolidayCalendar
import de.focus_shift.jollyday.core.HolidayManager
import de.focus_shift.jollyday.core.ManagerParameters
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.IBrokerService
import tradingapp.core.application.service.trader.ITraderService
import tradingapp.core.data.repository.user.IUserRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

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
    private val m_ObjectMutex = Mutex()
    private val m_Logger = logger<ScheduledTradeExecutionOrchestrator>()

    private val m_HolidayManager = HolidayManager.getInstance(ManagerParameters.create(HolidayCalendar.NYSE))
    private val m_ExchangeDate = LocalDate.now(ZoneId.of("America/New_York"))
    private val m_ServerDate = LocalDate.now(ZoneId.of("Europe/Budapest"))

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Scheduled(
        cron = "0 0 0 * * *",
        zone = "Europe/Budapest"
    )
    @Transactional(readOnly = true)
    fun executeTrade() = runBlocking {
        m_ObjectMutex.withLock {
            if (!isMarketOpen()) {
                m_Logger.info("Market is closed during executeTrade() on date: ${m_ServerDate}")
            }

            m_Logger.info("Market is closed during executeTrade() on date: ${m_ServerDate}")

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

    //===========================================================//

    @Scheduled(
        cron = "0 5 0 * * *",
        zone = "Europe/Budapest"
    )
    @Transactional(readOnly = true)
    fun cancelOrders() = runBlocking {
        m_ObjectMutex.withLock {
            if (!isMarketOpen()) {
                m_Logger.info("Market is closed during cancelOrders() on date: ${m_ServerDate}")
            }

            m_ExecutionScope.launch {
                m_Logger.info("Starting scheduled order cancellation for all open orders.")
                val jobs = userRepository.getAllIds().getOrThrow().map { userId ->
                    async {
                        brokerService.cancelAllOrdersForUser(userId)

                        m_Logger.debug(
                            "Cancellation of all open orders has finished for user with ID:{{}}",
                            userId
                        )
                    }
                }
                jobs.awaitAll()
                m_Logger.info("Cancellation of all open orders for all users finished.")
            }
        }
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun isMarketOpen(): Boolean {
        val isWeekend = m_ExchangeDate.dayOfWeek == DayOfWeek.SATURDAY || m_ExchangeDate.dayOfWeek == DayOfWeek.SUNDAY
        return !isWeekend && !m_HolidayManager.isHoliday(m_ExchangeDate)
    }
}