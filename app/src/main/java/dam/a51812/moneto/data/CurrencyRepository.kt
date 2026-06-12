package dam.a51812.moneto.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

// datastore so para as taxas de cambio
private val Context.currencyStore by preferencesDataStore("currency")
private val RATES_KEY = stringPreferencesKey("rates")

class CurrencyRepository(private val context: Context) {

    // taxas com base no EUR, vindas da API ou do cache se estiver offline
    suspend fun getRates(): Map<String, Double> {
        val cached = context.currencyStore.data.first()[RATES_KEY]
        if (cached != null) return parseRates(cached)
        return refreshRates() ?: mapOf("EUR" to 1.0)
    }

    // vai buscar taxas novas e guarda no cache, devolve null se nao houver net
    suspend fun refreshRates(): Map<String, Double>? = withContext(Dispatchers.IO) {
        try {
            val json = URL("https://open.er-api.com/v6/latest/EUR").readText()
            val rates = JSONObject(json).getJSONObject("rates").toString()
            context.currencyStore.edit { it[RATES_KEY] = rates }
            parseRates(rates)
        } catch (e: Exception) {
            null
        }
    }

    // converte um valor de uma moeda para outra usando as taxas base EUR
    suspend fun convert(amount: Double, from: String, to: String): Double {
        if (from == to) return amount
        val rates = getRates()
        val rFrom = rates[from] ?: 1.0
        val rTo = rates[to] ?: 1.0
        val v = amount / rFrom * rTo
        // arredonda a 2 casas, minimo 0.01
        return if (v == 0.0) 0.0 else maxOf(0.01, Math.round(v * 100) / 100.0)
    }

    private fun parseRates(json: String): Map<String, Double> {
        val obj = JSONObject(json)
        val map = mutableMapOf<String, Double>()
        for (k in obj.keys()) map[k] = obj.getDouble(k)
        return map
    }
}
