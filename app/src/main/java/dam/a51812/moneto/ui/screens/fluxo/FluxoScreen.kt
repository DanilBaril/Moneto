package dam.a51812.moneto.ui.screens.fluxo

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.ui.navigation.FluxoTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FluxoScreen(
    modifier: Modifier = Modifier,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToMyProfile: () -> Unit,
    onNavigateToFriends: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit,
    vm: FluxoViewModel = viewModel()
) {
    val tabs = listOf(FluxoTab.Orcamento, FluxoTab.Subscricoes, FluxoTab.Dicas)
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val selected = pagerState.currentPage
    val scope = rememberCoroutineScope()
    val pendingRequests by vm.pendingFriendRequests.collectAsState()
    val context = LocalContext.current
    // contagem de toques no titulo para ligar/desligar o modo dev
    var devTaps by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            devTaps++
                            if (devTaps >= 10) {
                                devTaps = 0
                                val on = vm.toggleDev()
                                Toast.makeText(context, context.getString(if (on) R.string.dev_enabled else R.string.dev_disabled), Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToMyProfile) {
                        Icon(Icons.Default.AccountCircle, stringResource(R.string.profile_title))
                    }
                    IconButton(onClick = onNavigateToFriends) {
                        BadgedBox(badge = {
                            if (pendingRequests > 0) Badge { Text("$pendingRequests") }
                        }) {
                            Icon(Icons.Default.Group, stringResource(R.string.friends_title))
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings_title))
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, stringResource(R.string.logout), tint = MaterialTheme.colorScheme.error)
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
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        text = { Text(stringResource(tab.labelRes), fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal) },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    FluxoTab.Orcamento -> Icons.Default.PieChart
                                    FluxoTab.Subscricoes -> Icons.Default.Autorenew
                                    FluxoTab.Dicas -> Icons.Default.Lightbulb
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (tabs[page]) {
                    FluxoTab.Orcamento -> OrcamentoTab()
                    FluxoTab.Dicas -> DicasTab()
                    FluxoTab.Subscricoes -> SubscricoesTab()
                }
            }
        }
    }
}
