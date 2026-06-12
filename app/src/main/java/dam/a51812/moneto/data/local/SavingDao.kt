package dam.a51812.moneto.data.local

import androidx.room.*
import dam.a51812.moneto.model.Saving
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingDao {
    @Query("SELECT * FROM savings WHERE userId = :userId")
    fun getAll(userId: String): Flow<List<Saving>>

    @Query("SELECT * FROM savings WHERE synced = 0")
    suspend fun getUnsynced(): List<Saving>

    @Upsert
    suspend fun upsert(saving: Saving)

    @Delete
    suspend fun delete(saving: Saving)

    @Query("UPDATE savings SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}
