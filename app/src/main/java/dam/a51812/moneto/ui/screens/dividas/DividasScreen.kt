@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.dividas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Debt
import dam.a51812.moneto.model.DebtType
import dam.a51812.moneto.model.parsedPayments
import dam.a51812.moneto.ui.screens.poupancas.formatDate
import dam.a51812.moneto.ui.screens.poupancas.parseDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DividasScreen(modifier: Modifier = Modifier, vm: DividasViewModel = viewModel()) {
    val debts by vm.debts.collectAsState()
    val user by vm.user.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var selectedDebt by remember { mutableStateOf<Debt?>(null) }
    var tabIndex by remember { mutableIntStateOf(0) }

    val pessoal = user?.monthlyHistory ?: emptyMap()
    val criticos = user?.criticalHistory ?: emptyMap()
    val aPagar = debts.filter { it.type == DebtType.A_PAGAR }
    val aReceber = debts.filter { it.type == DebtType.A_RECEBER }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.dividas_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, stringResource(R.string.add))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(stringResource(R.string.personal_debt)) })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(stringResource(R.string.debt_to_pay)) })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(stringResource(R.string.debt_to_receive)) })
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        // meses com registo mal poupado ou critico
                        val meses = (pessoal.keys + criticos.keys).toList().sortedDescending()
                        items(meses) { mes ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(mes, style = MaterialTheme.typography.labelMedium)
                                    pessoal[mes]?.let { balance ->
                                        val label = if (balance > 0) stringResource(R.string.saved_extra) else stringResource(R.string.badly_saved)
                                        Text("$label: ${if (balance > 0) "+" else ""}${String.format("%.2f", balance)} ${user?.currency ?: "€"}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (balance > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                    }
                                    criticos[mes]?.let { critico ->
                                        Text("${stringResource(R.string.critical_value)}: ${String.format("%.2f", critico)} ${user?.currency ?: "€"}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        if (meses.isEmpty()) {
                            item { Text(stringResource(R.string.no_history), style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                    1 -> {
                        items(aPagar) { debt ->
                            DebtCard(
                                debt = debt,
                                currency = user?.currency ?: "€",
                                onDelete = { vm.deleteDebt(debt) },
                                onPagar = { selectedDebt = debt }
                            )
                        }
                    }
                    2 -> {
                        items(aReceber) { debt ->
                            DebtCard(
                                debt = debt,
                                currency = user?.currency ?: "€",
                                onDelete = { vm.deleteDebt(debt) },
                                onPagar = { selectedDebt = debt }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddDebtDialog(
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
            currency = user?.currency ?: "€",
            onDismiss = { selectedDebt = null },
            onConfirm = { amount ->
                vm.addPayment(debt, amount)
                selectedDebt = null
            }
        )
    }
}

@Composable
fun DebtCard(debt: Debt, currency: String, onDelete: () -> Unit, onPagar: () -> Unit) {
    val payments = debt.parsedPayments()
    val paid = payments.sumOf { it.amount }
    val remaining = (debt.totalAmount - paid).coerceAtLeast(0.0)
    val liquidada = paid >= debt.totalAmount
    val ratio = if (debt.totalAmount > 0) (paid / debt.totalAmount).coerceIn(0.0, 1.0) else 0.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(debt.personName, style = MaterialTheme.typography.titleMedium)
                    Text(formatDate(debt.date), style = MaterialTheme.typography.labelSmall)
                    if (debt.note.isNotBlank()) Text(debt.note, style = MaterialTheme.typography.bodySmall)
                }
                Row {
                    TextButton(onClick = onPagar) { Text(stringResource(R.string.pay)) }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.debt_total, String.format("%.2f", debt.totalAmount), currency))
            Text(stringResource(R.string.debt_paid, String.format("%.2f", paid), currency))
            if (liquidada) {
                Text(stringResource(R.string.debt_settled), color = MaterialTheme.colorScheme.primary)
            } else {
                Text(stringResource(R.string.debt_remaining, String.format("%.2f", remaining), currency),
                    color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { ratio.toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AddDebtDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, DebtType, Long, String) -> Unit
) {
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DebtType.A_PAGAR) }
    var dateStr by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.debt_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
