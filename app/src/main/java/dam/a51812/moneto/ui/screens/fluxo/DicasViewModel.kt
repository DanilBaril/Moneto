package dam.a51812.moneto.ui.screens.fluxo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import dam.a51812.moneto.BuildConfig
import dam.a51812.moneto.R
import dam.a51812.moneto.data.ExpenseRepository
import dam.a51812.moneto.data.LocaleManager
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DicasState(
    val dicas: List<String> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class DicasViewModel(app: Application) : AndroidViewModel(app) {
    private val userRepo = UserRepository()
    private val expenseRepo = ExpenseRepository(MonetoDatabase.get(app).expenseDao())
    private val _state = MutableStateFlow(DicasState())
    val state = _state.asStateFlow()

    private val gemini = GenerativeModel(
        modelName = "gemini-flash-latest",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    fun gerarDicas() {
        viewModelScope.launch {
            _state.value = DicasState(loading = true)
            try {
                val user = userRepo.observeCurrentUser().first()
                val uid = user?.id ?: return@launch
                val expenses = expenseRepo.getExpenses(uid).first()
                val totalGasto = expenses.sumOf { it.amount }
                val gastosPorCategoria = expenses.groupBy { it.category }
                    .mapValues { it.value.sumOf { e -> e.amount } }
                    .entries.joinToString { "${it.key}: ${String.format("%.2f", it.value)}${user.currency}" }

                // usa o contexto com o locale escolhido nas settings
                val localizedCtx = LocaleManager.wrap(getApplication())
                val prompt = localizedCtx.getString(
                    R.string.dicas_prompt,
                    "${user.monthlyIncome}${user.currency}",
                    "${String.format("%.2f", totalGasto)}${user.currency}",
                    gastosPorCategoria
                )

                val response = gemini.generateContent(prompt)
                val dicas = response.text?.lines()?.filter { it.isNotBlank() } ?: emptyList()
                _state.value = DicasState(dicas = dicas)
            } catch (e: Exception) {
                _state.value = DicasState(error = getApplication<Application>().getString(R.string.dicas_error, e.message ?: ""))
            }
        }
    }

    fun ignorarDica(dica: String) {
        _state.value = _state.value.copy(dicas = _state.value.dicas - dica)
    }
}
