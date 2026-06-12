package dam.a51812.moneto.data

import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.data.local.SavingDao
import dam.a51812.moneto.model.Saving
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SavingRepository(private val dao: SavingDao) {
    private val db = FirebaseFirestore.getInstance()

    fun getSavings(userId: String): Flow<List<Saving>> = dao.getAll(userId)

    suspend fun saveSaving(saving: Saving) {
        val s = if (saving.id.isEmpty()) saving.copy(id = UUID.randomUUID().toString()) else saving
        dao.upsert(s)
        syncToFirestore(s)
    }

    suspend fun deleteSaving(saving: Saving) {
        dao.delete(saving)
        db.collection("savings").document(saving.id).delete().await()
    }

    private suspend fun syncToFirestore(saving: Saving) {
        try {
            db.collection("savings").document(saving.id).set(saving).await()
            dao.markSynced(saving.id)
        } catch (_: Exception) {}
    }

    suspend fun syncPending() {
        dao.getUnsynced().forEach { syncToFirestore(it) }
    }
}
