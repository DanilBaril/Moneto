package dam.a51812.moneto.ui.screens.fluxo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import dam.a51812.moneto.BuildConfig
import dam.a51812.moneto.R
import dam.a51812.moneto.data.DebtRepository
import dam.a51812.moneto.data.ExpenseRepository
import dam.a51812.moneto.data.LocaleManager
import dam.a51812.moneto.data.SavingRepository
import dam.a51812.moneto.data.SubscriptionRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import dam.a51812.moneto.model.DebtType
import dam.a51812.moneto.model.parsedDeposits
import dam.a51812.moneto.model.parsedPayments
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// teto de geracoes de dicas por mes
const val DICAS_LIMIT = 20

data class DicasState(
    val dicas: List<String> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class DicasViewModel(app: Application) : AndroidViewModel(app) {
    private val userRepo = UserRepository()
    private val db = MonetoDatabase.get(app)
    private val expenseRepo = ExpenseRepository(db.expenseDao())
    private val subRepo = SubscriptionRepository(db.subscriptionDao())
    private val savingRepo = SavingRepository(db.savingDao())
    private val debtRepo = DebtRepository(db.debtDao())
    private val _state = MutableStateFlow(DicasState())
    val state = _state.asStateFlow()

    val limit = DICAS_LIMIT

    // se o user e premium, controla o acesso as dicas com IA
    val isPremium = userRepo.observeCurrentUser()
        .map { it?.isPremium ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // geracoes ja usadas este mes, reinicia quando muda o mes
    val used = userRepo.observeCurrentUser()
        .map { u ->
            val mes = getCurrentMonthKey()
            if (u?.dicasMonth == mes) u.dicasUsed else 0
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val gemini = GenerativeModel(
        modelName = "gemini-flash-latest",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    fun gerarDicas() {
        viewModelScope.launch {
            val ctx = LocaleManager.wrap(getApplication())
            val user = userRepo.observeCurrentUser().first()
            val uid = user?.id ?: return@launch
            if (!user.isPremium) { _state.value = DicasState(); return@launch }

            val mes = getCurrentMonthKey()
            val jaUsadas = if (user.dicasMonth == mes) user.dicasUsed else 0
            if (jaUsadas >= DICAS_LIMIT) {
                _state.value = DicasState(error = ctx.getString(R.string.dicas_limit_reached))
                return@launch
            }

            _state.value = DicasState(loading = true)
            try {
                val mesAtual = user.currentMonth.ifBlank { mes }
                val expenses = expenseRepo.getExpenses(uid).first()
                val subs = subRepo.getSubscriptions(uid).first()
                val savings = savingRepo.getSavings(uid).first()
                val debts = debtRepo.getDebts(uid).first()
                val cur = user.currency

                // gasto por categoria este mes vs orcamento
                val doMes = expenses.filter { getMonthKey(it.date) == mesAtual }
                val porCategoria = doMes.groupBy { it.category.name }.mapValues { it.value.sumOf { e -> e.amount } }
                val totalGasto = doMes.sumOf { it.amount }
                val subsTotal = subs.sumOf { it.monthlyValue() }
                val disponivel = user.monthlyIncome - totalGasto - subsTotal

                val orcamentoBloco = listOf("ALIMENTACAO", "SERVICOS", "LAZER", "IMPREVISTOS", "POUPAR").joinToString("\n") { cat ->
                    "- $cat: gasto ${String.format("%.2f", porCategoria[cat] ?: 0.0)} de orçamento ${String.format("%.2f", user.budgetOf(cat))} $cur"
                }
                val poupancasBloco = if (savings.isEmpty()) "nenhuma" else savings.joinToString("; ") { s ->
                    "${s.name} ${String.format("%.2f", s.parsedDeposits().sumOf { it.amount })}/${String.format("%.2f", s.targetAmount)} $cur"
                }
                val aPagar = debts.filter { it.type == DebtType.A_PAGAR }.sumOf { (it.totalAmount - it.parsedPayments().sumOf { p -> p.amount }).coerceAtLeast(0.0) }
                val aReceber = debts.filter { it.type == DebtType.A_RECEBER }.sumOf { (it.totalAmount - it.parsedPayments().sumOf { p -> p.amount }).coerceAtLeast(0.0) }

                val dados = ctx.getString(
                    R.string.dicas_data,
                    "${String.format("%.2f", user.monthlyIncome)} $cur",
                    "${String.format("%.2f", disponivel)} $cur",
                    orcamentoBloco,
                    "${String.format("%.2f", subsTotal)} $cur",
                    poupancasBloco,
                    "${String.format("%.2f", aPagar)} $cur",
                    "${String.format("%.2f", aReceber)} $cur"
                )
                val prompt = ctx.getString(R.string.dicas_prompt, cur, dados)

                val response = gemini.generateContent(prompt)
                val dicas = response.text?.lines()?.filter { it.isNotBlank() } ?: emptyList()
                _state.value = DicasState(dicas = dicas)
                // conta a geracao
                userRepo.updateUser(user.copy(dicasUsed = jaUsadas + 1, dicasMonth = mes))
            } catch (e: Exception) {
                _state.value = DicasState(error = ctx.getString(R.string.dicas_error, e.message ?: ""))
            }
        }
    }

    fun ignorarDica(dica: String) {
        _state.value = _state.value.copy(dicas = _state.value.dicas - dica)
    }
}
