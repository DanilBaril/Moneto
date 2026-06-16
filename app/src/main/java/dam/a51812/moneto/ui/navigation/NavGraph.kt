package dam.a51812.moneto.ui.navigation

import androidx.annotation.StringRes
import dam.a51812.moneto.R

sealed class Screen(val route: String) {
    object Auth : Screen("auth")
    object Main : Screen("main")
    object Profile : Screen("profile/{userId}") {
        fun route(userId: String) = "profile/$userId"
    }
    object MyProfile : Screen("myprofile")
    object Friends : Screen("friends")
    object Settings : Screen("settings/{onboarding}") {
        fun route(onboarding: Boolean) = "settings/$onboarding"
    }
}

sealed class MainTab(val route: String, @StringRes val labelRes: Int, val icon: String) {
    object Fluxo : MainTab("fluxo", R.string.tab_fluxo, "trending_up")
    object Poupancas : MainTab("poupancas", R.string.tab_poupancas, "savings")
    object Dividas : MainTab("dividas", R.string.tab_dividas, "account_balance_wallet")
}

sealed class FluxoTab(val route: String, @StringRes val labelRes: Int) {
    object Orcamento : FluxoTab("orcamento", R.string.tab_orcamento)
    object Dicas : FluxoTab("dicas", R.string.tab_dicas)
    object Subscricoes : FluxoTab("subscricoes", R.string.tab_subscricoes)
}
