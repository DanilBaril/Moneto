package dam.a51812.moneto.ui.screens.dividas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.data.DebtRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import dam.a51812.moneto.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class DividasViewModel(app: Application) : AndroidViewModel(app) {
    private val userRepo = UserRepository()
    private val debtRepo = DebtRepository(MonetoDatabase.get(app).debtDao())

    private val userId get() = userRepo.currentUserId ?: ""

    val user = userRepo.observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val debts = userRepo.observeCurrentUser()
        .flatMapLatest { u ->
            if (u == null) flowOf(emptyList())
            else debtRepo.getDebts(u.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // amigos aceites, para o picker ao criar divida
    val friends = userRepo.observeFriendships(userRepo.currentUserId ?: "")
        .map { list ->
            val ids = list.filter { it.status == FriendshipStatus.FRIEND }.map { it.otherId(userId) }
            if (ids.isEmpty()) emptyList() else userRepo.getFriends(ids)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addDebt(personName: String, amount: Double, type: DebtType, date: Long, note: String) {
        viewModelScope.launch {
            debtRepo.saveDebt(Debt(userId = userId, personName = personName, totalAmount = amount, type = type, date = date, note = note))
        }
    }

    fun deleteDebt(debt: Debt) {
        viewModelScope.launch { debtRepo.deleteDebt(debt) }
    }

    fun addPayment(debt: Debt, amount: Double) {
        viewModelScope.launch {
            val payments = debt.parsedPayments().toMutableList()
            payments.add(Payment(amount = amount, date = System.currentTimeMillis()))
            val json = JSONArray().apply {
                payments.forEach { put(JSONObject().put("amount", it.amount).put("date", it.date)) }
            }.toString()
            debtRepo.saveDebt(debt.copy(paymentsJson = json, synced = false))
        }
    }
}
