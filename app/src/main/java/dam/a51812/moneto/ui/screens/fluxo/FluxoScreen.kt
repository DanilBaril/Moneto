package dam.a51812.moneto.ui.screens.fluxo

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dam.a51812.moneto.R
import dam.a51812.moneto.ui.navigation.FluxoTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FluxoScreen(
    modifier: Modifier = Modifier,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToFriends: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val tabs = listOf(FluxoTab.Orcamento, FluxoTab.Subscricoes, FluxoTab.Dicas)
    var selected by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings_title))
                    }
                    IconButton(onClick = onNavigateToFriends) {
                        Icon(Icons.Default.Group, stringResource(R.string.friends_title))
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, stringResource(R.string.logout))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selected) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selected == index,
                        onClick = { selected = index },
                        text = { Text(stringResource(tab.labelRes)) }
                    )
                }
            }
            when (tabs[selected]) {
                FluxoTab.Orcamento -> OrcamentoTab()
                FluxoTab.Dicas -> DicasTab()
                FluxoTab.Subscricoes -> SubscricoesTab()
            }
        }
    }
}
