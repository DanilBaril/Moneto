@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.dividas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dam.a51812.moneto.ui.IconBubble
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Debt
import dam.a51812.moneto.model.DebtType
import dam.a51812.moneto.model.User
import dam.a51812.moneto.model.parsedPayments
import dam.a51812.moneto.ui.screens.poupancas.formatDate
import dam.a51812.moneto.ui.screens.poupancas.parseDate
import kotlinx.coroutines.launch

// quanto falta pagar/receber numa divida
fun Debt.remaining() = (totalAmount - parsedPayments().sumOf { it.amount }).coerceAtLeast(0.0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DividasScreen(modifier: Modifier = Modifier, vm: DividasViewModel = viewModel()) {
    val debts by vm.debts.collectAsState()
    val user by vm.user.collectAsState()
    val friends by vm.friends.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var selectedDebt by remember { mutableStateOf<Debt?>(null) }
    val pagerState = rememberPagerState(pageCount = { 3 })
    val tabIndex = pagerState.currentPage
    val scope = rememberCoroutineScope()
    // vista por pessoa, nenhuma subtab fica selecionada
    var byPerson by remember { mutableStateOf(false) }
    var selectedPerson by remember { mutableStateOf<String?>(null) }

    val pessoal = user?.monthlyHistory ?: emptyMap()
    val criticos = user?.criticalHistory ?: emptyMap()
    val aPagar = debts.filter { it.type == DebtType.A_PAGAR }
    val aReceber = debts.filter { it.type == DebtType.A_RECEBER }
    val currency = user?.currency ?: "€"

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dividas_title), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) },
                actions = {
                    // alterna a vista por pessoa
                    IconButton(onClick = { byPerson = !byPerson; selectedPerson = null }) {
                        Icon(Icons.Default.Group, stringResource(R.string.debt_by_person),
                            tint = if (byPerson) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, stringResource(R.string.add))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            // na vista por pessoa nenhuma tab fica selecionada (sem indicador)
            TabRow(selectedTabIndex = if (byPerson) 0 else tabIndex) {
                Tab(selected = !byPerson && tabIndex == 0, onClick = { byPerson = false; scope.launch { pagerState.animateScrollToPage(0) } }, text = { Text(stringResource(R.string.debt_to_pay)) })
                Tab(selected = !byPerson && tabIndex == 1, onClick = { byPerson = false; scope.launch { pagerState.animateScrollToPage(1) } }, text = { Text(stringResource(R.string.debt_to_receive)) })
                Tab(selected = !byPerson && tabIndex == 2, onClick = { byPerson = false; scope.launch { pagerState.animateScrollToPage(2) } }, text = { Text(stringResource(R.string.personal_debt)) })
            }
            if (byPerson) {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val person = selectedPerson
                    if (person == null) {
                        // lista de pessoas com saldo liquido
                        val nomes = debts.map { it.personName }.distinct().sorted()
                        if (nomes.isEmpty()) item { Text(stringResource(R.string.no_history)) }
                        items(nomes) { nome ->
                            PersonCard(nome, debts, currency) { selectedPerson = nome }
                        }
                    } else {
                        item {
                            TextButton(onClick = { selectedPerson = null }) { Text(stringResource(R.string.back)) }
                        }
                        item { PersonBalance(person, debts, currency) }
                        items(debts.filter { it.personName == person }) { debt ->
                            DebtCard(debt, currency, onDelete = { vm.deleteDebt(debt) }, onPagar = { selectedDebt = debt })
                        }
                    }
                }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (page) {
                            0 -> items(aPagar) { debt ->
                                DebtCard(debt, currency, onDelete = { vm.deleteDebt(debt) }, onPagar = { selectedDebt = debt })
                            }
                            1 -> items(aReceber) { debt ->
                                DebtCard(debt, currency, onDelete = { vm.deleteDebt(debt) }, onPagar = { selectedDebt = debt })
                            }
                            2 -> {
                                // meses com registo mal poupado ou critico
                                val meses = (pessoal.keys + criticos.keys).toList().sortedDescending()
                                items(meses) { mes ->
                                    val balance = pessoal[mes]
                                    val positivo = (balance ?: 0.0) > 0 && criticos[mes] == null
                                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            IconBubble(
                                                if (positivo) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                                color = if (positivo) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                                iconColor = if (positivo) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(mes, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                balance?.let { b ->
                                                    val label = if (b > 0) stringResource(R.string.saved_extra) else stringResource(R.string.badly_saved)
                                                    Text("$label: ${if (b > 0) "+" else ""}${String.format("%.2f", b)} $currency",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (b > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                                }
                                                criticos[mes]?.let { critico ->
                                                    Text("${stringResource(R.string.critical_value)}: ${String.format("%.2f", critico)} $currency",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (meses.isEmpty()) item { Text(stringResource(R.string.no_history), style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddDebtDialog(
            friends = friends,
            onDismiss = { showAdd = false },
            onConfirm = { person, amount, type, date, note ->
                vm.addDebt(person, amount, type, date, note)
                showAdd = false
            }
        )
    }

    selectedDebt?.let { debt ->
        PagamentoDialog(
            debt = debt,
            currency = currency,
            onDismiss = { selectedDebt = null },
            onConfirm = { amount ->
                vm.addPayment(debt, amount)
                selectedDebt = null
            }
        )
    }
}

// card de uma pessoa na lista, mostra o saldo liquido
@Composable
fun PersonCard(name: String, debts: List<Debt>, currency: String, onClick: () -> Unit) {
    val net = debts.filter { it.personName == name }.sumOf {
        if (it.type == DebtType.A_RECEBER) it.remaining() else -it.remaining()
    }
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }, elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Default.Person)
            Spacer(Modifier.width(12.dp))
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            NetText(net, currency)
        }
    }
}

// resumo do saldo com uma pessoa: o que deve, o que tens a receber e o liquido
@Composable
fun PersonBalance(name: String, debts: List<Debt>, currency: String) {
    val meus = debts.filter { it.personName == name }
    val toReceive = meus.filter { it.type == DebtType.A_RECEBER }.sumOf { it.remaining() }
    val toPay = meus.filter { it.type == DebtType.A_PAGAR }.sumOf { it.remaining() }
    val net = toReceive - toPay
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(stringResource(R.string.debt_owes_you, String.format("%.2f", toReceive), currency), color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(stringResource(R.string.debt_you_owe, String.format("%.2f", toPay), currency), color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(4.dp))
            if (net == 0.0) {
                Text(stringResource(R.string.debt_all_settled), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            } else {
                val label = if (net > 0) stringResource(R.string.debt_net_receive) else stringResource(R.string.debt_net_pay)
                Text("$label: ${String.format("%.2f", kotlin.math.abs(net))} $currency", fontWeight = FontWeight.Bold,
                    color = if (net > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
        }
    }
}

// texto do saldo liquido com cor conforme positivo/negativo
@Composable
fun NetText(net: Double, currency: String) {
    when {
        net > 0 -> Text("+${String.format("%.2f", net)} $currency", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        net < 0 -> Text("${String.format("%.2f", net)} $currency", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        else -> Text("0.00 $currency", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DebtCard(debt: Debt, currency: String, onDelete: () -> Unit, onPagar: () -> Unit) {
    val payments = debt.parsedPayments()
    val paid = payments.sumOf { it.amount }
    val remaining = (debt.totalAmount - paid).coerceAtLeast(0.0)
    val liquidada = paid >= debt.totalAmount
    val ratio = if (debt.totalAmount > 0) (paid / debt.totalAmount).coerceIn(0.0, 1.0) else 0.0

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBubble(Icons.Default.Person,
                    color = if (liquidada) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    iconColor = if (liquidada) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(debt.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(formatDate(debt.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (debt.note.isNotBlank()) Text(debt.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    TextButton(onClick = onPagar) { Text(stringResource(R.string.pay)) }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.debt_total, String.format("%.2f", debt.totalAmount), currency), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.debt_paid, String.format("%.2f", paid), currency), style = MaterialTheme.typography.bodyMedium)
            if (liquidada) {
                Text(stringResource(R.string.debt_settled), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            } else {
                Text(stringResource(R.string.debt_remaining, String.format("%.2f", remaining), currency),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ratio.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun AddDebtDialog(
    friends: List<User>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, DebtType, Long, String) -> Unit
) {
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DebtType.A_PAGAR) }
    var dateStr by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var friendsOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debt_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // escolher um amigo preenche o nome, ou escreve-se uma entidade qualquer
                if (friends.isNotEmpty()) {
                    ExposedDropdownMenuBox(expanded = friendsOpen, onExpandedChange = { friendsOpen = it }) {
                        OutlinedTextField(
                            value = "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.debt_pick_friend)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(friendsOpen) },
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = friendsOpen, onDismissRequest = { friendsOpen = false }) {
                            friends.forEach { f ->
                                DropdownMenuItem(text = { Text(f.name) }, onClick = { person = f.name; friendsOpen = false })
                            }
                        }
                    }
                }
                OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text(stringResource(R.string.debt_person)) })
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = if (type == DebtType.A_PAGAR) stringResource(R.string.debt_to_pay) else stringResource(R.string.debt_to_receive),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.debt_to_pay)) }, onClick = { type = DebtType.A_PAGAR; expanded = false })
                        DropdownMenuItem(text = { Text(stringResource(R.string.debt_to_receive)) }, onClick = { type = DebtType.A_RECEBER; expanded = false })
                    }
                }
                OutlinedTextField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = { Text(stringResource(R.string.debt_date_hint)) }
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.note_optional)) })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = amount.replace(',', '.').toDoubleOrNull()
                when {
                    person.isBlank() -> error = context.getString(R.string.err_person_required)
                    v == null || v <= 0 -> error = context.getString(R.string.err_amount_invalid)
                    else -> {
                        val date = parseDate(dateStr) ?: System.currentTimeMillis()
                        onConfirm(person, v, type, date, note)
                    }
                }
            }) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun PagamentoDialog(
    debt: Debt,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debt_payment_title, debt.personName)) },
        text = {
            Column {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount_currency, currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = amount.replace(',', '.').toDoubleOrNull()
                if (v == null || v <= 0) error = context.getString(R.string.err_amount_invalid) else onConfirm(v)
            }) { Text(stringResource(R.string.register_btn)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
