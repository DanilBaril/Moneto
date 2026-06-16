@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.fluxo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Expense
import dam.a51812.moneto.model.ExpenseCategory
import dam.a51812.moneto.ui.IconBubble
import dam.a51812.moneto.ui.categoryIcon
import dam.a51812.moneto.ui.categoryLabel
import java.util.Calendar

@Composable
fun OrcamentoTab(vm: FluxoViewModel = viewModel()) {
    val user by vm.user.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val subs by vm.subscriptions.collectAsState()
    var showAddExpense by remember { mutableStateOf(false) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showExtraDialog by remember { mutableStateOf(false) }
    var detailCategory by remember { mutableStateOf<String?>(null) }

    // mes atual pode ser avancado pelo botao DEV nas settings
    val currentMonth = user?.currentMonth?.ifBlank { null } ?: getCurrentMonthKey()
    var selectedMonth by remember(currentMonth) { mutableStateOf(currentMonth) }

    // filtra gastos pelo mes selecionado
    val mesExpenses = expenses.filter { getMonthKey(it.date) == selectedMonth }
    val fixedExpenses = user?.fixedExpenses ?: emptyMap()
    // subscricoes contam todas para o disponivel, as com categoria entram nos gastos da categoria
    val totalSubs = subs.sumOf { it.monthlyValue() }
    // categorias ordenadas pela ordem guardada no user, POUPAR tem card proprio
    val categoryOrder = user?.categoryOrder ?: emptyList()
    val orderedCats = fixedExpenses.keys.filter { it != "POUPAR" }.sortedBy {
        val i = categoryOrder.indexOf(it)
        if (i < 0) Int.MAX_VALUE else i
    }
    val monthlyHistory = user?.monthlyHistory ?: emptyMap()
    val balanceForMonth = monthlyHistory[selectedMonth] ?: 0.0
    // extra so conta no mes em que foi adicionado
    val extra = if (user?.monthlyExtraMonth == selectedMonth) user?.monthlyExtra ?: 0.0 else 0.0

    // detalhe de uma categoria
    detailCategory?.let { cat ->
        CategoryDetailTab(
            category = cat,
            expenses = mesExpenses.filter { it.category.name == cat },
            currency = user?.currency ?: "€",
            onBack = { detailCategory = null },
            onDelete = { vm.deleteExpense(it) },
            onAdd = { amount, note ->
                vm.addExpense(amount, ExpenseCategory.entries.find { it.name == cat } ?: ExpenseCategory.OUTRO, note)
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // para a barra de navegacao nao tapar os gastos
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // navegacao de meses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(onClick = {
                    selectedMonth = getPreviousMonth(selectedMonth)
                }) {
                    Icon(Icons.Default.ChevronLeft, stringResource(R.string.back))
                }
                // clicar no mes abre o picker
                Text(
                    formatMonthYear(selectedMonth, stringArrayResource(R.array.months_full)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { showMonthPicker = true }
                )
                // seta so aparece se nao estivermos no mes atual
                if (selectedMonth < currentMonth) {
                    FilledTonalIconButton(onClick = {
                        selectedMonth = getNextMonth(selectedMonth)
                    }) {
                        Icon(Icons.Default.ChevronRight, stringResource(R.string.next))
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
        }

        // resumo rendimento
        item {
            user?.let { u ->
                val totalGasto = mesExpenses.sumOf { it.amount }
                // poupar enche no inicio do mes e desconta logo do disponivel
                val pouparMax = u.budgetOf("POUPAR")
                // so o mes atual usa o poupar como rede de seguranca
                val pouparUsado = if (selectedMonth == currentMonth) u.monthlyPouparUsed else 0.0
                // subscricoes tambem reduzem o disponivel
                val disponivel = u.monthlyIncome + extra - totalGasto - totalSubs - pouparMax + pouparUsado

                // card principal com o resumo do mes
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { showExtraDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.orcamento_available_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("${String.format("%.2f", disponivel)} ${u.currency}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (disponivel >= 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error)
                            }
                            IconBubble(Icons.Default.Payments, color = MaterialTheme.colorScheme.primary, iconColor = MaterialTheme.colorScheme.onPrimary)
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                        Spacer(Modifier.height(12.dp))

                        ResumoRow(Icons.Default.Payments, "${stringResource(R.string.orcamento_monthly_income)}: ${u.monthlyIncome} ${u.currency}")
                        ResumoRow(Icons.Default.ShoppingCart, stringResource(R.string.orcamento_spent_month, String.format("%.2f", totalGasto), u.currency))
                        if (totalSubs > 0) {
                            ResumoRow(Icons.Default.Autorenew, stringResource(R.string.orcamento_subs, String.format("%.2f", totalSubs), u.currency))
                        }
                        if (pouparMax > 0) {
                            ResumoRow(Icons.Default.Savings,
                                "${stringResource(R.string.savings_category)}: ${String.format("%.2f", pouparMax - pouparUsado)} / ${String.format("%.2f", pouparMax)} ${u.currency}",
                                color = if (pouparUsado > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        if (extra > 0) {
                            ResumoRow(Icons.Default.Stars, stringResource(R.string.extra_month_fmt, String.format("%.2f", extra), u.currency))
                        }
                        if (balanceForMonth != 0.0) {
                            val abaixoOuAcima = if (balanceForMonth > 0) stringResource(R.string.above) else stringResource(R.string.below)
                            ResumoRow(Icons.Default.Stars,
                                "$abaixoOuAcima: ${if (balanceForMonth > 0) "+" else ""}${String.format("%.2f", balanceForMonth)} ${u.currency}",
                                color = if (balanceForMonth > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }

        // comparacao por categoria vs orcamento definido nas settings
        if (orderedCats.isNotEmpty()) {
            item { Text(stringResource(R.string.orcamento_by_category), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            itemsIndexed(orderedCats, key = { _, c -> c }) { index, cat ->
                // gastos da categoria incluem as subscricoes dessa categoria
                val gasto = mesExpenses.filter { it.category.name == cat }.sumOf { it.amount } +
                    subs.filter { it.expenseCategory == cat }.sumOf { it.monthlyValue() }
                val budget = user?.budgetOf(cat) ?: 0.0
                // arrastar com long press para reordenar
                var dragOffset by remember { mutableStateOf(0f) }
                CategoryBudgetItem(
                    cat, gasto, budget, user?.currency ?: "€",
                    onClick = { detailCategory = cat },
                    modifier = Modifier.pointerInput(cat, index) {
                        detectDragGesturesAfterLongPress(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset += dragAmount.y
                                if (dragOffset > 100f && index < orderedCats.lastIndex) {
                                    vm.moveCategory(orderedCats, index, index + 1)
                                    dragOffset = 0f
                                } else if (dragOffset < -100f && index > 0) {
                                    vm.moveCategory(orderedCats, index, index - 1)
                                    dragOffset = 0f
                                }
                            },
                            onDragEnd = { dragOffset = 0f }
                        )
                    }
                )
            }
        }

        // gastos por categoria
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.orcamento_expenses), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FilledTonalIconButton(onClick = { showAddExpense = true }) {
                    Icon(Icons.Default.Add, stringResource(R.string.orcamento_add_expense))
                }
            }
        }

        items(mesExpenses) { expense ->
            ExpenseItem(
                expense = expense,
                currency = user?.currency ?: "€",
                onDelete = { vm.deleteExpense(expense) }
            )
        }
    }

    if (showAddExpense) {
        AddExpenseDialog(
            currency = user?.currency ?: "€",
            onDismiss = { showAddExpense = false },
            onConfirm = { amount, category, note ->
                vm.addExpense(amount, category, note)
                showAddExpense = false
            }
        )
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initial = selectedMonth,
            max = currentMonth,
            onDismiss = { showMonthPicker = false },
            onSelect = { selectedMonth = it; showMonthPicker = false }
        )
    }

    if (showExtraDialog) {
        ExtraDialog(
            currency = user?.currency ?: "€",
            onDismiss = { showExtraDialog = false },
            onConfirm = { amount ->
                vm.addMonthlyExtra(amount, currentMonth)
                showExtraDialog = false
            }
        )
    }
}

// tab com todos os gastos de uma categoria
@Composable
fun CategoryDetailTab(
    category: String,
    expenses: List<Expense>,
    currency: String,
    onBack: () -> Unit,
    onDelete: (Expense) -> Unit,
    onAdd: (Double, String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
            Text(categoryLabel(category), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, stringResource(R.string.add)) }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                val total = expenses.sumOf { it.amount }
                Text(stringResource(R.string.total_fmt, String.format("%.2f", total), currency), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
            }
            items(expenses) { expense ->
                ExpenseItem(expense = expense, currency = currency, onDelete = { onDelete(expense) })
            }
        }
    }

    if (showAdd) {
        AddExpenseDialog(
            currency = currency,
            fixedCategory = category,
            onDismiss = { showAdd = false },
            onConfirm = { amount, _, note ->
                onAdd(amount, note)
                showAdd = false
            }
        )
    }
}

// dialogo para adicionar rendimento extra so deste mes
@Composable
fun ExtraDialog(currency: String, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.extra_this_month)) },
        text = {
            Column {
                Text(stringResource(R.string.extra_only_month), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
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
            }) { Text(stringResource(R.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

// picker de mes/ano para nao ter de andar as setas
@Composable
fun MonthPickerDialog(initial: String, max: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    var year by remember { mutableStateOf(initial.split("-")[0].toInt()) }
    val monthNames = stringArrayResource(R.array.months_short)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_month)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { year-- }) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
                    Text("$year", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { year++ }) { Icon(Icons.Default.ArrowForward, stringResource(R.string.next)) }
                }
                for (row in 0..2) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 1..4) {
                            val m = row * 4 + col
                            val key = "$year-${String.format("%02d", m)}"
                            TextButton(
                                onClick = { onSelect(key) },
                                enabled = key <= max,
                                modifier = Modifier.weight(1f)
                            ) { Text(monthNames[m - 1]) }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

// linha do resumo com icon pequeno
@Composable
fun ResumoRow(icon: ImageVector, text: String, color: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Icon(icon, null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
fun CategoryBudgetItem(category: String, spent: Double, budget: Double, currency: String, onClick: () -> Unit = {}, modifier: Modifier = Modifier) {
    val ratio = if (budget > 0) (spent / budget).coerceIn(0.0, 1.0) else 0.0
    val pct = if (budget > 0) (spent / budget * 100).toInt() else 0
    val acima = spent > budget
    Card(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(categoryIcon(category),
                    color = if (acima) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    iconColor = if (acima) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.width(12.dp))
                Text(categoryLabel(category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.budget_progress, String.format("%.0f", spent), String.format("%.0f", budget), currency, pct),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (acima) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ratio.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = if (acima) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

fun getCurrentMonthKey(): String {
    val c = Calendar.getInstance()
    val year = c.get(Calendar.YEAR)
    val month = String.format("%02d", c.get(Calendar.MONTH) + 1)
    return "$year-$month"
}

// primeiro dia do mes de uma key YYYY-MM
fun monthKeyToTimestamp(key: String): Long {
    val (year, month) = key.split("-")
    val c = Calendar.getInstance()
    c.set(year.toInt(), month.toInt() - 1, 1, 12, 0, 0)
    return c.timeInMillis
}

fun getMonthKey(timestamp: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = timestamp }
    val year = c.get(Calendar.YEAR)
    val month = String.format("%02d", c.get(Calendar.MONTH) + 1)
    return "$year-$month"
}

fun getPreviousMonth(key: String): String {
    val (year, month) = key.split("-")
    var y = year.toInt()
    var m = month.toInt() - 1
    if (m < 1) { m = 12; y-- }
    return "$y-${String.format("%02d", m)}"
}

fun getNextMonth(key: String): String {
    val (year, month) = key.split("-")
    var y = year.toInt()
    var m = month.toInt() + 1
    if (m > 12) { m = 1; y++ }
    return "$y-${String.format("%02d", m)}"
}

fun formatMonthYear(key: String, monthNames: Array<String>): String {
    val (year, month) = key.split("-")
    return "${monthNames[month.toInt() - 1]} $year"
}

fun isCurrentMonth(timestamp: Long): Boolean {
    val now = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = timestamp }
    return now.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
        now.get(Calendar.MONTH) == c.get(Calendar.MONTH)
}

@Composable
fun ExpenseItem(expense: Expense, currency: String, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBubble(categoryIcon(expense.category.name))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(categoryLabel(expense.category.name), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (expense.note.isNotEmpty()) Text(expense.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("-${String.format("%.2f", expense.amount)} $currency",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddExpenseDialog(
    currency: String,
    fixedCategory: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Double, ExpenseCategory, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.entries.find { it.name == fixedCategory } ?: ExpenseCategory.OUTRO) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.expense_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount_currency, currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                // categoria fixa quando vem do detalhe
                if (fixedCategory == null) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = categoryLabel(category.name),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.category)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            ExpenseCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(categoryLabel(cat.name)) },
                                    onClick = { category = cat; expanded = false }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.note_optional)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // aceita virgula como separador decimal
                val v = amount.replace(',', '.').toDoubleOrNull()
                if (v == null || v <= 0) error = context.getString(R.string.err_amount_invalid) else onConfirm(v, category, note)
            }) { Text(stringResource(R.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
