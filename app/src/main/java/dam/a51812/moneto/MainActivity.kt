package dam.a51812.moneto

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.firebase.auth.FirebaseAuth
import dam.a51812.moneto.data.LocaleManager
import dam.a51812.moneto.ui.MonetoApp
import dam.a51812.moneto.ui.theme.MonetoTheme

class MainActivity : ComponentActivity() {
    // aplica o idioma escolhido antes da activity arrancar
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isLoggedIn = FirebaseAuth.getInstance().currentUser != null
        setContent {
            MonetoTheme {
                MonetoApp(isLoggedIn = isLoggedIn)
            }
        }
    }
}
