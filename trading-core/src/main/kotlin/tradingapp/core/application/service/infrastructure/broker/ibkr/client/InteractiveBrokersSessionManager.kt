package tradingapp.core.application.service.infrastructure.broker.ibkr.client

import jakarta.annotation.PreDestroy
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.api.config.IbkrConfig
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.order.InteractiveBrokersOrderHandlerService
import tradingapp.core.data.infrastructure.broker.ibkr.sql.user.IInteractiveBrokersUserRepository
import tradingapp.core.data.infrastructure.broker.ibkr.sql.user.InteractiveBrokersUserEntity
import tradingapp.core.data.repository.user.IUserRepository
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.withLock
import kotlin.concurrent.write

//===========================================================//
//===========================================================//

@Service
class InteractiveBrokersSessionManager(
    private val ibkrOrderHandlerService: InteractiveBrokersOrderHandlerService,
    private val ibkrUserRepository: IInteractiveBrokersUserRepository,
    private val userRepository: IUserRepository,
    private val config: IbkrConfig,
) {
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val HASH_ARRAY_SIZE: Int = 32

    private val m_Logger = logger<InteractiveBrokersSessionManager>()

    private val m_Sessions = ConcurrentHashMap<UUID, InteractiveBrokersClientSession>()
    private val m_UserLocks = Array(HASH_ARRAY_SIZE) { ReentrantLock() }
    private val m_SessionManagerLock = ReentrantReadWriteLock()

    private var m_IsShuttingDown: Boolean = false

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    @Transactional
    fun startClientSession(userId: UUID, port: Int) {
        if(port != 4001 && port != 4002) throw IllegalArgumentException("Invalid IBKR port specified, Specified Port:{$port}")

        m_SessionManagerLock.read {
            throwIfShuttingDown()
            val mutex = getLockFor(userId)

            mutex.withLock {
                // NOTE : This is not the best place for saving a new ibkrUser, but it stays for now.
                val clientSession = m_Sessions[userId] ?: run {
                    val ibkrUserEntity = ibkrUserRepository.getById(userId).getOrNull() ?: run {
                        val userEntity = userRepository.getById(userId).getOrThrow()
                        ibkrUserRepository.save(user = InteractiveBrokersUserEntity(
                            user = userEntity,
                            clientId = ibkrUserRepository.fetchNextId().getOrThrow()
                        )
                        ).getOrThrow()
                    }

                    val clientSession = InteractiveBrokersClientSession(
                        userId = userId,
                        clientId = ibkrUserEntity.clientId,
                        host = config.host,
                        port = port,
                        orderHandlerService = ibkrOrderHandlerService
                    )

                    m_Sessions[userId] = clientSession
                    clientSession
                }

                if(!clientSession.isActive()) clientSession.start()
            }
        }
    }

    //===========================================================//

    fun getClientSession(userId: UUID): InteractiveBrokersClientSession {
        m_SessionManagerLock.read {
            throwIfShuttingDown()
            val mutex = getLockFor(userId)

            return mutex.withLock {
                val session = m_Sessions[userId] ?: throw IllegalArgumentException("No active IBKR session for user with ID:{${userId}}")
                if(!session.isActive()) throw IllegalStateException("IBKR session is not active for user with ID:{${userId}}")
                session
            }
        }
    }

    //===========================================================//

    fun isActive(userId: UUID): Boolean {
        m_SessionManagerLock.read {
            throwIfShuttingDown()
            val mutex = getLockFor(userId)

            return mutex.withLock {
                m_Sessions[userId]?.isActive() == true
            }
        }
    }

    //===========================================================//

    fun disconnect(userId: UUID) {
        m_SessionManagerLock.read {
            val mutex = getLockFor(userId)

            mutex.withLock {
                throwIfShuttingDown()
                m_Sessions.remove(userId)!!.stop()
            }
        }
    }

    //===========================================================//

    @PreDestroy
    @Deprecated(
        message = "This method is managed exclusively by the Spring container lifecycle and must not be called manually.",
        level = DeprecationLevel.ERROR
    )
    fun shutdown() {
        m_SessionManagerLock.write {
            m_IsShuttingDown = true

            m_Sessions.values.forEach {
                try {
                    it.stop()
                }
                catch (e: Exception) {
                    m_Logger.warn("IBKR session manager received unexpected exception, during shutdown of client session with user ID:{${it.userId}}.", e)
                }
            }

            m_Sessions.clear()

            m_Logger.info("IBKR session manager is shutdown successfully.")
        }
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun throwIfShuttingDown() {
        if (m_IsShuttingDown) throw IllegalStateException("IBKR session manager has already been shutdown.")
    }

    //===========================================================//

    private fun getLockFor(userId: UUID): ReentrantLock {
        val index = Math.floorMod(userId.hashCode(), m_UserLocks.size)
        return m_UserLocks[index]
    }
}