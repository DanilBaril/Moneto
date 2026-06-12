package dam.a51812.moneto.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DebtType { A_PAGAR, A_RECEBER }

@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val totalAmount: Double = 0.0,
    val type: DebtType = DebtType.A_PAGAR,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    // lista de pagamentos parciais serializada como JSON
    val paymentsJson: String = "[]",
    val synced: Boolean = false
)

data class Payment(
    val amount: Double,
    val date: Long
)

fun Debt.parsedPayments(): List<Payment> {
    return try {
        val arr = org.json.JSONArray(paymentsJson)
        (0 until arr.length()).map {
            val obj = arr.getJSONObject(it)
            Payment(amount = obj.getDouble("amount"), date = obj.getLong("date"))
        }
    } catch (_: Exception) { emptyList() }
}
