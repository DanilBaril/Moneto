package dam.a51812.moneto.ui.screens.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.DebtType
import dam.a51812.moneto.model.FriendshipType
import dam.a51812.moneto.model.Visibility
import dam.a51812.moneto.model.parsedDeposits
import dam.a51812.moneto.model.parsedPayments
import dam.a51812.moneto.ui.Avatar
import dam.a51812.moneto.ui.categoryLabel

// Perfil de um amigo - mostra info conforme a visibilidade que o dono escolheu
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userId: String,
    onBack: () -> Unit,
    vm: ProfileViewModel = viewModel(factory = ProfileViewModelFactory(userId))
) {
    val profile by vm.profile.collectAsState()
    val isFriend by vm.isFriend.collectAsState()
    val friendship by vm.friendship.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val subs by vm.subscriptions.collectAsState()
    val savings by vm.savings.collectAsState()
    val debts by vm.debts.collectAsState()
    val myDebts by vm.myDebts.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(profile?.name ?: stringResource(R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
                }
            )
        }
    ) { padding ->
        profile?.let { user ->
            // o que pode ser visto: PUBLIC sempre, SHARED/CHEGADO so se amigo, PRIVATE nunca
            fun canSee(field: String) = when (user.visibilityOf(field)) {
                Visibility.PUBLIC -> true
                Visibility.SHARED -> isFriend
                Visibility.CHEGADO -> friendship?.type == FriendshipType.CHEGADO
                Visibility.PRIVATE -> false
            }

            val currency = user.currency
            val rows = mutableListOf<Pair<String, String>>()
            if (canSee("name")) rows.add(stringResource(R.string.name) to user.name)
            if (canSee("email")) rows.add(stringResource(R.string.email) to user.email)
            if (canSee("currency")) rows.add(stringResource(R.string.settings_currency) to currency)
            if (canSee("monthlyIncome")) rows.add(stringResource(R.string.settings_income) to "${user.monthlyIncome} $currency")

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // card de cabecalho com avatar
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(user.name, user.photoUrl)
                            Spacer(Modifier.height(12.dp))
                            rows.forEach { (label, value) ->
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                // saldo de dividas com esta pessoa (correspondencia pelo nome)
                val meus = myDebts.filter { it.personName == user.name }
                if (meus.isNotEmpty()) {
                    item {
                        ProfileSection(stringResource(R.string.debt_balance_with, user.name)) {
                            fun rem(d: dam.a51812.moneto.model.Debt) = (d.totalAmount - d.parsedPayments().sumOf { it.amount }).coerceAtLeast(0.0)
                            val toReceive = meus.filter { it.type == DebtType.A_RECEBER }.sumOf { rem(it) }
                            val toPay = meus.filter { it.type == DebtType.A_PAGAR }.sumOf { rem(it) }
                            val net = toReceive - toPay
                            Text(stringResource(R.string.debt_owes_you, String.format("%.2f", toReceive), currency), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(R.string.debt_you_owe, String.format("%.2f", toPay), currency), style = MaterialTheme.typography.bodyMedium)
                            if (net == 0.0) {
                                Text(stringResource(R.string.debt_all_settled), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            } else {
                                val label = if (net > 0) stringResource(R.string.debt_net_receive) else stringResource(R.string.debt_net_pay)
                                Text("$label: ${String.format("%.2f", kotlin.math.abs(net))} $currency", fontWeight = FontWeight.Bold,
                                    color = if (net > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // ultimas 5 despesas
                if (canSee("expenses")) {
                    item {
                        ProfileSection(stringResource(R.string.orcamento_expenses)) {
                            val recentes = expenses.sortedByDescending { it.date }.take(5)
                            if (recentes.isEmpty()) Text(stringResource(R.string.no_expenses), style = MaterialTheme.typography.bodySmall)
                            recentes.forEach { e ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(categoryLabel(e.category.name), style = MaterialTheme.typography.bodyMedium)
                                    Text("${String.format("%.2f", e.amount)} $currency", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // total mensal de subscricoes
                if (canSee("subscriptions")) {
                    item {
                        ProfileSection(stringResource(R.string.tab_subscricoes)) {
                            val total = subs.sumOf { it.monthlyValue() }
                            Text(stringResource(R.string.subs_monthly_total, String.format("%.2f", total), currency),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                // objetivos de poupanca e quanto ja foi poupado
                if (canSee("savings")) {
                    item {
                        ProfileSection(stringResource(R.string.poupancas_title)) {
                            if (savings.isEmpty()) Text(stringResource(R.string.no_savings), style = MaterialTheme.typography.bodySmall)
                            savings.forEach { s ->
                                val saved = s.parsedDeposits().sumOf { it.amount }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.name, style = MaterialTheme.typography.bodyMedium)
                                    Text("${String.format("%.2f", saved)} / ${String.format("%.2f", s.targetAmount)} $currency",
                                        style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // totais por liquidar de dividas
                if (canSee("debts")) {
                    item {
                        ProfileSection(stringResource(R.string.dividas_title)) {
                            fun remaining(type: DebtType) = debts.filter { it.type == type }
                                .sumOf { d -> (d.totalAmount - d.parsedPayments().sumOf { it.amount }).coerceAtLeast(0.0) }
                            Text("${stringResource(R.string.debt_to_pay)}: ${String.format("%.2f", remaining(DebtType.A_PAGAR))} $currency",
                                style = MaterialTheme.typography.bodyMedium)
                            Text("${stringResource(R.string.debt_to_receive)}: ${String.format("%.2f", remaining(DebtType.A_RECEBER))} $currency",
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                // botao para alternar o tipo de amizade e remover amigo
                friendship?.let { f ->
                    item {
                        Button(onClick = { vm.toggleType() }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (f.type == FriendshipType.AMIGO) R.string.profile_make_chegado else R.string.profile_make_amigo))
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { vm.removeFriend(onBack) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.profile_remove_friend))
                        }
                    }
                }

                // se nao e amigo, avisa que pode haver mais info partilhada
                if (!isFriend) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.padding(16.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(stringResource(R.string.profile_add_friend_info),
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        } ?: Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
    }
}

// card generico de uma seccao do perfil
@Composable
fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
