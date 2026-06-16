package dam.a51812.moneto.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import dam.a51812.moneto.ui.navigation.MainTab
import dam.a51812.moneto.ui.navigation.Screen
import dam.a51812.moneto.ui.screens.auth.AuthScreen
import dam.a51812.moneto.ui.screens.dividas.DividasScreen
import dam.a51812.moneto.ui.screens.fluxo.FluxoScreen
import dam.a51812.moneto.ui.screens.friends.FriendsScreen
import dam.a51812.moneto.ui.screens.profile.MyProfileScreen
import dam.a51812.moneto.ui.screens.profile.ProfileScreen
import dam.a51812.moneto.ui.screens.poupancas.PoupancasScreen
import dam.a51812.moneto.ui.screens.settings.SettingsScreen

@Composable
fun MonetoApp(isLoggedIn: Boolean) {
    val navController = rememberNavController()
    val startDest = if (isLoggedIn) Screen.Main.route else Screen.Auth.route

    NavHost(navController = navController, startDestination = startDest) {
        composable(Screen.Auth.route) {
            AuthScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                },
                // depois do register vai para o settings (onboarding)
                onRegisterSuccess = {
                    navController.navigate(Screen.Settings.route(true)) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Main.route) {
            MainScreen(
                onNavigateToProfile = { userId -> navController.navigate(Screen.Profile.route(userId)) },
                onNavigateToMyProfile = { navController.navigate(Screen.MyProfile.route) },
                onNavigateToFriends = { navController.navigate(Screen.Friends.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route(false)) },
                onLogout = {
                    // faltava terminar mesmo a sessao no firebase
                    com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
        composable(
            Screen.Settings.route,
            arguments = listOf(navArgument("onboarding") { type = NavType.BoolType })
        ) { back ->
            val onboarding = back.arguments?.getBoolean("onboarding") ?: false
            SettingsScreen(
                onboarding = onboarding,
                onDone = {
                    if (onboarding) {
                        navController.navigate(Screen.Main.route) {
                            popUpTo(Screen.Settings.route) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onAccountDeleted = {
                    navController.navigate(Screen.Auth.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Profile.route) { back ->
            val userId = back.arguments?.getString("userId") ?: return@composable
            ProfileScreen(userId = userId, onBack = { navController.popBackStack() })
        }
        composable(Screen.Friends.route) {
            FriendsScreen(
                onNavigateToProfile = { userId -> navController.navigate(Screen.Profile.route(userId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.MyProfile.route) {
            MyProfileScreen(
                onBack = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route(false)) }
            )
        }
    }
}

@Composable
fun MainScreen(
    onNavigateToProfile: (String) -> Unit,
    onNavigateToMyProfile: () -> Unit,
    onNavigateToFriends: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val tabs = listOf(MainTab.Fluxo, MainTab.Poupancas, MainTab.Dividas)
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val selected = pagerState.currentPage
    val scope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                tabs.forEachIndexed { index, tab ->
                    val active = selected == index
                    NavigationBarItem(
                        selected = active,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        icon = {
                            // icon cheio quando selecionado, contorno quando nao
                            Icon(
                                imageVector = when (tab) {
                                    MainTab.Fluxo -> if (active) Icons.Default.TrendingUp else Icons.Outlined.TrendingUp
                                    MainTab.Poupancas -> if (active) Icons.Default.Savings else Icons.Outlined.Savings
                                    MainTab.Dividas -> if (active) Icons.Default.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
                                },
                                contentDescription = stringResource(tab.labelRes)
                            )
                        },
                        label = {
                            Text(stringResource(tab.labelRes), fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    )
                }
            }
        }
    ) { padding ->
        HorizontalPager(state = pagerState, modifier = Modifier.padding(padding).fillMaxSize()) { page ->
            when (tabs[page]) {
                MainTab.Fluxo -> FluxoScreen(
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToMyProfile = onNavigateToMyProfile,
                    onNavigateToFriends = onNavigateToFriends,
                    onNavigateToSettings = onNavigateToSettings,
                    onLogout = onLogout
                )
                MainTab.Poupancas -> PoupancasScreen()
                MainTab.Dividas -> DividasScreen()
            }
        }
    }
}
