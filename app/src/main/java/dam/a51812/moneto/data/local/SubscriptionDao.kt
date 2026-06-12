package dam.a51812.moneto.data.local

import androidx.room.*
import dam.a51812.moneto.model.Subscription
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions WHERE userId = :userId")
    fun getAll(userId: String): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions WHERE synced = 0")
    suspend fun getUnsynced(): List<Subscription>

    @Upsert
    suspend fun upsert(sub: Subscription)

    @Delete
    suspend fun delete(sub: Subscription)

    @Query("UPDATE subscriptions SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}
