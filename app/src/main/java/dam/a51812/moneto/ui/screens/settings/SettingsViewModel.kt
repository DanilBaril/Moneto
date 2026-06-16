package dam.a51812.moneto.ui.screens.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.data.CurrencyRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.model.User
import dam.a51812.moneto.model.normalizeCurrency
import dam.a51812.moneto.ui.screens.fluxo.getCurrentMonthKey
import dam.a51812.moneto.ui.screens.fluxo.getNextMonth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UserRepository()
    private val currencyRepo = CurrencyRepository(app)

    val user = repo.observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // atualiza as taxas em background para o cache estar fresco
        viewModelScope.launch { currencyRepo.refreshRates() }
    }

    // avanca o mes "atual" do user para testar coisas mensais
    fun advanceMonth() {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            val cur = u.currentMonth.ifBlank { getCurrentMonthKey() }
            repo.updateUser(u.copy(currentMonth = getNextMonth(cur)))
        }
    }

    fun save(name: String, currency: String, income: Double, fixed: Map<String, Double>, isPercent: Boolean, customCategories: List<String>, visibility: Map<String, String>, isPremium: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            // se ainda nao carregou usa um user novo com o id atual
            val u = user.value ?: User(id = repo.currentUserId ?: "")
            val oldCurrency = normalizeCurrency(u.currency)
            var inc = income
            var fx = fixed
            // se mudou de moeda converte os valores guardados, percentagens nao se convertem
            if (currency != oldCurrency) {
                inc = currencyRepo.convert(income, oldCurrency, currency)
                if (!isPercent) fx = fixed.mapValues { currencyRepo.convert(it.value, oldCurrency, currency) }
            }
            repo.updateUser(u.copy(name = name, currency = currency, monthlyIncome = inc, fixedExpenses = fx, budgetIsPercent = isPercent, customCategories = customCategories, visibility = visibility, isPremium = isPremium))
            onDone()
        }
    }

    fun deleteAccount(onDone: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repo.deleteAccount()
                onDone()
            } catch (e: Exception) {
                onError(e.message ?: "")
            }
        }
    }
}
