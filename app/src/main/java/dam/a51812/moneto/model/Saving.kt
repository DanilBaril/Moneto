package dam.a51812.moneto.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SavingType { PESSOAL, EMERGENCIA, FERIAS, OUTRO }

@Entity(tableName = "savings")
data class Saving(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: SavingType = SavingType.OUTRO,
    val targetAmount: Double = 0.0,
    val deadline: Long? = null,
    val depositsJson: String = "[]",
    val synced: Boolean = false,
    // 0-100 para percentagem, -1 para "receber restos"
    val slider: Int = -1,
    // ordem de exibicao (drag-and-drop)
    val order: Int = 0
)

data class Deposit(
    val amount: Double,
    val date: Long
)

fun Saving.parsedDeposits(): List<Deposit> {
    return try {
        val arr = org.json.JSONArray(depositsJson)
        (0 until arr.length()).map {
            val obj = arr.getJSONObject(it)
            Deposit(amount = obj.getDouble("amount"), date = obj.getLong("date"))
        }
    } catch (_: Exception) { emptyList() }
}
