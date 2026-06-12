package dam.a51812.moneto.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Periodicity { MENSAL, ANUAL, SEMANAL }

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val name: String = "",
    val amount: Double = 0.0,
    val periodicity: Periodicity = Periodicity.MENSAL,
    val synced: Boolean = false,
    // null = desconta do disponivel, valor = gasto da categoria
    val expenseCategory: String? = null
) {
    // valor normalizado ao mes
    fun monthlyValue() = when (periodicity) {
        Periodicity.MENSAL -> amount
        Periodicity.ANUAL -> amount / 12
        Periodicity.SEMANAL -> amount * 4.33
    }
}
