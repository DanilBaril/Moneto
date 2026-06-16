@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.fluxo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Periodicity
import dam.a51812.moneto.model.Subscription
import dam.a51812.moneto.ui.IconBubble
import dam.a51812.moneto.ui.categoryLabel
import dam.a51812.moneto.ui.periodicityLabel

@Composable
fun SubscricoesTab(vm: FluxoViewModel = viewModel()) {
    val subs by vm.subscriptions.collectAsState()
    val user by vm.user.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, stringResource(R.string.add))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val totalMensal = subs.sumOf { it.monthlyValue() }
                // card com o total mensal das subscricoes
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(Icons.Default.Autorenew, color = MaterialTheme.colorScheme.primary, iconColor = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.subs_monthly_total, String.format("%.2f", totalMensal), user?.currency ?: "€"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            items(subs) { sub ->
                SubscriptionItem(sub = sub, currency = user?.currency ?: "€", onDelete = { vm.deleteSubscription(sub) })
            }
        }
    }

    if (showAdd) {
        AddSubscriptionDialog(
            currency = user?.currency ?: "€",
            extraCategories = user?.customCategories ?: emptyList(),
            onDismiss = { showAdd = false },
            onConfirm = { name, amount, periodicity, category ->
                vm.addSubscription(name, amount, periodicity, category)
                showAdd = false
            }
        )
    }
}

@Composable
fun SubscriptionItem(sub: Subscription, currency: String, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBubble(Icons.Default.Autorenew)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(sub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                // mostra a categoria se tiver
                Text(periodicityLabel(sub.periodicity) + (sub.expenseCategory?.let { " • ${categoryLabel(it)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${String.format("%.2f", sub.amount)} $currency", fontWeight = FontWeight.Bold)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddSubscriptionDialog(
    currency: String,
    extraCategories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, Double, Periodicity, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var periodicity by remember { mutableStateOf(Periodicity.MENSAL) }
    var category by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val categories = listOf("ALIMENTACAO", "SERVICOS", "LAZER", "IMPREVISTOS") + extraCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.subs_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) })
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(stringResource(R.string.amount_currency, currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = periodicityLabel(periodicity),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.subs_periodicity)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        Periodicity.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(periodicityLabel(p)) },
                                onClick = { periodicity = p; expanded = false }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = it }) {
                    OutlinedTextField(
                        value = category?.let { categoryLabel(it) } ?: stringResource(R.string.no_category),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.category_optional)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.no_category)) },
                            onClick = { category = null; categoryExpanded = false }
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(categoryLabel(cat)) },
                                onClick = { category = cat; categoryExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = amount.replace(',', '.').toDoubleOrNull()
                when {
                    name.isBlank() -> error = context.getString(R.string.err_name_required)
                    v == null || v <= 0 -> error = context.getString(R.string.err_amount_invalid)
                    else -> onConfirm(name, v, periodicity, category)
                }
            }) { Text(stringResource(R.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
