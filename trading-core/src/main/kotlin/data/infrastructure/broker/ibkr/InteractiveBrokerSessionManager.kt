package data.infrastructure.broker.ibkr

import api.config.IbkrConfig
import application.logging.logger
import application.service.trader.ITraderService
import data.infrastructure.broker.ibkr.sql.order.IInteractiveBrokersOrderRepository
import data.infrastructure.broker.ibkr.sql.user.IInteractiveBrokersUserRepository
import data.infrastructure.broker.ibkr.sql.user.InteractiveBrokersUserEntity
import data.repository.user.IUserRepository
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.atomics.*
import kotlin.concurrent.*

//===========================================================//
//===========================================================//
// NOTE : This class is not well multithreaded when it comes to errors,
//        But with coroutines its a pain to multithread so its a problem
//        for the future.

@Component
@OptIn(ExperimentalAtomicApi::class)
class InteractiveBrokerSessionManager(
    private val ibkrUserRepository: IInteractiveBrokersUserRepository,
    private val userRepository: IUserRepository,
    private val config: IbkrConfig,

    private val traderService: ITraderService,
    private val ibkrOrderRepository: IInteractiveBrokersOrderRepository,
) {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<InteractiveBrokerSessionManager>()

    private val m_Sessions = ConcurrentHashMap<UUID, IbkrClientSession>()
    private val m_UserLocks = ConcurrentHashMap<UUID, Mutex>()

    private val m_IsShuttingDown = AtomicBoolean(false)

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    fun startClientSession(userId: UUID, port: Int): Unit = runBlocking {
        val mutex = m_UserLocks.computeIfAbsent(userId) { Mutex() }

        mutex.withLock {
            throwIfShuttingDown()
            // NOTE : This is not the best place for saving a new ibkrUser, but it stays for now.
            m_Sessions[userId] ?: run {
                try {
                    val ibkrUserEntity = ibkrUserRepository.getById(userId).getOrNull() ?: run {
                        val userEntity = userRepository.getById(userId).getOrThrow()
                        ibkrUserRepository.save(user = InteractiveBrokersUserEntity(
                            user = userEntity,
                            clientId = ibkrUserRepository.fetchNextId().getOrThrow()
                        )).getOrThrow()
                    }

                    val clientSession = IbkrClientSession(
                        userId = userId,
                        clientId = ibkrUserEntity.clientId,
                        host = config.host,
                        port = port,
                        orderHandlerService = IbkrOrderHandlerService(traderService, ibkrOrderRepository)
                    )

                    clientSession.start()

                    m_Sessions[userId] = clientSession
                }
                catch (e: Exception) {
                    m_Logger.info("$e")
                    throw e
                }
            }
        }
    }

    //===========================================================//

    fun getClientSession(userId: UUID): IbkrClientSession = runBlocking {
        val mutex = m_UserLocks[userId] ?: throw IllegalArgumentException("No active IBKR session for user with ID:{${userId}}")

        mutex.withLock {
            throwIfShuttingDown()
            val session = m_Sessions[userId] ?: throw IllegalArgumentException("No active IBKR session for user with ID:{${userId}}")
            if(!session.isActive) session.start()
            session
        }
    }

    //===========================================================//

    fun isActive(userId: UUID): Boolean = runBlocking {
        val mutex = m_UserLocks[userId] ?: throw IllegalArgumentException("No active IBKR session for user with ID:{${userId}}")

        mutex.withLock {
            throwIfShuttingDown()
            m_Sessions[userId]!!.isActive
        }
    }

    //===========================================================//

    fun disconnect(userId: UUID) = runBlocking {
        val mutex = m_UserLocks[userId] ?: throw IllegalArgumentException("No active IBKR session for user with ID:{${userId}}")

        mutex.withLock {
            throwIfShuttingDown()
            m_Sessions.remove(userId)!!.stop()
            m_UserLocks.remove(userId)
        }
    }

    //===========================================================//

    @PreDestroy
    fun shutdown() = runBlocking {
        m_UserLocks.values.forEach { it.lock() }
        m_IsShuttingDown.store(true)

        m_Sessions.values.forEach {
            try {
                it.stop()
            }
            catch (e: Exception) {
                m_Logger.info("$e")
            }
        }

        m_UserLocks.clear()
        m_Sessions.clear()

        m_Logger.info("IBKR session manager is shutdown successfully.")
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun throwIfShuttingDown() {
        if (m_IsShuttingDown.load()) throw IllegalStateException("IBKR session manager has already been shutdown.")
    }
}