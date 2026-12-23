package tradingapp.core.application.service.infrastructure.ibkr.broker.client

import com.ib.client.EClientSocket
import com.ib.client.EJavaSignal
import com.ib.client.EReader
import com.ib.client.protobuf.ErrorMessageProto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.exception.UnrecoverableStateException
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi

//===========================================================//
//===========================================================//

@OptIn(ExperimentalAtomicApi::class)
abstract class InteractiveBrokersClient : InteractiveBrokersClientInterfaceWrapper {
    //===========================================================//
    //===========================================================//
    // Protected Field(s)

    protected val m_ClientId: Int
    protected val m_IbkrGateway: InteractiveBrokersGatewayService

    protected lateinit var m_Client: EClientSocket

    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private lateinit var m_Signal: EJavaSignal
    private var m_Reader: EReader? = null
    private var m_ReaderThread: Thread? = null

    //===========================================================//

    private var m_State = AtomicReference(State.INACTIVE)
    private val m_ObjectMutex = Mutex()

    private val m_Logger = logger<InteractiveBrokersClient>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    abstract suspend fun isActive(): Boolean

    //===========================================================//

    open suspend fun start() {
        m_ObjectMutex.withLock {
            startWithoutLock()
        }
    }

    //===========================================================//

    open suspend fun stop() {
        m_ObjectMutex.withLock {
            stopWithoutLock()
        }
    }

    //===========================================================//

    open suspend fun restart() {
        m_ObjectMutex.withLock {
            stopWithoutLock()
            startWithoutLock()
        }
    }

    //===========================================================//
    //===========================================================//
    // IBKR Method(s)

    override fun errorProtoBuf(p0: ErrorMessageProto.ErrorMessage?) {
        if(p0 == null) {
            m_Logger.debug("Received invalid IBKR errorProtoBuf() message. Message: {}", p0)
            return
        }

        when(p0.errorCode) {
            // Informational status messages, so we are only debugging these.
            // Data farm OK, connecting or idle
            2104, 2106, 2107, 2108, 2119, 2158 -> m_Logger.debug("Status message in IBKR client with ID:{${m_ClientId}}, Code:{${p0.errorCode}}, Message: ${p0.errorMsg}")
            else -> m_Logger.error("Unhandled error in IBKR client with ID:{${m_ClientId}}, Error Code: {${p0.errorCode}}, Error Message: ${p0.errorMsg}")
        }
    }

    //===========================================================//
    //===========================================================//
    // Protected Method(s)

    protected open fun state(): State {
        return m_State.load()
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private fun startWithoutLock() {
        if(m_State.load() == State.ACTIVE) return

        // Connect to gateway
        try {
            m_Signal = EJavaSignal()
            m_Client = EClientSocket(this@InteractiveBrokersClient, m_Signal)

            m_Client.eConnect( m_IbkrGateway.host, m_IbkrGateway.port, m_ClientId)
            if(!m_Client.isConnected) throw IllegalStateException("Could not connect to IBKR Gateway.")

            startEReaderAndReaderThread()

            m_State.store(State.ACTIVE)
            m_Logger.debug("Connected to IBKR Gateway for client with ID:{$m_ClientId}")
            return
        }
        catch(e: Exception) {
            if(m_Client.isConnected) m_Client.eDisconnect()
            stopEReaderAndReaderThread()

            throw e
        }
    }

    //===========================================================//

    private fun stopWithoutLock() {
        if(m_State.load() == State.INACTIVE) return

        m_Client.eDisconnect()
        stopEReaderAndReaderThread()

        m_State.store(State.INACTIVE)
        m_Logger.debug("Disconnected from IBKR Gateway for client with ID:{$m_ClientId}")
    }

    //===========================================================//

    private fun startEReaderAndReaderThread() {
        val signal = m_Signal
        val reader = EReader(m_Client, signal)
        m_Reader = reader
        reader.start()
        m_ReaderThread = Thread.ofVirtual()
            .name("ibkr-client-reader-thread-{$m_ClientId}")
            .start {
                while(true) {
                    try {
                        signal.waitForSignal()
                        reader.processMsgs()
                    }
                    catch(_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        break
                    }
                    catch(e: Exception) {
                        // We don't restart the reader thread, we just throw.
                        throw UnrecoverableStateException(e)
                        /*
                        m_Logger.warn("Unexpected error in IBKR reader thread for client with ID:{$m_ClientId}.", e)
                        m_State.store(State.ERROR)
                        Thread.ofVirtual()
                            .name("ibkr-client-reader-thread-error-handler-{$m_ClientId}")
                            .start {
                                runBlocking {
                                    m_ObjectMutex.withLock {
                                        this@InteractiveBrokersClient.stopWithoutLock()
                                        this@InteractiveBrokersClient.startWithoutLock()
                                    }
                                }
                            }
                        break
                         */
                    }
                }
            }

        m_Logger.debug("IBKR reader thread started for client with ID:{$m_ClientId}")
    }

    //===========================================================//

    private fun stopEReaderAndReaderThread() {
        m_ReaderThread?.interrupt()
        m_ReaderThread = null
        m_Reader?.interrupt()
        m_Reader = null

        m_Logger.debug("IBKR reader thread stopped for client with ID:{$m_ClientId}")
    }

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(clientId: Int, ibkrGateway: InteractiveBrokersGatewayService) {
        this.m_ClientId = clientId
        this.m_IbkrGateway = ibkrGateway
    }

    //===========================================================//
    //===========================================================//
    // Helper Class(es)

    protected enum class State {
        INACTIVE,
        ACTIVE,
        ERROR
    }
}