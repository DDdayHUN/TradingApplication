package tradingapp.core.application.service.infrastructure.ibkr.broker.client

import com.ib.client.EClientSocket
import com.ib.client.EJavaSignal
import com.ib.client.EReader
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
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

    open suspend fun start() {
        m_ObjectMutex.withLock {
            if(m_State.load() == State.ACTIVE) return

            // Connect to gateway
            try {
                m_Signal = EJavaSignal()
                m_Client = EClientSocket(this@InteractiveBrokersClient, m_Signal)

                m_Client.eConnect( m_IbkrGateway.host, m_IbkrGateway.port, m_ClientId)
                if(!m_Client.isConnected) throw IllegalStateException("Could not connect to IBKR Gateway.")

                startEReaderAndReaderThread()

                m_State.store(State.ACTIVE)
                return
            }
            catch(e: Exception) {
                if(m_Client.isConnected) m_Client.eDisconnect()
                stopEReaderAndReaderThread()

                throw e
            }
        }
    }

    //===========================================================//

    open suspend fun isActive(): Boolean {
        m_ObjectMutex.withLock {
            return m_State.load() == State.ACTIVE
        }
    }

    //===========================================================//

    open suspend fun stop() {
        m_ObjectMutex.withLock {
            if(m_State.load() == State.INACTIVE) return

            m_Client.eDisconnect()
            stopEReaderAndReaderThread()

            m_State.store(State.INACTIVE)
        }
    }

    //===========================================================//
    //===========================================================//
    // Private Method(s)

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
                        m_Logger.warn("Unexpected error in IBKR reader thread for client with ID:{$m_ClientId}.", e)
                        m_State.store(State.ERROR)
                        Thread.ofVirtual()
                            .name("ibkr-client-reader-thread-error-handler-{$m_ClientId}")
                            .start {
                                runBlocking {
                                    this@InteractiveBrokersClient.stop()
                                }
                            }
                        break
                    }
                }
            }
    }

    //===========================================================//

    private fun stopEReaderAndReaderThread() {
        m_ReaderThread?.interrupt()
        m_ReaderThread = null
        m_Reader?.interrupt()
        m_Reader = null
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