package dam.a51812.moneto.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import dam.a51812.moneto.ui.navigation.MainTab
import dam.a51812.moneto.ui.navigation.Screen
import dam.a51812.moneto.ui.screens.auth.AuthScreen
import dam.a51812.moneto.ui.screens.dividas.DividasScreen
import dam.a51812.moneto.ui.screens.fluxo.FluxoScreen
import dam.a51812.moneto.ui.screens.friends.FriendsScreen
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
    }
}

@Composable
fun MainScreen(
    onNavigateToProfile: (String) -> Unit,
    onNavigateToFriends: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val tabs = listOf(MainTab.Fluxo, MainTab.Poupancas, MainTab.Dividas)
    var selected by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    MainTab.Fluxo -> Icons.Default.TrendingUp
                                    MainTab.Poupancas -> Icons.Default.Savings
                                    MainTab.Dividas -> Icons.Default.AccountBalanceWallet
                                },
                                contentDescription = stringResource(tab.labelRes)
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) }
                    )
                }
            }
        }
    ) { padding ->
        when (tabs[selected]) {
            MainTab.Fluxo -> FluxoScreen(
                modifier = Modifier.padding(padding),
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToFriends = onNavigateToFriends,
                onNavigateToSettings = onNavigateToSettings,
                onLogout = onLogout
            )
            MainTab.Poupancas -> PoupancasScreen(modifier = Modifier.padding(padding))
            MainTab.Dividas -> DividasScreen(modifier = Modifier.padding(padding))
        }
    }
}
