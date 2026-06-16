package dam.a51812.moneto.ui.screens.fluxo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dam.a51812.moneto.data.ExpenseRepository
import dam.a51812.moneto.data.SubscriptionRepository
import dam.a51812.moneto.data.UserRepository
import dam.a51812.moneto.data.local.MonetoDatabase
import dam.a51812.moneto.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class FluxoViewModel(app: Application) : AndroidViewModel(app) {
    private val userRepo = UserRepository()
    private val db = MonetoDatabase.get(app)
    private val expenseRepo = ExpenseRepository(db.expenseDao())
    private val subRepo = SubscriptionRepository(db.subscriptionDao())

    private val userId get() = userRepo.currentUserId ?: ""

    // pedidos de amizade recebidos a espera de resposta
    val pendingFriendRequests: StateFlow<Int> = userRepo.observeFriendships(userId)
        .map { list -> list.count { it.status == FriendshipStatus.PENDING && it.toId == userId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val user: StateFlow<User?> = userRepo.observeCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val expenses: StateFlow<List<Expense>> = userRepo.observeCurrentUser()
        .flatMapLatest { u ->
            if (u == null) flowOf(emptyList())
            else expenseRepo.getExpenses(u.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<Subscription>> = userRepo.observeCurrentUser()
        .flatMapLatest { u ->
            if (u == null) flowOf(emptyList())
            else subRepo.getSubscriptions(u.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // reage a mudancas de mes e a despesas que deixam o disponivel negativo
        viewModelScope.launch {
            combine(user, expenses, subscriptions) { u, e, s -> Triple(u, e, s) }.collect { (u, e, s) ->
                if (u == null) return@collect
                if (processMonth(u)) return@collect
                checkPouparTransfer(u, e, s)
            }
        }
    }

    // fecha o mes anterior quando o mes atual muda, devolve true se escreveu
    private suspend fun processMonth(u: User): Boolean {
        val mes = u.currentMonth.ifBlank { getCurrentMonthKey() }
        if (u.lastProcessedMonth == mes) return false
        // primeira vez, so marca o mes sem fechar nada
        if (u.lastProcessedMonth.isBlank()) {
            userRepo.updateUser(u.copy(lastProcessedMonth = mes))
            return true
        }
        val fechado = u.lastProcessedMonth
        // o que sobrou no Poupar vai para o saldo acumulado
        val pouparFinal = u.budgetOf("POUPAR") - u.monthlyPouparUsed
        val history = u.monthlyHistory.toMutableMap()
        if (u.monthlyPouparUsed > 0) history[fechado] = -u.monthlyPouparUsed // valor mal poupado
        val criticos = u.criticalHistory.toMutableMap()
        if (u.monthlyNegativeBalance < 0) criticos[fechado] = u.monthlyNegativeBalance // valor critico
        userRepo.updateUser(u.copy(
            savingBalance = u.savingBalance + pouparFinal,
            monthlyHistory = history,
            criticalHistory = criticos,
            monthlyPouparUsed = 0.0,
            monthlyNegativeBalance = 0.0,
            lastProcessedMonth = mes
        ))
        return true
    }

    // se o disponivel ficou negativo vai buscar ao Poupar automaticamente
    private suspend fun checkPouparTransfer(u: User, exps: List<Expense>, subs: List<Subscription>) {
        val mes = u.currentMonth.ifBlank { getCurrentMonthKey() }
        val pouparMax = u.budgetOf("POUPAR")
        val gasto = exps.filter { getMonthKey(it.date) == mes }.sumOf { it.amount }
        val totalSubs = subs.sumOf { it.monthlyValue() }
        val extra = if (u.monthlyExtraMonth == mes) u.monthlyExtra else 0.0
        // disponivel ja com o Poupar descontado no inicio do mes
        val raw = u.monthlyIncome + extra - gasto - totalSubs - pouparMax
        val usado = (-raw).coerceIn(0.0, pouparMax)
        val negativo = (raw + usado).coerceAtMost(0.0)
        if (usado != u.monthlyPouparUsed || negativo != u.monthlyNegativeBalance) {
            userRepo.updateUser(u.copy(monthlyPouparUsed = usado, monthlyNegativeBalance = negativo))
        }
    }

    fun addExpense(amount: Double, category: ExpenseCategory, note: String) {
        viewModelScope.launch {
            // se o mes da app foi avancado (botao DEV) a despesa tem de cair nesse mes
            val mes = user.value?.currentMonth ?: ""
            val date = if (mes.isBlank() || mes == getCurrentMonthKey()) System.currentTimeMillis() else monthKeyToTimestamp(mes)
            expenseRepo.addExpense(Expense(userId = userId, amount = amount, category = category, note = note, date = date))
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch { expenseRepo.deleteExpense(expense) }
    }

    fun addSubscription(name: String, amount: Double, periodicity: Periodicity, category: String?) {
        viewModelScope.launch {
            subRepo.addSubscription(Subscription(userId = userId, name = name, amount = amount, periodicity = periodicity, expenseCategory = category))
        }
    }

    fun deleteSubscription(sub: Subscription) {
        viewModelScope.launch { subRepo.deleteSubscription(sub) }
    }

    fun updateIncome(income: Double) {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            userRepo.updateUser(u.copy(monthlyIncome = income))
        }
    }

    fun addMonthlyExtra(amount: Double, monthKey: String) {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            // se ja havia extra neste mes soma, senao recomeca
            val base = if (u.monthlyExtraMonth == monthKey) u.monthlyExtra else 0.0
            userRepo.updateUser(u.copy(monthlyExtra = base + amount, monthlyExtraMonth = monthKey))
        }
    }

    // reordena as categorias do orcamento
    fun moveCategory(cats: List<String>, from: Int, to: Int) {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            val l = cats.toMutableList()
            val item = l.removeAt(from)
            l.add(to, item)
            userRepo.updateUser(u.copy(categoryOrder = l))
        }
    }

    fun updateFixedExpenses(fixedExpenses: Map<String, Double>) {
        viewModelScope.launch {
            val u = user.value ?: return@launch
            userRepo.updateUser(u.copy(fixedExpenses = fixedExpenses))
        }
    }

    // liga/desliga o modo dev na conta atual (10 toques no titulo)
    fun toggleDev(): Boolean {
        val u = user.value ?: return false
        val novo = !u.isDev
        viewModelScope.launch { userRepo.updateUser(u.copy(isDev = novo)) }
        return novo
    }
}
