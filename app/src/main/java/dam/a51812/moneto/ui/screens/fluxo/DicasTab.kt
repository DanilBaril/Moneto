package dam.a51812.moneto.ui.screens.fluxo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.ui.IconBubble

@Composable
fun DicasTab(vm: DicasViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val isPremium by vm.isPremium.collectAsState()
    val used by vm.used.collectAsState()

    if (!isPremium) {
        PremiumLocked()
        return
    }

    val atingiuLimite = used >= vm.limit

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = { vm.gerarDicas() },
            enabled = !state.loading && !atingiuLimite,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (state.loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.AutoAwesome, null)
            }
            Spacer(Modifier.width(8.dp))
            if (state.loading) Text(stringResource(R.string.dicas_generating)) else Text(stringResource(R.string.dicas_generate))
        }

        Spacer(Modifier.height(8.dp))
        // contador de geracoes deste mes, visivel ao utilizador
        Text(stringResource(R.string.dicas_limit, used, vm.limit),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(16.dp))

        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.dicas) { dica ->
                DicaCard(dica = dica, onIgnorar = { vm.ignorarDica(dica) })
            }
        }
    }
}

// mostrado quando o user nao tem premium
@Composable
fun PremiumLocked() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Lock, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.dicas_premium_locked), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun DicaCard(dica: String, onIgnorar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // lampada dourada para as dicas
            IconBubble(Icons.Default.Lightbulb, color = MaterialTheme.colorScheme.tertiaryContainer, iconColor = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(
                text = dica,
                modifier = Modifier.weight(1f).padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            IconButton(onClick = onIgnorar) {
                Icon(Icons.Default.Close, stringResource(R.string.dicas_ignore), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
