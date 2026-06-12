package dam.a51812.moneto.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dam.a51812.moneto.R
import dam.a51812.moneto.model.Periodicity
import dam.a51812.moneto.model.SavingType

// traduz as categorias fixas, categorias custom ficam como estao
@Composable
fun categoryLabel(cat: String): String = when (cat) {
    "ALIMENTACAO" -> stringResource(R.string.food_category)
    "SERVICOS" -> stringResource(R.string.services_category)
    "LAZER" -> stringResource(R.string.leisure_category)
    "IMPREVISTOS" -> stringResource(R.string.unexpected_category)
    "POUPAR" -> stringResource(R.string.savings_category)
    "OUTRO" -> stringResource(R.string.other_category)
    else -> cat
}

@Composable
fun periodicityLabel(p: Periodicity): String = stringResource(when (p) {
    Periodicity.MENSAL -> R.string.period_mensal
    Periodicity.ANUAL -> R.string.period_anual
    Periodicity.SEMANAL -> R.string.period_semanal
})

@Composable
fun savingTypeLabel(t: SavingType): String = stringResource(when (t) {
    SavingType.PESSOAL -> R.string.saving_type_pessoal
    SavingType.EMERGENCIA -> R.string.saving_type_emergencia
    SavingType.FERIAS -> R.string.saving_type_ferias
    SavingType.OUTRO -> R.string.saving_type_outro
})
