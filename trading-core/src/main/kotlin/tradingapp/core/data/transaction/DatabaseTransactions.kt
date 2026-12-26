package tradingapp.core.data.transaction

import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionOperations
import org.springframework.transaction.support.TransactionTemplate

class DatabaseTransactions(manager: PlatformTransactionManager) {
    //===========================================================//
    //===========================================================//
    // Private Method(s)

    private val m_ReadOnly: TransactionOperations = TransactionTemplate(manager).apply { isReadOnly = true }
    private val m_Write: TransactionOperations = TransactionTemplate(manager)
    private val m_NewWrite: TransactionOperations = TransactionTemplate(manager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    //===========================================================//
    //===========================================================//
    // Interface

    sealed interface Type {
        data object ReadOnly: Type
        data object Write: Type
        data object NewWrite:  Type
    }

    //===========================================================//

    fun transactional(type: Type): TransactionOperations = when (type) {
        Type.ReadOnly -> m_ReadOnly
        Type.Write -> m_Write
        Type.NewWrite -> m_NewWrite
    }
}