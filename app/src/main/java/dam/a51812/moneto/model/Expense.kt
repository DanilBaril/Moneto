package dam.a51812.moneto.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ExpenseCategory {
    ALIMENTACAO, SERVICOS, LAZER, IMPREVISTOS, OUTRO
}

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val amount: Double = 0.0,
    val category: ExpenseCategory = ExpenseCategory.OUTRO,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    val synced: Boolean = false
)
