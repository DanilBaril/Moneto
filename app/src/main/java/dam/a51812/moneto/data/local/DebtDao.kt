package dam.a51812.moneto.data.local

import androidx.room.*
import dam.a51812.moneto.model.Debt
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts WHERE userId = :userId ORDER BY date DESC")
    fun getAll(userId: String): Flow<List<Debt>>

    @Query("SELECT * FROM debts WHERE synced = 0")
    suspend fun getUnsynced(): List<Debt>

    @Upsert
    suspend fun upsert(debt: Debt)

    @Delete
    suspend fun delete(debt: Debt)

    @Query("UPDATE debts SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}
