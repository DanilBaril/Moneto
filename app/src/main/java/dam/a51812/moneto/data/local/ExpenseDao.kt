package dam.a51812.moneto.data.local

import androidx.room.*
import dam.a51812.moneto.model.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY date DESC")
    fun getAll(userId: String): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE synced = 0")
    suspend fun getUnsynced(): List<Expense>

    @Upsert
    suspend fun upsert(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    @Query("UPDATE expenses SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String)
}
