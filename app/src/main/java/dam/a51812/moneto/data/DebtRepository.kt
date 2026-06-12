package dam.a51812.moneto.data

import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.data.local.DebtDao
import dam.a51812.moneto.model.Debt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class DebtRepository(private val dao: DebtDao) {
    private val db = FirebaseFirestore.getInstance()

    fun getDebts(userId: String): Flow<List<Debt>> = dao.getAll(userId)

    suspend fun saveDebt(debt: Debt) {
        val d = if (debt.id.isEmpty()) debt.copy(id = UUID.randomUUID().toString()) else debt
        dao.upsert(d)
        syncToFirestore(d)
    }

    suspend fun deleteDebt(debt: Debt) {
        dao.delete(debt)
        db.collection("debts").document(debt.id).delete().await()
    }

    private suspend fun syncToFirestore(debt: Debt) {
        try {
            db.collection("debts").document(debt.id).set(debt).await()
            dao.markSynced(debt.id)
        } catch (_: Exception) {}
    }

    suspend fun syncPending() {
        dao.getUnsynced().forEach { syncToFirestore(it) }
    }
}
