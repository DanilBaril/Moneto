package dam.a51812.moneto.ui.screens.poupancas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.R
import dam.a51812.moneto.data.SavingRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import dam.a51812.moneto.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray

class PoupancasViewModel(app: Application) : AndroidViewModel(app) {
    private val userRepo = UserRepository()
    private val savingRepo = SavingRepository(MonetoDatabase.get(app).savingDao())

    private val userId get() = userRepo.currentUserId ?: ""

    val user = userRepo.observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val savings = userRepo.observeCurrentUser()
        .flatMapLatest { u ->
            if (u == null) flowOf(emptyList())
            else savingRepo.getSavings(u.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addSaving(name: String, target: Double, type: SavingType, deadline: Long?) {
        viewModelScope.launch {
            val order = savings.value.maxOfOrNull { it.order }?.plus(1) ?: 0
            val slider = if (name == getApplication<Application>().getString(R.string.saving_default_name)) 50 else -1
            savingRepo.saveSaving(Saving(userId = userId, name = name, targetAmount = target, type = type, deadline = deadline, slider = slider, order = order))
        }
    }

    fun createDefaultSaving() {
        viewModelScope.launch {
            val order = savings.value.maxOfOrNull { it.order }?.plus(1) ?: 0
            val nomeDefault = getApplication<Application>().getString(R.string.saving_default_name)
            savingRepo.saveSaving(Saving(userId = userId, name = nomeDefault, type = SavingType.OUTRO, slider = 50, order = order))
        }
    }

    // troca a posicao de uma poupanca e regrava as ordens todas
    fun moveSaving(list: List<Saving>, from: Int, to: Int) {
        viewModelScope.launch {
            val l = list.toMutableList()
            val item = l.removeAt(from)
            l.add(to, item)
            l.forEachIndexed { i, s ->
                if (s.order != i) savingRepo.saveSaving(s.copy(order = i, synced = false))
            }
        }
    }

    fun deleteSaving(saving: Saving) {
        viewModelScope.launch { savingRepo.deleteSaving(saving) }
    }

    fun addDeposit(saving: Saving, amount: Double) {
        viewModelScope.launch {
            val deposits = saving.parsedDeposits().toMutableList()
            deposits.add(Deposit(amount = amount, date = System.currentTimeMillis()))
            val json = JSONArray().apply {
                deposits.forEach { put(org.json.JSONObject().put("amount", it.amount).put("date", it.date)) }
            }.toString()
            savingRepo.saveSaving(saving.copy(depositsJson = json, synced = false))
        }
    }

    fun updateSlider(saving: Saving, newSlider: Int) {
        viewModelScope.launch {
            savingRepo.saveSaving(saving.copy(slider = newSlider, synced = false))
        }
    }

    fun decreaseSavingBalance(amount: Double) {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            val newBalance = (u.savingBalance - amount).coerceAtLeast(0.0)
            userRepo.updateUser(u.copy(savingBalance = newBalance))
        }
    }

    fun autoDeposit(savingsList: List<Saving>, totalBalance: Double) {
        viewModelScope.launch {
            if (totalBalance <= 0 || savingsList.isEmpty()) return@launch

            val withPercent = savingsList.filter { it.slider in 0..100 }
            val withRests = savingsList.filter { it.slider == -1 }
            val totalPercent = withPercent.sumOf { it.slider }

            // se sobra % e nao ha poupancas em restos, divide a sobra pelas que existem
            val restAmount = if (totalPercent < 100) totalBalance * (100 - totalPercent) / 100.0 else 0.0
            val extraPerSaving = if (withRests.isEmpty() && restAmount > 0) restAmount / withPercent.size else 0.0

            withPercent.forEach { saving ->
                val amount = totalBalance * saving.slider / 100.0 + extraPerSaving
                addDeposit(saving, amount)
            }

            if (withRests.isNotEmpty() && restAmount > 0) {
                val perRest = restAmount / withRests.size
                withRests.forEach { saving ->
                    addDeposit(saving, perRest)
                }
            }

            val u = user.value ?: return@launch
            userRepo.updateUser(u.copy(savingBalance = 0.0))
        }
    }
}
