package dam.a51812.moneto.model

import com.google.firebase.firestore.PropertyName

// niveis de visibilidade de um campo do perfil
enum class Visibility { PUBLIC, SHARED, CHEGADO, PRIVATE }

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val currency: String = "EUR",
    val monthlyIncome: Double = 0.0,
    val fixedExpenses: Map<String, Double> = emptyMap(),
    val friendIds: List<String> = emptyList(),
    val visibility: Map<String, String> = emptyMap(),
    // YYYY-MM -> saldo do mes (positivo ou negativo vs orcamento)
    val monthlyHistory: Map<String, Double> = emptyMap(),
    // saldo acumulado de poupancas "Poupar"
    val savingBalance: Double = 0.0,
    // categorias de despesas fixas criadas pelo user
    val customCategories: List<String> = emptyList(),
    // rendimento extra que so conta num mes
    val monthlyExtra: Double = 0.0,
    val monthlyExtraMonth: String = "",
    // mes "atual" para testes, vazio usa o real
    val currentMonth: String = "",
    // despesas por categoria em percentagem do rendimento (true) ou valores fixos (false)
    val budgetIsPercent: Boolean = true,
    // ordem das categorias no orcamento
    val categoryOrder: List<String> = emptyList(),
    // valor ja tirado do Poupar este mes para cobrir disponivel negativo
    val monthlyPouparUsed: Double = 0.0,
    // disponivel negativo este mes mesmo depois de esvaziar o Poupar
    val monthlyNegativeBalance: Double = 0.0,
    // ultimo mes processado pela logica de inicio/fim de mes
    val lastProcessedMonth: String = "",
    // YYYY-MM -> valor critico (disponivel negativo no fim do mes)
    val criticalHistory: Map<String, Double> = emptyMap(),
    // premium simulado, desbloqueia as dicas com IA
    // @PropertyName forca o nome do campo, senao o firestore grava "premium" e nunca le de volta
    @get:PropertyName("isPremium") @set:PropertyName("isPremium")
    var isPremium: Boolean = false,
    // url da foto de perfil no firebase storage
    val photoUrl: String = "",
    // modo dev, ativa o botao de avancar mes. ativa-se com 10 toques no titulo
    @get:PropertyName("isDev") @set:PropertyName("isDev")
    var isDev: Boolean = false,
    // geracoes de dicas usadas no mes e o mes a que pertencem, para limitar uso
    val dicasUsed: Int = 0,
    val dicasMonth: String = ""
) {
    // orcamento de uma categoria em valor absoluto
    fun budgetOf(cat: String): Double {
        val v = fixedExpenses[cat] ?: 0.0
        return if (budgetIsPercent) monthlyIncome * v / 100 else v
    }

    fun totalBudget() = fixedExpenses.keys.sumOf { budgetOf(it) }

    // nivel de um campo, com defaults caso ainda nao esteja definido
    fun visibilityOf(field: String): Visibility {
        val v = visibility[field]
        if (v != null) return Visibility.valueOf(v)
        return when (field) {
            "monthlyIncome" -> Visibility.PRIVATE
            "currency" -> Visibility.SHARED
            // seccoes financeiras so para amigos por default
            "expenses", "subscriptions", "savings", "debts" -> Visibility.SHARED
            else -> Visibility.PUBLIC // name, email
        }
    }
}

// campos do perfil que podem ter visibilidade configuravel
val PROFILE_FIELDS = listOf("name", "email", "currency", "monthlyIncome", "expenses", "subscriptions", "savings", "debts")
