package dam.a51812.moneto.data

import com.google.firebase.firestore.FirebaseFirestore
import dam.a51812.moneto.data.local.SubscriptionDao
import dam.a51812.moneto.model.Subscription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SubscriptionRepository(private val dao: SubscriptionDao) {
    private val db = FirebaseFirestore.getInstance()

    fun getSubscriptions(userId: String): Flow<List<Subscription>> = dao.getAll(userId)

    suspend fun addSubscription(sub: Subscription) {
        val s = if (sub.id.isEmpty()) sub.copy(id = UUID.randomUUID().toString()) else sub
        dao.upsert(s)
        syncToFirestore(s)
    }

    suspend fun deleteSubscription(sub: Subscription) {
        dao.delete(sub)
        db.collection("subscriptions").document(sub.id).delete().await()
    }

    private suspend fun syncToFirestore(sub: Subscription) {
        try {
            db.collection("subscriptions").document(sub.id).set(sub).await()
            dao.markSynced(sub.id)
        } catch (_: Exception) {}
    }

    suspend fun syncPending() {
        dao.getUnsynced().forEach { syncToFirestore(it) }
    }
}
