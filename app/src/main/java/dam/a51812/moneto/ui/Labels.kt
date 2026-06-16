package dam.a51812.moneto.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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

// icon de cada categoria
fun categoryIcon(cat: String): ImageVector = when (cat) {
    "ALIMENTACAO" -> Icons.Default.Restaurant
    "SERVICOS" -> Icons.Default.ReceiptLong
    "LAZER" -> Icons.Default.Movie
    "IMPREVISTOS" -> Icons.Default.Warning
    "POUPAR" -> Icons.Default.Savings
    else -> Icons.Default.Category
}

fun savingTypeIcon(t: SavingType): ImageVector = when (t) {
    SavingType.PESSOAL -> Icons.Default.Person
    SavingType.EMERGENCIA -> Icons.Default.Emergency
    SavingType.FERIAS -> Icons.Default.BeachAccess
    SavingType.OUTRO -> Icons.Default.Star
}

// circulo colorido com um icon dentro, usado nos cards todos
@Composable
fun IconBubble(icon: ImageVector, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primaryContainer, iconColor: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Surface(shape = CircleShape, color = color, modifier = modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(22.dp))
        }
    }
}

// avatar do perfil, mostra a foto se existir senao a primeira letra do nome
@Composable
fun Avatar(name: String, photoUrl: String, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = modifier.size(size)) {
        if (photoUrl.isNotBlank()) {
            AsyncImage(model = photoUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(name.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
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
