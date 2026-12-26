package tradingapp.core.data.transaction

import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionOperations
import org.springframework.transaction.support.TransactionTemplate

class DatabaseTransactions(manager: PlatformTransactionManager) {
    private val readOnly: TransactionOperations = TransactionTemplate(manager).apply {
        isReadOnly = true
    }

    private val write: TransactionOperations = TransactionTemplate(manager)

    private val newWrite: TransactionOperations = TransactionTemplate(manager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    sealed interface Type {
        data object ReadOnly : Type
        data object Write : Type
        data object NewWrite : Type
    }

    fun transactional(type: Type): TransactionOperations = when (type) {
        Type.ReadOnly -> readOnly
        Type.Write -> write
        Type.NewWrite -> newWrite
    }
}