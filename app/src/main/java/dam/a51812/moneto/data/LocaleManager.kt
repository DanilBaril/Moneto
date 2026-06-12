package dam.a51812.moneto.data

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

// datastore para definicoes da app, por agora so o idioma
val Context.settingsStore by preferencesDataStore("settings")
private val LANG_KEY = stringPreferencesKey("lang")

object LocaleManager {

    // idioma guardado, default e o do sistema, fallback ingles
    fun getLanguage(context: Context): String = runBlocking {
        context.settingsStore.data.first()[LANG_KEY]
            ?: if (Locale.getDefault().language == "pt") "pt" else "en"
    }

    suspend fun setLanguage(context: Context, lang: String) {
        context.settingsStore.edit { it[LANG_KEY] = lang }
    }

    // envolve o contexto com o locale escolhido, usado no attachBaseContext
    fun wrap(context: Context): Context {
        val locale = Locale(getLanguage(context))
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
