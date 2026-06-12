package dam.a51812.moneto.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import dam.a51812.moneto.R
import dam.a51812.moneto.data.LocaleManager
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(onLoginSuccess: () -> Unit, onRegisterSuccess: () -> Unit, vm: AuthViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lang by remember { mutableStateOf(LocaleManager.getLanguage(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // escolher idioma antes de entrar
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = lang == "pt",
                onClick = {
                    lang = "pt"
                    scope.launch {
                        LocaleManager.setLanguage(context, "pt")
                        (context as? android.app.Activity)?.recreate()
                    }
                },
                label = { Text("PT") }
            )
            FilterChip(
                selected = lang == "en",
                onClick = {
                    lang = "en"
                    scope.launch {
                        LocaleManager.setLanguage(context, "en")
                        (context as? android.app.Activity)?.recreate()
                    }
                },
                label = { Text("EN") }
            )
        }
        Spacer(Modifier.height(16.dp))

        // titulo da app com a cor primaria
        Text(
            text = "Moneto",
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isRegister) stringResource(R.string.auth_create_account) else stringResource(R.string.auth_login),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(32.dp))

        if (isRegister) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.name)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.email)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.password)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegister) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text(stringResource(R.string.confirm_password)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(16.dp))

        (localError ?: state.error)?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = {
                // validacao basica antes de chamar o firebase
                localError = when {
                    isRegister && name.isBlank() -> context.getString(R.string.err_name_required)
                    !email.contains("@") -> context.getString(R.string.err_email_invalid)
                    password.length < 6 -> context.getString(R.string.err_password_short)
                    isRegister && password != confirmPassword -> context.getString(R.string.err_passwords_mismatch)
                    else -> null
                }
                if (localError == null) {
                    if (isRegister) vm.register(email, password, name, onRegisterSuccess)
                    else vm.login(email, password, onLoginSuccess)
                }
            },
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.loading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
            else Text(if (isRegister) stringResource(R.string.auth_register) else stringResource(R.string.auth_login))
        }

        TextButton(onClick = { isRegister = !isRegister; localError = null }) {
            Text(if (isRegister) stringResource(R.string.auth_have_account) else stringResource(R.string.auth_create_account_link))
        }
    }
}
