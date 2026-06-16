package dam.a51812.moneto.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import dam.a51812.moneto.R
import dam.a51812.moneto.model.DebtType
import dam.a51812.moneto.model.Visibility
import dam.a51812.moneto.model.parsedDeposits
import dam.a51812.moneto.model.parsedPayments
import dam.a51812.moneto.ui.Avatar
import dam.a51812.moneto.ui.categoryLabel

// quanto cada nivel ve, do menos para o mais privado
private fun rank(v: Visibility) = when (v) {
    Visibility.PUBLIC -> 0
    Visibility.SHARED -> 1
    Visibility.CHEGADO -> 2
    Visibility.PRIVATE -> 3
}

private fun perspLabel(v: Visibility) = when (v) {
    Visibility.PUBLIC -> R.string.vis_public
    Visibility.SHARED -> R.string.vis_shared
    Visibility.CHEGADO -> R.string.vis_chegado
    Visibility.PRIVATE -> R.string.vis_private
}

// O meu perfil, com opcao de o ver como cada tipo de pessoa o veria
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileScreen(
    onBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    vm: ProfileViewModel = viewModel(
        factory = ProfileViewModelFactory(FirebaseAuth.getInstance().currentUser?.uid ?: "")
    )
) {
    val profile by vm.profile.collectAsState()
    val expenses by vm.expenses.collectAsState()
    val subs by vm.subscriptions.collectAsState()
    val savings by vm.savings.collectAsState()
    val debts by vm.debts.collectAsState()

    // privado = a minha vista completa
    var persp by remember { mutableStateOf(Visibility.PRIVATE) }
    var showEditName by remember { mutableStateOf(false) }

    // picker de imagem, ao escolher faz upload para o storage
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.uploadPhoto(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
                },
                actions = {
                    IconButton(onClick = { showEditName = true }) {
                        Icon(Icons.Default.Edit, stringResource(R.string.profile_edit_name))
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings_title))
                    }
                }
            )
        }
    ) { padding ->
        profile?.let { user ->
            // o nivel escolhido ve tudo o que esteja a esse nivel ou mais aberto
            fun canSee(field: String) = rank(persp) >= rank(user.visibilityOf(field))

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
                // seletor de perspetiva
                item {
                    Text(stringResource(R.string.profile_view_as), style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Visibility.entries.forEach { level ->
                            FilterChip(
                                selected = persp == level,
                                onClick = { persp = level },
                                label = { Text(stringResource(perspLabel(level))) }
                            )
                        }
                    }
                }

                // cabecalho com avatar e campos visiveis
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            // toca no avatar para mudar a foto
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Avatar(user.name, user.photoUrl, modifier = Modifier.clickable {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                })
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.PhotoCamera, stringResource(R.string.profile_edit_photo),
                                            tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            if (rows.isEmpty()) {
                                Text(stringResource(R.string.profile_nothing_visible),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            rows.forEach { (label, value) ->
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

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

                if (canSee("subscriptions")) {
                    item {
                        ProfileSection(stringResource(R.string.tab_subscricoes)) {
                            val total = subs.sumOf { it.monthlyValue() }
                            Text(stringResource(R.string.subs_monthly_total, String.format("%.2f", total), currency),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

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
            }
        } ?: Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
    }

    if (showEditName) {
        var newName by remember { mutableStateOf(profile?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text(stringResource(R.string.profile_edit_name)) },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text(stringResource(R.string.name)) })
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) vm.updateName(newName.trim())
                    showEditName = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
