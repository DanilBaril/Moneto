@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dam.a51812.moneto.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.BuildConfig
import dam.a51812.moneto.R
import dam.a51812.moneto.data.LocaleManager
import dam.a51812.moneto.model.CURRENCIES
import dam.a51812.moneto.model.PROFILE_FIELDS
import dam.a51812.moneto.model.Visibility
import dam.a51812.moneto.model.normalizeCurrency
import dam.a51812.moneto.ui.categoryLabel
import kotlinx.coroutines.launch

private val CATEGORIAS = listOf("ALIMENTACAO", "SERVICOS", "LAZER", "IMPREVISTOS", "POUPAR")

// percentagens default do botao gerar automaticamente
private val DEFAULT_PERCENTAGES = mapOf(
    "ALIMENTACAO" to 25.0, "SERVICOS" to 25.0, "LAZER" to 30.0,
    "IMPREVISTOS" to 5.0, "POUPAR" to 15.0
)

private val CATEGORIA_DESCRICOES = mapOf(
    "ALIMENTACAO" to R.string.cat_desc_food,
    "SERVICOS" to R.string.cat_desc_services,
    "LAZER" to R.string.cat_desc_leisure,
    "IMPREVISTOS" to R.string.cat_desc_unexpected,
    "POUPAR" to R.string.cat_desc_savings
)

// labels dos campos do perfil
private val FIELD_LABELS = mapOf(
    "name" to R.string.name, "email" to R.string.email,
    "currency" to R.string.field_currency, "monthlyIncome" to R.string.field_income,
    "expenses" to R.string.orcamento_expenses, "subscriptions" to R.string.tab_subscricoes,
    "savings" to R.string.poupancas_title, "debts" to R.string.dividas_title
)

private fun visLabelRes(v: Visibility) = when (v) {
    Visibility.PUBLIC -> R.string.vis_public
    Visibility.SHARED -> R.string.vis_shared
    Visibility.CHEGADO -> R.string.vis_chegado
    Visibility.PRIVATE -> R.string.vis_private
}

@Composable
fun SettingsScreen(
    onboarding: Boolean,
    onDone: () -> Unit,
    vm: SettingsViewModel = viewModel()
) {
    val user by vm.user.collectAsState()

    var name by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("EUR") }
    var income by remember { mutableStateOf("") }
    val fixed = remember { mutableStateMapOf<String, String>() }
    var isPercent by remember { mutableStateOf(true) }
    val customCats = remember { mutableStateListOf<String>() }
    var newCategory by remember { mutableStateOf("") }
    val vis = remember { mutableStateMapOf<String, Visibility>() }
    var error by remember { mutableStateOf<String?>(null) }
    var showCategoryDialog by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lang by remember { mutableStateOf(LocaleManager.getLanguage(context)) }

    // preenche os campos quando o user carrega
    LaunchedEffect(user) {
        user?.let { u ->
            name = u.name
            currency = normalizeCurrency(u.currency)
            income = if (u.monthlyIncome == 0.0) "" else u.monthlyIncome.toString()
            isPercent = u.budgetIsPercent
            customCats.clear()
            customCats.addAll(u.customCategories)
            (CATEGORIAS + u.customCategories).forEach { cat ->
                fixed[cat] = u.fixedExpenses[cat]?.toString() ?: ""
            }
            PROFILE_FIELDS.forEach { f -> vis[f] = u.visibilityOf(f) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (onboarding) stringResource(R.string.settings_welcome) else stringResource(R.string.settings_title)) },
                navigationIcon = {
                    if (!onboarding) {
                        IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onboarding) {
                Text(stringResource(R.string.settings_onboarding_subtitle), style = MaterialTheme.typography.bodyMedium)
            }

            // seletor de idioma, ao mudar grava e recria a activity para aplicar
            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = lang == "pt",
                    onClick = {
                        lang = "pt"
                        scope.launch {
                            LocaleManager.setLanguage(context, "pt")
                            (context as? android.app.Activity)?.recreate()
                        }
                    },
                    label = { Text(stringResource(R.string.lang_pt)) }
                )
                FilterChip(
                    selected = lang == "en",
                    onClick = {
                        lang = "en"
                        scope.launch {
                            LocaleManager.setLanguage(context, "en")
                            (context as? android.app.Activity)?.recreate()
                        }
                    },
                    label = { Text(stringResource(R.string.lang_en)) }
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.name)) },
                isError = error != null && name.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            var currencyOpen by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = currencyOpen,
                onExpandedChange = { currencyOpen = it }
            ) {
                val cur = CURRENCIES.firstOrNull { it.code == currency }
                OutlinedTextField(
                    value = cur?.let { "${it.code} - ${it.label}" } ?: currency,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.settings_currency)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(currencyOpen) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = currencyOpen, onDismissRequest = { currencyOpen = false }) {
                    CURRENCIES.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.code} - ${c.label} (${c.symbol})") },
                            onClick = { currency = c.code; currencyOpen = false }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = income,
                onValueChange = { income = it },
                label = { Text(stringResource(R.string.settings_income)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.settings_fixed_expenses), style = MaterialTheme.typography.titleMedium)
            // modo percentagem ou valores fixos
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = isPercent,
                    onClick = { isPercent = true },
                    label = { Text(stringResource(R.string.settings_mode_percent)) }
                )
                FilterChip(
                    selected = !isPercent,
                    onClick = { isPercent = false },
                    label = { Text(stringResource(R.string.settings_mode_fixed)) }
                )
            }
            // repoe as percentagens default
            OutlinedButton(onClick = {
                isPercent = true
                CATEGORIAS.forEach { cat -> fixed[cat] = DEFAULT_PERCENTAGES[cat]?.toString() ?: "" }
                customCats.forEach { cat -> fixed[cat] = "0" }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_auto_generate))
            }
            CATEGORIAS.forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = categoryLabel(cat)
                    OutlinedTextField(
                        value = fixed[cat] ?: "",
                        onValueChange = { fixed[cat] = it },
                        label = { Text(if (isPercent) "$label (%)" else label) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showCategoryDialog = cat }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Info, label)
                    }
                }
            }

            // categorias criadas pelo user
            customCats.forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = fixed[cat] ?: "",
                        onValueChange = { fixed[cat] = it },
                        label = { Text(if (isPercent) "$cat (%)" else cat) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { customCats.remove(cat); fixed.remove(cat) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Delete, cat)
                    }
                }
            }

            // adicionar categoria nova
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newCategory,
                    onValueChange = { newCategory = it },
                    label = { Text(stringResource(R.string.new_category)) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val cat = newCategory.trim().uppercase()
                    if (cat.isNotBlank() && cat !in CATEGORIAS && cat !in customCats) {
                        customCats.add(cat)
                        fixed[cat] = ""
                        newCategory = ""
                    }
                }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Add, stringResource(R.string.add))
                }
            }

            Text(stringResource(R.string.settings_visibility), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_visibility_sub), style = MaterialTheme.typography.bodySmall)
            PROFILE_FIELDS.forEach { field ->
                Column {
                    val labelRes = FIELD_LABELS[field]
                    Text(if (labelRes != null) stringResource(labelRes) else field, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Visibility.entries.forEach { level ->
                            FilterChip(
                                selected = vis[field] == level,
                                onClick = { vis[field] = level },
                                label = { Text(stringResource(visLabelRes(level))) }
                            )
                        }
                    }
                }
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    // aceita virgula como separador decimal
                    val inc = income.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val fixedMap = (CATEGORIAS + customCats).associateWith { fixed[it]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0 }
                    when {
                        name.isBlank() -> error = context.getString(R.string.err_name_mandatory)
                        inc < 0 -> error = context.getString(R.string.err_income_negative)
                        fixedMap.values.any { it < 0 } -> error = context.getString(R.string.err_expenses_negative)
                        else -> {
                            error = null
                            val visMap = vis.mapValues { it.value.name }
                            vm.save(name, currency, inc, fixedMap, isPercent, customCats.toList(), visMap, onDone)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (onboarding) stringResource(R.string.settings_start) else stringResource(R.string.save))
            }

            // botao de teste para simular passagem de mes
            if (BuildConfig.DEBUG) {
                OutlinedButton(onClick = { vm.advanceMonth() }, modifier = Modifier.fillMaxWidth()) {
                    Text("DEV: Avançar 1 mês")
                }
            }
        }
    }

    showCategoryDialog?.let { cat ->
        AlertDialog(
            onDismissRequest = { showCategoryDialog = null },
            title = { Text(categoryLabel(cat)) },
            text = { Text(CATEGORIA_DESCRICOES[cat]?.let { stringResource(it) } ?: "") },
            confirmButton = { TextButton(onClick = { showCategoryDialog = null }) { Text(stringResource(R.string.close)) } }
        )
    }
}
