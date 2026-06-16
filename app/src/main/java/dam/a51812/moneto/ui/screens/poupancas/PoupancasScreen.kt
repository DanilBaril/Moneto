@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.poupancas

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Saving
import dam.a51812.moneto.model.SavingType
import dam.a51812.moneto.model.parsedDeposits
import dam.a51812.moneto.ui.IconBubble
import dam.a51812.moneto.ui.savingTypeIcon
import dam.a51812.moneto.ui.savingTypeLabel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoupancasScreen(modifier: Modifier = Modifier, vm: PoupancasViewModel = viewModel()) {
    val savings by vm.savings.collectAsState()
    val user by vm.user.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var selectedSaving by remember { mutableStateOf<Saving?>(null) }

    val disponivelMes = user?.let { it.monthlyIncome - it.totalBudget() } ?: 0.0
    val savingBalance = user?.savingBalance ?: 0.0
    val sortedSavings = savings.sortedBy { it.order }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.poupancas_title), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) }) },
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
                // card com o saldo acumulado por distribuir
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.poupancas_accumulated),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("${String.format("%.2f", savingBalance)} ${user?.currency ?: "€"}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Button(onClick = { vm.autoDeposit(sortedSavings, savingBalance) }) {
                            Text(stringResource(R.string.auto_deposit))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            itemsIndexed(sortedSavings, key = { _, s -> s.id }) { index, saving ->
                // arrastar com long press para reordenar
                var dragOffset by remember { mutableStateOf(0f) }
                SavingCard(
                    saving = saving,
                    currency = user?.currency ?: "€",
                    disponivelMes = disponivelMes,
                    onDelete = { vm.deleteSaving(saving) },
                    onDeposit = { selectedSaving = saving },
                    onSliderChanged = { newSlider -> vm.updateSlider(saving, newSlider) },
                    modifier = Modifier.pointerInput(saving.id, index) {
                        detectDragGesturesAfterLongPress(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset += dragAmount.y
                                // passou da altura de um card, troca de posicao
                                if (dragOffset > 150f && index < sortedSavings.lastIndex) {
                                    vm.moveSaving(sortedSavings, index, index + 1)
                                    dragOffset = 0f
                                } else if (dragOffset < -150f && index > 0) {
                                    vm.moveSaving(sortedSavings, index, index - 1)
                                    dragOffset = 0f
                                }
                            },
                            onDragEnd = { dragOffset = 0f }
                        )
                    }
                )
            }
        }
    }

    if (showAdd) {
        AddSavingDialog(
            onDismiss = { showAdd = false },
            onConfirm = { name, target, type, deadline ->
                vm.addSaving(name, target, type, deadline)
                showAdd = false
            }
        )
    }

    selectedSaving?.let { saving ->
        DepositDialog(
            saving = saving,
            currency = user?.currency ?: "€",
            onDismiss = { selectedSaving = null },
            onConfirm = { amount ->
                vm.addDeposit(saving, amount)
                vm.decreaseSavingBalance(amount)
                selectedSaving = null
            }
        )
    }
}

@Composable
fun SavingCard(
    saving: Saving,
    currency: String,
    disponivelMes: Double,
    onDelete: () -> Unit,
    onDeposit: () -> Unit,
    onSliderChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val deposits = saving.parsedDeposits()
    val saved = deposits.sumOf { it.amount }
    val progress = if (saving.targetAmount > 0) (saved / saving.targetAmount).coerceIn(0.0, 1.0) else 0.0
    var sliderValue by remember { mutableStateOf(saving.slider.toFloat()) }
    var editingSlider by remember { mutableStateOf(false) }

    Card(modifier = modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBubble(savingTypeIcon(saving.type))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(saving.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(savingTypeLabel(saving.type), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row {
                    TextButton(onClick = onDeposit) { Text(stringResource(R.string.deposit)) }
                    IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.saving_progress, String.format("%.2f", saved), String.format("%.2f", saving.targetAmount), currency),
                    style = MaterialTheme.typography.bodyMedium)
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.height(12.dp))
            if (editingSlider) {
                Column {
                    Text(stringResource(R.string.allocation_fmt, if (sliderValue.toInt() < 0) stringResource(R.string.leftovers) else "${sliderValue.toInt()}%"), style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        valueRange = -1f..100f,
                        steps = 100,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onSliderChanged(sliderValue.toInt())
                            editingSlider = false
                        }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ok))
                        }
                        OutlinedButton(onClick = { editingSlider = false }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (saving.slider < 0) stringResource(R.string.receive_leftovers) else "${saving.slider}%", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { editingSlider = true; sliderValue = saving.slider.toFloat() }) {
                        Text(stringResource(R.string.edit))
                    }
                }
            }

            saving.deadline?.let { deadline ->
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.saving_deadline, formatDate(deadline)), style = MaterialTheme.typography.bodySmall)
                }
                when {
                    saved >= saving.targetAmount ->
                        Text(stringResource(R.string.saving_reached), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    deadline < System.currentTimeMillis() ->
                        Text(stringResource(R.string.saving_expired), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error)
                    else -> {
                        val months = monthsUntil(deadline)
                        val needed = (saving.targetAmount - saved) / months
                        val possivel = disponivelMes > 0 && needed <= disponivelMes
                        Text(stringResource(R.string.saving_need_monthly, String.format("%.2f", needed), currency),
                            style = MaterialTheme.typography.bodySmall)
                        Text(if (possivel) stringResource(R.string.saving_possible) else stringResource(R.string.saving_hard),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (possivel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun AddSavingDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Double, SavingType, Long?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(SavingType.OUTRO) }
    var expanded by remember { mutableStateOf(false) }
    var deadlineStr by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saving_new_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) })
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text(stringResource(R.string.saving_target_optional)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = savingTypeLabel(type),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        SavingType.entries.forEach { t ->
                            DropdownMenuItem(text = { Text(savingTypeLabel(t)) }, onClick = { type = t; expanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = deadlineStr,
                    onValueChange = { deadlineStr = it },
                    label = { Text(stringResource(R.string.saving_deadline_hint)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                // objetivo em branco = poupanca sem meta
                val t = if (target.isBlank()) 0.0 else target.replace(',', '.').toDoubleOrNull()
                when {
                    name.isBlank() -> error = context.getString(R.string.err_name_required)
                    t == null || t < 0 -> error = context.getString(R.string.err_target_invalid)
                    else -> onConfirm(name, t, type, parseDate(deadlineStr))
                }
            }) { Text(stringResource(R.string.create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun DepositDialog(
    saving: Saving,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.deposit_title, saving.name)) },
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
            }) { Text(stringResource(R.string.deposit)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(timestamp))

fun parseDate(str: String): Long? = try {
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(str)?.time
} catch (_: Exception) { null }

fun monthsUntil(timestamp: Long): Int {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    val years = target.get(Calendar.YEAR) - now.get(Calendar.YEAR)
    val months = target.get(Calendar.MONTH) - now.get(Calendar.MONTH)
    return maxOf(1, years * 12 + months)
}
