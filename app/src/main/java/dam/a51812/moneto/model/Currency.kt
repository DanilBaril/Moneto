package dam.a51812.moneto.model

// moeda suportada na app, code e o codigo ISO usado pela API
data class Currency(val code: String, val symbol: String, val label: String)

val CURRENCIES = listOf(
    Currency("EUR", "€", "Euro"),
    Currency("USD", "$", "Dolar"),
    Currency("GBP", "£", "Libra"),
    Currency("BRL", "R$", "Real"),
    Currency("JPY", "¥", "Iene")
)

// normaliza valores antigos guardados como simbolo para o codigo ISO
fun normalizeCurrency(c: String): String {
    if (CURRENCIES.any { it.code == c }) return c
    return CURRENCIES.firstOrNull { it.symbol == c }?.code ?: "EUR"
}
