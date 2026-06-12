package dam.a51812.moneto.data

import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.data.local.ExpenseDao
import dam.a51812.moneto.model.Expense
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ExpenseRepository(private val dao: ExpenseDao) {
    private val db = FirebaseFirestore.getInstance()

    fun getExpenses(userId: String): Flow<List<Expense>> = dao.getAll(userId)

    suspend fun addExpense(expense: Expense) {
        val e = if (expense.id.isEmpty()) expense.copy(id = UUID.randomUUID().toString()) else expense
        dao.upsert(e)
        syncToFirestore(e)
    }

    suspend fun deleteExpense(expense: Expense) {
        dao.delete(expense)
        db.collection("expenses").document(expense.id).delete().await()
    }

    private suspend fun syncToFirestore(expense: Expense) {
        try {
            db.collection("expenses").document(expense.id).set(expense).await()
            dao.markSynced(expense.id)
        } catch (_: Exception) {}
    }

    // chamado quando volta online
    suspend fun syncPending() {
        dao.getUnsynced().forEach { syncToFirestore(it) }
    }
}
